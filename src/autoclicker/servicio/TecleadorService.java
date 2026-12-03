package autoclicker.servicio;

import autoclicker.modelo.Atajo;
import autoclicker.modelo.ConfiguracionTecleo;

import java.awt.AWTException;
import java.awt.Robot;
import java.awt.event.KeyEvent;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Set;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Function;

/**
 * Lógica del autoteclado: presiona una tecla o combinación con Robot en un hilo aparte.
 * No sabe nada de la interfaz; se comunica mediante {@link EstadoListener}.
 *
 * El intervalo configurado es el tiempo entre el INICIO de una pulsación y el
 * inicio de la siguiente. La duración de la presión cuenta dentro de ese intervalo,
 * no se suma a él.
 *
 * La espera entre pulsaciones duerme el hilo sin espera activa para no saturar la CPU.
 * Se planifica por instantes límite con System.nanoTime() para mantener el promedio
 * exacto sin acumular atraso.
 *
 * El progreso no se notifica pulsación a pulsación: quien lo muestre debe consultar
 * {@link #pulsacionesHechas()} periódicamente. El listener solo recibe avisos
 * puntuales (cuenta regresiva, inicio y final).
 */
public class TecleadorService {

    /** Duración máxima de la presión en milisegundos. */
    private static final long PAUSA_PRESION_MAX_MS = 30;
    /** Cuánto se espera a que termine el hilo de la sesión anterior antes de rendirse. */
    private static final long ESPERA_HILO_ANTERIOR_MS = 200;
    /** Intervalo de sondeo cuando la sesión está en pausa para comprobar el retorno del cursor. */
    private static final long PASO_REVISION_PAUSA_MS = 50;

    private final Controles controles;
    private final Function<Integer, UbicacionCursor> creadorUbicacion;
    private final AtomicBoolean corriendo = new AtomicBoolean(false);
    private final AtomicBoolean pausado = new AtomicBoolean(false);
    private final AtomicInteger pulsaciones = new AtomicInteger();
    private final Cronometro cronometro = new Cronometro();
    private volatile EstadoListener listener = EstadoListener.NINGUNO;
    private Thread hilo;

    /** Teclas que están presionadas en este instante, para soltarlas al detener. */
    private final Set<Integer> teclasSostenidas = ConcurrentHashMap.newKeySet();

    public TecleadorService() throws AWTException {
        this(new Robot());
    }

    /** Permite inyectar un Robot (útil para pruebas). */
    public TecleadorService(Robot robot) {
        this(robot, UbicacionCursorAwt::new);
    }

    /** Permite inyectar un Robot y una ubicación de cursor específica (útil para pruebas). */
    public TecleadorService(Robot robot, UbicacionCursor ubicacion) {
        this(robot, monitor -> ubicacion);
    }

    /** Permite inyectar un Robot y una fábrica de ubicaciones de cursor. */
    public TecleadorService(Robot robot, Function<Integer, UbicacionCursor> creadorUbicacion) {
        this(new ControlesRobot(robot), creadorUbicacion);
    }

    /** Permite inyectar los controles (en las pruebas, unos falsos) y una fábrica de ubicaciones de cursor. */
    public TecleadorService(Controles controles, Function<Integer, UbicacionCursor> creadorUbicacion) {
        this.controles = controles;
        this.creadorUbicacion = (creadorUbicacion != null) ? creadorUbicacion : UbicacionCursorAwt::new;
    }

    /** Otras razones para pausar (usuario presente, ventana del juego); se leen al iniciar cada sesión. */
    private volatile List<CondicionPausa> condiciones = List.of();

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
    /**
     * Milisegundos que lleva la sesión actual (o que duró la última) desde que
     * terminó la cuenta regresiva; -1 mientras dura la cuenta. Se puede leer desde cualquier hilo.
     */
    public long milisegundosEnMarcha() {
        return cronometro.milisegundos(System.nanoTime());
    }

    public boolean estaCorriendo() {
        return corriendo.get();
    }

    /** true si la sesión está corriendo pero temporalmente en pausa por estar fuera del monitor. */
    public boolean estaPausado() {
        return pausado.get();
    }

