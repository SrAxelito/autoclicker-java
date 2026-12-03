package autoclicker.servicio;

import autoclicker.modelo.BotonMouse;
import autoclicker.modelo.ConfiguracionClics;
import autoclicker.modelo.Posicion;

import java.awt.AWTException;
import java.awt.Robot;
import java.awt.event.InputEvent;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Function;

/**
 * Lógica del autoclicker: controla el mouse con Robot en un hilo aparte.
 * No sabe nada de la interfaz; se comunica mediante EstadoListener.
 *
 * El intervalo configurado es el tiempo entre el INICIO de un clic y el
 * inicio del siguiente. Lo que tarda cada clic (pausas de presión y de doble
 * clic) cuenta dentro de ese intervalo, no se suma a él.
 *
 * La espera entre clics se realiza durmiendo el hilo (sin espera activa ni
 * Thread.onSpinWait) para no saturar la CPU ni trabar los juegos. Se planifica
 * por instantes límite con System.nanoTime(): aunque cada espera individual pueda
 * pasarse ligeramente, el promedio se mantiene exacto y no se acumula atraso.
 * Si un clic se retrasa más allá del siguiente instante límite, se reprograma desde
 * el momento actual en vez de disparar clics en ráfaga para recuperar.
 *
 * Si la configuración tiene puntos fijos, el cursor se lleva al punto que toca
 * (en rotación) antes de cada clic y el filtro de monitor no se aplica (el clic siempre cae
 * en el punto elegido, esté donde esté el cursor).
 *
 * El progreso no se notifica clic a clic: quien lo muestre debe consultar
 * {@link #clicsHechos()} cada cierto tiempo. El listener solo recibe avisos
 * puntuales (cuenta regresiva, inicio y final).
 */
public class ClickerService {

    /** Tiempo que el botón queda presionado cuando el intervalo lo permite. */
    private static final long PAUSA_PRESION_MAX_MS = 10;
    /** Separación entre los dos clics de un doble clic cuando el intervalo lo permite. */
    private static final long PAUSA_DOBLE_CLIC_MAX_MS = 40;
    /** Cuánto se espera a que termine el hilo de la sesión anterior antes de rendirse. */
    private static final long ESPERA_HILO_ANTERIOR_MS = 200;
    /** Intervalo de sondeo cuando la sesión está en pausa para comprobar el retorno del cursor. */
    private static final long PASO_REVISION_PAUSA_MS = 50;

    private final Controles controles;
    private final Function<Integer, UbicacionCursor> creadorUbicacion;
    private final AtomicBoolean corriendo = new AtomicBoolean(false);
    private final AtomicBoolean pausado = new AtomicBoolean(false);
    private final AtomicInteger clics = new AtomicInteger();
    private final Cronometro cronometro = new Cronometro();
    private volatile EstadoListener listener = EstadoListener.NINGUNO;
    private Thread hilo;

    public ClickerService() throws AWTException {
        this(new Robot());
    }

    /** Permite inyectar un Robot (útil para pruebas). */
    public ClickerService(Robot robot) {
        this(robot, UbicacionCursorAwt::new);
    }

    /** Permite inyectar un Robot y una ubicación de cursor específica (útil para pruebas). */
    public ClickerService(Robot robot, UbicacionCursor ubicacion) {
        this(robot, monitor -> ubicacion);
    }

    /** Permite inyectar un Robot y una fábrica de ubicaciones de cursor. */
    public ClickerService(Robot robot, Function<Integer, UbicacionCursor> creadorUbicacion) {
        this(new ControlesRobot(robot), creadorUbicacion);
    }

    /** Permite inyectar los controles (en las pruebas, unos falsos) y una fábrica de ubicaciones de cursor. */
    public ClickerService(Controles controles, Function<Integer, UbicacionCursor> creadorUbicacion) {
        this.controles = controles;
        this.creadorUbicacion = (creadorUbicacion != null) ? creadorUbicacion : UbicacionCursorAwt::new;
    }

    /** Otras razones para pausar (usuario presente, ventana del juego); se leen al iniciar cada sesión. */
    private volatile List<CondicionPausa> condiciones = List.of();

    /** Porcentaje de variación aleatoria del intervalo (0 = siempre igual). */
    private volatile int variacion;

    public void setVariacion(int porcentaje) {
        this.variacion = Math.max(0, Math.min(Variacion.MAXIMO, porcentaje));
    }

    public void setCondiciones(List<CondicionPausa> nuevas) {
        this.condiciones = (nuevas != null) ? List.copyOf(nuevas) : List.of();
    }

    public void setListener(EstadoListener listener) {
        this.listener = (listener != null) ? listener : EstadoListener.NINGUNO;
    }

    /**
     * true desde que se inicia una sesión hasta que termina o se pide detenerla.
     * Es la fuente de verdad para la interfaz: se puede leer desde cualquier hilo.
     */
    public boolean estaCorriendo() {
        return corriendo.get();
    }

