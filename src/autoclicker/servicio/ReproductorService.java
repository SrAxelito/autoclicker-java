package autoclicker.servicio;

import autoclicker.modelo.EventoMacro;
import autoclicker.modelo.EventoMacro.*;
import autoclicker.modelo.Grabacion;
import autoclicker.modelo.Velocidad;

import java.awt.AWTException;
import java.awt.Robot;
import java.awt.event.InputEvent;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Reproduce una grabación con Robot respetando sus tiempos (o acelerándolos
 * o frenándolos según la {@link Velocidad}), las veces indicadas
 * (0 = hasta detener), en un hilo aparte.
 */
public class ReproductorService {

    private static final long DURACION_MINIMA_MS = 50;
    /** Cuánto se espera a que termine el hilo de la reproducción anterior antes de rendirse. */
    private static final long ESPERA_HILO_ANTERIOR_MS = 200;

    private final Controles controles;
    private final AtomicBoolean corriendo = new AtomicBoolean(false);
    private volatile EstadoListener listener = EstadoListener.NINGUNO;

    // Progreso de la reproducción en curso: lo escribe su hilo y lo lee la interfaz
    private volatile int repeticionesTotales;
    private volatile int repeticionesHechas;
    private volatile long inicioRepeticionNs;
    private volatile long duracionRepeticionNs;
    private Thread hilo;

    // Solo los usa el hilo de reproducción
    private final Set<Integer> teclasSostenidas = new HashSet<>();
    private final Set<Integer> botonesSostenidos = new HashSet<>();

    public ReproductorService() throws AWTException {
        this(new Robot());
    }

    public ReproductorService(Robot robot) {
        this(conEsperaDesactivada(robot));
    }

    /** Permite inyectar los controles (en las pruebas, unos falsos). */
    public ReproductorService(Controles controles) {
        this.controles = controles;
    }

    private static Controles conEsperaDesactivada(Robot robot) {
        robot.setAutoWaitForIdle(false);
        return new ControlesRobot(robot);
    }

    public void setListener(EstadoListener listener) {
        this.listener = (listener != null) ? listener : EstadoListener.NINGUNO;
    }

    /**
     * true desde que se inicia una reproducción hasta que termina o se pide detenerla.
     * Es la fuente de verdad para la interfaz: se puede leer desde cualquier hilo.
     */
    public boolean estaCorriendo() {
        return corriendo.get();
    }

    /**
     * Inicia la reproducción.
     * @return false si no se inició (grabación vacía o ya hay una reproducción en
     *         marcha); en ese caso no habrá avisos nuevos al listener
     */
    public boolean iniciar(Grabacion grabacion, int repeticiones) {
        return iniciar(grabacion, repeticiones, Velocidad.NORMAL);
    }

    /**
     * Inicia la reproducción a la velocidad indicada.
     * @return false si no se inició (grabación vacía o ya hay una reproducción en
     *         marcha); en ese caso no habrá avisos nuevos al listener
     */
    public synchronized boolean iniciar(Grabacion grabacion, int repeticiones, Velocidad velocidad) {
        if (velocidad == null) throw new IllegalArgumentException("La velocidad no puede ser nula.");
        if (repeticiones < 0) throw new IllegalArgumentException("Las repeticiones no pueden ser negativas.");
        if (grabacion.estaVacia()) return false;
        if (hilo != null && hilo.isAlive()) {
            if (corriendo.get()) return false;   // ya hay una reproducción en marcha
            // La anterior ya se detuvo y su hilo está soltando teclas y avisando:
            // tarda muy poco, así que se le espera en lugar de perder la pulsación.
            esperarHiloAnterior();
            if (hilo.isAlive()) return false;
        }
        corriendo.set(true);
        hilo = new Thread(() -> ejecutar(grabacion, repeticiones, velocidad), "hilo-reproduccion");
        hilo.setDaemon(true);
        hilo.start();
        return true;
    }

    public synchronized void detener() {
        corriendo.set(false);
        if (hilo != null) hilo.interrupt();
    }

    /**
     * Parte de la reproducción ya hecha, de 0 a 1, contando la repetición en
     * curso; -1 si se repite hasta detener o no hay reproducción.
     */
    public double progreso() {
        int total = repeticionesTotales;
        if (total <= 0 || !corriendo.get()) return -1;
        double actual = (double) (System.nanoTime() - inicioRepeticionNs) / Math.max(1, duracionRepeticionNs);
        return Math.min(1.0, (repeticionesHechas + Math.min(1.0, Math.max(0.0, actual))) / total);
    }

    /** Milisegundos que faltan para terminar; -1 si se repite hasta detener o no hay reproducción. */
    public long milisegundosRestantes() {
        int total = repeticionesTotales;
        if (total <= 0 || !corriendo.get()) return -1;
        long restanteActual = Math.max(0, duracionRepeticionNs - (System.nanoTime() - inicioRepeticionNs));
        long restantes = restanteActual + (long) Math.max(0, total - repeticionesHechas - 1) * duracionRepeticionNs;
        return restantes / 1_000_000L;
    }