    /** Pulsaciones hechas en la sesión actual o en la última. Se puede leer desde cualquier hilo. */
    public int pulsacionesHechas() {
        return pulsaciones.get();
    }

    /**
     * Inicia una sesión de tecleo repetido.
     * @return false si no se inició porque ya hay una sesión en marcha; en ese caso
     *         no habrá avisos nuevos al listener
     */
    public synchronized boolean iniciar(ConfiguracionTecleo config) {
        if (hilo != null && hilo.isAlive()) {
            if (corriendo.get()) return false;
            esperarHiloAnterior();
            if (hilo.isAlive()) return false;
        }
        pulsaciones.set(0);
        cronometro.reiniciar();
        pausado.set(false);
        corriendo.set(true);
        hilo = new Thread(() -> ejecutar(config), "hilo-tecleo");
        hilo.setDaemon(true);
        hilo.start();
        return true;
    }

    public synchronized void detener() {
        corriendo.set(false);
        pausado.set(false);
        if (hilo != null) hilo.interrupt();
    }

    /**
     * Duración de la presión de la tecla: min(30, intervalo / 2).
     * Con el intervalo mínimo de 10 ms nunca baja de 5 ms ni supera la mitad del intervalo.
     */
    public static long pausaPresionMs(long intervaloMs) {
        return Math.min(PAUSA_PRESION_MAX_MS, intervaloMs / 2);
    }

    /** Duración de la presión para la configuración dada. */
    public static long pausaPresionMs(ConfiguracionTecleo config) {
        return pausaPresionMs(config.intervaloMs());
    }

    // ---- Lógica interna ----

    private void ejecutar(ConfiguracionTecleo config) {
        String mensajeFinal = "Detenido";
        pausado.set(false);
        try {
            for (int s = config.esperaSegundos(); s > 0 && corriendo.get(); s--) {
                listener.alCambiarEstado("Empieza en " + s + "...");
                Thread.sleep(1000);
            }

            // Todas las teclas tienen que poder pulsarse antes de empezar
            for (int i = 0; i <= config.alternas().size(); i++) {
                Atajo t = config.teclaDeLaPulsacion(i);
                int codigo = ConversorTeclas.aCodigoJava(t.codigo());
                if (codigo == KeyEvent.VK_UNDEFINED || codigo <= 0) {
                    mensajeFinal = "Tecla no soportada: " + t.nombre();
                    return;
                }
            }

            UbicacionCursor ubicacion = (config.monitor() >= 0)
                    ? creadorUbicacion.apply(config.monitor())
                    : () -> true;
            FiltroMonitor filtro = new FiltroMonitor(config.monitor(), ubicacion,
                    FiltroMonitor.ESPERA_REANUDACION_NS, condiciones);

            cronometro.empezar(config.limiteMinutos(), System.nanoTime());
            if (config.modo() == ConfiguracionTecleo.Modo.MANTENER) {
                mantener(config, filtro);
            } else {
                pulsarRepetido(config, filtro);
            }
            mensajeFinal = mensajeFinal(config);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            mensajeFinal = mensajeFinal(config);
        } finally {
            soltarTodo();
            pausado.set(false);
            corriendo.set(false);
            listener.alTerminar(mensajeFinal);
        }
    }

    private String mensajeFinal(ConfiguracionTecleo config) {
        String inicio = cronometro.terminoPorTiempo() ? "Terminado por tiempo — " : null;
        if (config.modo() == ConfiguracionTecleo.Modo.MANTENER) {
            return (inicio != null ? inicio : "Detenido — ") + "tecla soltada";
        }
        int hechos = pulsaciones.get();
        if (inicio == null) {
            inicio = (!config.esInfinito() && hechos >= config.repeticiones()) ? "Terminado — " : "Detenido — ";
        }
        return inicio + hechos + (hechos == 1 ? " pulsación" : " pulsaciones");
    }