    /** true si la sesión está corriendo pero temporalmente en pausa por estar fuera del monitor. */
    public boolean estaPausado() {
        return pausado.get();
    }

    /** Clics (o dobles clics) hechos en la sesión actual o en la última. Se puede leer desde cualquier hilo. */
    public int clicsHechos() {
        return clics.get();
    }

    /**
     * Milisegundos que lleva la sesión actual (o que duró la última) desde que
     * terminó la cuenta regresiva; -1 mientras dura la cuenta. Se puede leer desde cualquier hilo.
     */
    public long milisegundosEnMarcha() {
        return cronometro.milisegundos(System.nanoTime());
    }

    /**
     * Inicia una sesión de clics.
     * @return false si no se inició porque ya hay una sesión en marcha; en ese caso
     *         no habrá avisos nuevos al listener
     */
    public synchronized boolean iniciar(ConfiguracionClics config) {
        if (hilo != null && hilo.isAlive()) {
            if (corriendo.get()) return false;   // ya hay una sesión en marcha
            // La sesión anterior ya se detuvo y su hilo está terminando: tarda
            // microsegundos, así que se le espera en lugar de perder la pulsación.
            esperarHiloAnterior();
            if (hilo.isAlive()) return false;
        }
        clics.set(0);
        cronometro.reiniciar();
        pausado.set(false);
        corriendo.set(true);
        hilo = new Thread(() -> ejecutar(config), "hilo-clics");
        hilo.setDaemon(true);
        hilo.start();
        return true;
    }

    public synchronized void detener() {
        corriendo.set(false);
        pausado.set(false);
        if (hilo != null) hilo.interrupt();
    }

    // ---- Lógica interna ----

    private void ejecutar(ConfiguracionClics config) {
        String mensajeFinal = "Detenido";
        pausado.set(false);
        try {
            for (int s = config.esperaSegundos(); s > 0 && corriendo.get(); s--) {
                listener.alCambiarEstado("Empieza en " + s + "...");
                Thread.sleep(1000);
            }

            int mascara = mascaraDe(config.boton());
            int monitor = monitorEfectivo(config);
            UbicacionCursor ubicacion = (monitor >= 0)
                    ? creadorUbicacion.apply(monitor)
                    : () -> true;
            FiltroMonitor filtro = new FiltroMonitor(monitor, ubicacion,
                    FiltroMonitor.ESPERA_REANUDACION_NS, condiciones);

            cronometro.empezar(config.limiteMinutos(), System.nanoTime());
            if (config.mantener()) {
                mantenerPresionado(config, mascara, filtro);
            } else {
                clicar(config, mascara, filtro);
            }
            mensajeFinal = mensajeFinal(config);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            mensajeFinal = mensajeFinal(config);
        } finally {
            pausado.set(false);
            corriendo.set(false);
            listener.alTerminar(mensajeFinal);
        }
    }

    private String mensajeFinal(ConfiguracionClics config) {
        String inicio = cronometro.terminoPorTiempo() ? "Terminado por tiempo — " : null;
        if (config.mantener()) return (inicio != null ? inicio : "Detenido — ") + "botón soltado";
        int hechos = clics.get();
        boolean completo = !config.esInfinito() && hechos >= config.maxClics();
        if (inicio == null) inicio = completo ? "Terminado — " : "Detenido — ";
        return inicio + hechos + " clics";
    }

    /** Clics repetidos con el intervalo y las repeticiones de la configuración. */
    private void clicar(ConfiguracionClics config, int mascara, FiltroMonitor filtro) throws InterruptedException {
        listener.alCambiarEstado("Clicando...");
        long pausaPresionMs = pausaPresionMs(config);
        long pausaDobleMs = pausaDobleClicMs(config);
        long intervaloNs = TimeUnit.MILLISECONDS.toNanos(config.intervaloMs());
        long siguiente = System.nanoTime();   // instante en que debe empezar el próximo clic
        int hechos = 0;

        while (corriendo.get() && (config.esInfinito() || hechos < config.maxClics())
                && !cronometro.seCumplio(System.nanoTime())) {
            FiltroMonitor.Decision decision = revisarMonitor(filtro, "Clicando...");
            if (!decision.puedeActuar()) {
                Thread.sleep(PASO_REVISION_PAUSA_MS);
                continue;
            }
            if (decision.cambio() == FiltroMonitor.CambioEstado.REANUDADO) {
                siguiente = System.nanoTime();
            }

            // Con varios puntos fijos, cada clic va al siguiente (y después del último, al primero)
            Posicion punto = config.puntoDelClic(hechos);
            if (punto != null) controles.mouseMove(punto.x(), punto.y());
            clic(mascara, pausaPresionMs);
            if (config.dobleClic()) {
                if (pausaDobleMs > 0) Thread.sleep(pausaDobleMs);
                clic(mascara, pausaPresionMs);
            }
            hechos = clics.incrementAndGet();

            // Al llegar al último clic no hay nada que esperar
            if (!config.esInfinito() && hechos >= config.maxClics()) break;

            siguiente += Variacion.aplicar(intervaloNs, variacion, TimeUnit.MILLISECONDS.toNanos(config.dobleClic()
                    ? ConfiguracionClics.INTERVALO_MINIMO_DOBLE_MS : ConfiguracionClics.INTERVALO_MINIMO_MS));
            if (siguiente - System.nanoTime() > 0) {
                esperarHasta(cronometro.sinPasarDelLimite(siguiente));
            } else {
                // El clic tardó más que el intervalo: no se acumula "deuda" ni se
                // disparan clics seguidos para recuperar el tiempo perdido.
                siguiente = System.nanoTime();
            }
        }
    }