    /** Número de la repetición en curso (1, 2, 3...). */
    public int repeticionActual() {
        return repeticionesHechas + 1;
    }

    // ---- Lógica interna ----

    private void ejecutar(Grabacion grabacion, int repeticiones, Velocidad velocidad) {
        boolean infinito = repeticiones == 0;
        long duracion = duracionDeUnaRepeticion(grabacion, velocidad);
        String sufijo = (velocidad == Velocidad.NORMAL) ? "" : "  ·  " + velocidad.etiqueta();
        repeticionesTotales = repeticiones;
        repeticionesHechas = 0;
        duracionRepeticionNs = duracion * 1_000_000L;
        inicioRepeticionNs = System.nanoTime();
        int hechas = 0;
        String mensajeFinal = "Detenido";
        try {
            while (corriendo.get() && (infinito || hechas < repeticiones)) {
                listener.alCambiarEstado((infinito
                        ? "Reproduciendo… repetición " + (hechas + 1)
                        : "Reproduciendo… " + (hechas + 1) + " de " + repeticiones) + sufijo);

                long inicio = System.nanoTime();
                inicioRepeticionNs = inicio;
                for (EventoMacro evento : grabacion.eventos()) {
                    if (!corriendo.get()) break;
                    esperarHasta(inicio, velocidad.escalar(evento.tiempoMs()));
                    if (!corriendo.get()) break;
                    ejecutar(evento);
                }
                if (!corriendo.get()) break;
                esperarHasta(inicio, duracion);
                hechas++;
                repeticionesHechas = hechas;
            }
            mensajeFinal = (!infinito && hechas >= repeticiones)
                    ? "Terminado — " + repeticiones(hechas)
                    : "Detenido — " + repeticiones(hechas) + " completa" + (hechas == 1 ? "" : "s");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            mensajeFinal = "Detenido — " + repeticiones(hechas) + " completa" + (hechas == 1 ? "" : "s");
        } finally {
            soltarTodo();
            corriendo.set(false);
            listener.alTerminar(mensajeFinal);
        }
    }

    private void ejecutar(EventoMacro evento) {
        switch (evento) {
            case MovimientoMouse m -> controles.mouseMove(m.x(), m.y());
            case PresionBoton p -> {
                controles.mouseMove(p.x(), p.y());
                int mascara = mascara(p.boton());
                if (mascara != 0) {
                    controles.mousePress(mascara);
                    botonesSostenidos.add(p.boton());
                }
            }
            case SueltaBoton s -> {
                controles.mouseMove(s.x(), s.y());
                int mascara = mascara(s.boton());
                if (mascara != 0) {
                    controles.mouseRelease(mascara);
                    botonesSostenidos.remove(s.boton());
                }
            }
            case RuedaMouse r -> controles.mouseWheel(r.giro());
            case PresionTecla t -> {
                try {
                    controles.keyPress(t.codigoTecla());
                    teclasSostenidas.add(t.codigoTecla());
                } catch (IllegalArgumentException ignorada) {
                    // tecla que Robot no sabe presionar en este sistema
                }
            }
            case SueltaTecla t -> {
                try {
                    controles.keyRelease(t.codigoTecla());
                } catch (IllegalArgumentException ignorada) {
                }
                teclasSostenidas.remove(t.codigoTecla());
            }
        }
    }

    /**
     * Espera hasta el momento indicado de la repetición durmiendo el hilo, sin
     * espera activa: así reproducir una grabación no ocupa un núcleo del procesador.
     */
    private void esperarHasta(long inicioNanos, long milisegundos) throws InterruptedException {
        Espera.hasta(inicioNanos + milisegundos * 1_000_000L, corriendo::get);
    }

    /** Lo que dura cada repetición a esa velocidad (nunca menos de {@value #DURACION_MINIMA_MS} ms). */
    static long duracionDeUnaRepeticion(Grabacion grabacion, Velocidad velocidad) {
        return Math.max(velocidad.escalar(grabacion.duracionMs()), DURACION_MINIMA_MS);
    }

    /** Suelta todo lo que haya quedado presionado, por si se detuvo a mitad. */
    private void soltarTodo() {
        for (int codigo : teclasSostenidas) {
            try { controles.keyRelease(codigo); } catch (IllegalArgumentException ignorada) { }
        }
        for (int boton : botonesSostenidos) {
            int mascara = mascara(boton);
            if (mascara != 0) controles.mouseRelease(mascara);
        }
        teclasSostenidas.clear();
        botonesSostenidos.clear();
    }

    private void esperarHiloAnterior() {
        try {
            hilo.join(ESPERA_HILO_ANTERIOR_MS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private static int mascara(int boton) {
        try {
            return InputEvent.getMaskForButton(boton);
        } catch (IllegalArgumentException e) {
            return 0; // botón que este mouse o sistema no soporta
        }
    }

    private static String repeticiones(int n) {
        return n + (n == 1 ? " repetición" : " repeticiones");
    }
}