    /** Pulsar (o alternar teclas) cada intervalo, las veces pedidas. */
    private void pulsarRepetido(ConfiguracionTecleo config, FiltroMonitor filtro) throws InterruptedException {
        listener.alCambiarEstado("Pulsando...");
        long pausaPresionMs = pausaPresionMs(config);
        long intervaloNs = TimeUnit.MILLISECONDS.toNanos(config.intervaloMs());
        long siguiente = System.nanoTime();
        int hechos = 0;

        while (corriendo.get() && (config.esInfinito() || hechos < config.repeticiones())
                && !cronometro.seCumplio(System.nanoTime())) {
            FiltroMonitor.Decision decision = revisar(filtro, "Pulsando...");
            if (!decision.puedeActuar()) {
                Thread.sleep(PASO_REVISION_PAUSA_MS);
                continue;
            }
            if (decision.cambio() == FiltroMonitor.CambioEstado.REANUDADO) {
                siguiente = System.nanoTime();
            }

            Deque<Integer> pulsadas = presionar(config.teclaDeLaPulsacion(hechos));
            try {
                if (pausaPresionMs > 0) Thread.sleep(pausaPresionMs);
            } finally {
                soltar(pulsadas);
            }
            hechos = pulsaciones.incrementAndGet();

            if (!config.esInfinito() && hechos >= config.repeticiones()) break;

            siguiente += intervaloNs;
            if (siguiente - System.nanoTime() > 0) {
                esperarHasta(cronometro.sinPasarDelLimite(siguiente));
            } else {
                siguiente = System.nanoTime();
            }
        }
    }

    /**
     * Deja la tecla presionada hasta detener. En pausa (otro monitor, usuario
     * presente...) la suelta y al reanudar la vuelve a presionar.
     */
    private void mantener(ConfiguracionTecleo config, FiltroMonitor filtro) throws InterruptedException {
        String mensaje = "Manteniendo " + config.tecla().nombre() + "...";
        listener.alCambiarEstado(mensaje);
        Deque<Integer> pulsadas = null;
        try {
            while (corriendo.get() && !cronometro.seCumplio(System.nanoTime())) {
                FiltroMonitor.Decision decision = revisar(filtro, mensaje);
                if (decision.puedeActuar() && pulsadas == null) {
                    pulsadas = presionar(config.tecla());
                } else if (!decision.puedeActuar() && pulsadas != null) {
                    soltar(pulsadas);
                    pulsadas = null;
                }
                Thread.sleep(PASO_REVISION_PAUSA_MS);
            }
        } finally {
            if (pulsadas != null) soltar(pulsadas);
        }
    }

    private FiltroMonitor.Decision revisar(FiltroMonitor filtro, String mensajeAlReanudar) {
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

    /** Presiona los modificadores y la tecla (en ese orden); devuelve lo presionado para soltarlo al revés. */
    private Deque<Integer> presionar(Atajo tecla) {
        Deque<Integer> pulsadas = new ArrayDeque<>();
        int mods = tecla.modificadores();
        int[][] modificadores = {
                {Atajo.CTRL, KeyEvent.VK_CONTROL}, {Atajo.ALT, KeyEvent.VK_ALT},
                {Atajo.SHIFT, KeyEvent.VK_SHIFT}, {Atajo.META, KeyEvent.VK_META}};
        for (int[] m : modificadores) {
            if ((mods & m[0]) != 0) {
                controles.keyPress(m[1]);
                pulsadas.push(m[1]);
                teclasSostenidas.add(m[1]);
            }
        }
        int codigo = ConversorTeclas.aCodigoJava(tecla.codigo());
        controles.keyPress(codigo);
        pulsadas.push(codigo);
        teclasSostenidas.add(codigo);
        return pulsadas;
    }

    private void soltar(Deque<Integer> pulsadas) {
        while (!pulsadas.isEmpty()) {
            int tecla = pulsadas.pop();
            try {
                controles.keyRelease(tecla);
            } catch (IllegalArgumentException ignorada) {
                // tecla que Robot no sabe soltar en este sistema
            }
            teclasSostenidas.remove(tecla);
        }
    }

    private void esperarHasta(long instanteNs) throws InterruptedException {
        Espera.hasta(instanteNs, corriendo::get);
    }

    private void soltarTodo() {
        for (int tecla : teclasSostenidas) {
            try {
                controles.keyRelease(tecla);
            } catch (IllegalArgumentException ignorada) {
            }
        }
        teclasSostenidas.clear();
    }

    private void esperarHiloAnterior() {
        try {
            hilo.join(ESPERA_HILO_ANTERIOR_MS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