    /**
     * Deja el botón presionado hasta que se detenga. Si el cursor sale del
     * monitor activo, lo suelta mientras está fuera y lo vuelve a presionar al
     * volver. Al terminar, por cualquier motivo, el botón siempre queda suelto.
     */
    private void mantenerPresionado(ConfiguracionClics config, int mascara, FiltroMonitor filtro)
            throws InterruptedException {
        String mensaje = "Manteniendo presionado...";
        listener.alCambiarEstado(mensaje);
        Posicion posicion = config.posicion();
        boolean presionado = false;
        try {
            while (corriendo.get() && !cronometro.seCumplio(System.nanoTime())) {
                FiltroMonitor.Decision decision = revisarMonitor(filtro, mensaje);
                if (decision.puedeActuar() && !presionado) {
                    if (posicion != null) controles.mouseMove(posicion.x(), posicion.y());
                    controles.mousePress(mascara);
                    presionado = true;
                } else if (!decision.puedeActuar() && presionado) {
                    controles.mouseRelease(mascara);
                    presionado = false;
                }
                Thread.sleep(PASO_REVISION_PAUSA_MS);
            }
        } finally {
            if (presionado) controles.mouseRelease(mascara);
        }
    }

    /** Evalúa el filtro de monitor y avisa al listener si la sesión se pausó o se reanudó. */
    private FiltroMonitor.Decision revisarMonitor(FiltroMonitor filtro, String mensajeAlReanudar) {
        FiltroMonitor.Decision decision = filtro.evaluar(System.nanoTime());
        if (decision.cambio() == FiltroMonitor.CambioEstado.PAUSADO) {
            pausado.set(true);
            listener.alCambiarEstado(filtro.mensajePausa());
        } else if (decision.cambio() == FiltroMonitor.CambioEstado.REANUDADO) {
            pausado.set(false);
            listener.alCambiarEstado(mensajeAlReanudar);
        }
        return decision;
    }

    private void clic(int mascara, long pausaPresionMs) throws InterruptedException {
        controles.mousePress(mascara);
        try {
            if (pausaPresionMs > 0) Thread.sleep(pausaPresionMs);
        } finally {
            controles.mouseRelease(mascara);   // aunque se detenga a mitad, el botón nunca queda presionado
        }
    }

    /** Con posición fija el monitor no importa: el clic siempre va al punto elegido. */
    static int monitorEfectivo(ConfiguracionClics config) {
        return config.usaPosicionFija() ? ConfiguracionClics.TODOS_LOS_MONITORES : config.monitor();
    }

    /**
     * Tiempo que el botón queda presionado:
     * - Clic simple: min(10, intervalo / 2).
     * - Doble clic: min(10, intervalo / 4).
     * Con los mínimos (10 ms simple y 20 ms doble), nunca baja de 5 ms.
     */
    static long pausaPresionMs(ConfiguracionClics config) {
        long limite = config.dobleClic() ? config.intervaloMs() / 4 : config.intervaloMs() / 2;
        return Math.min(PAUSA_PRESION_MAX_MS, limite);
    }

    /**
     * Separación entre los dos clics de un doble clic: min(40, intervalo / 4).
     * Con el mínimo de 20 ms nunca baja de 5 ms y el doble clic ocupa a lo sumo 3/4 del intervalo.
     */
    static long pausaDobleClicMs(ConfiguracionClics config) {
        return Math.min(PAUSA_DOBLE_CLIC_MAX_MS, config.intervaloMs() / 4);
    }

    /** Espera durmiendo hasta el instante límite indicado, sin espera activa. */
    private void esperarHasta(long instanteNs) throws InterruptedException {
        Espera.hasta(instanteNs, corriendo::get);
    }

    private void esperarHiloAnterior() {
        try {
            hilo.join(ESPERA_HILO_ANTERIOR_MS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    static int mascaraDe(BotonMouse boton) {
        return switch (boton) {
            case IZQUIERDO -> InputEvent.BUTTON1_DOWN_MASK;
            case DERECHO   -> InputEvent.BUTTON3_DOWN_MASK;
            case CENTRAL   -> InputEvent.BUTTON2_DOWN_MASK;
        };
    }
}