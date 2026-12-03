package autoclicker.ui.componentes;

import javax.swing.Timer;
import java.util.function.DoubleConsumer;

/**
 * Animaciones cortas de la interfaz: avanza de 0 a 1 en el tiempo pedido, con
 * una curva que arranca rápido y frena suave al final. Solo usa el procesador
 * mientras se mueve. Si las animaciones están desactivadas (Opciones), salta
 * directo al final.
 */
public final class Animacion {

    /** Duraciones de referencia, en milisegundos. */
    public static final int RAPIDA = 140;
    public static final int NORMAL = 220;
    public static final int LENTA = 320;

    private static final int CUADRO_MS = 15; // unos 60 cuadros por segundo
    private static volatile boolean activas = true;

    private final Timer reloj;
    private final long inicio;
    private final int duracion;
    private final DoubleConsumer alAvanzar;
    private final Runnable alTerminar;
    private boolean terminada;

    private Animacion(int duracionMs, DoubleConsumer alAvanzar, Runnable alTerminar) {
        this.duracion = Math.max(1, duracionMs);
        this.alAvanzar = alAvanzar;
        this.alTerminar = (alTerminar != null) ? alTerminar : () -> { };
        this.inicio = System.nanoTime();
        this.reloj = new Timer(CUADRO_MS, e -> cuadro());
        this.reloj.setCoalesce(true);
    }

    public static boolean activas() {
        return activas;
    }

    public static void setActivas(boolean si) {
        activas = si;
    }

    /**
     * Empieza una animación. {@code alAvanzar} recibe el avance ya suavizado
     * (0 → 1) en cada cuadro, siempre en el hilo de Swing; el último es 1.
     */
    public static Animacion correr(int duracionMs, DoubleConsumer alAvanzar, Runnable alTerminar) {
        Animacion a = new Animacion(duracionMs, alAvanzar, alTerminar);
        if (!activas) {
            a.terminar();
        } else {
            a.alAvanzar.accept(0);
            a.reloj.start();
        }
        return a;
    }

    /** Detiene la animación donde esté, sin llamar a {@code alTerminar}. */
    public void cancelar() {
        terminada = true;
        reloj.stop();
    }

    public boolean enCurso() {
        return reloj.isRunning();
    }

    private void cuadro() {
        double t = (System.nanoTime() - inicio) / 1e6 / duracion;
        if (t >= 1) {
            terminar();
            return;
        }
        alAvanzar.accept(suave(t));
    }

    private void terminar() {
        if (terminada) return;
        terminada = true;
        reloj.stop();
        alAvanzar.accept(1);
        alTerminar.run();
    }

    /** Curva "ease out cubic": rápida al principio, suave al llegar. */
    public static double suave(double t) {
        double x = Math.max(0, Math.min(1, t));
        double u = 1 - x;
        return 1 - u * u * u;
    }

    /** Valor intermedio entre a y b. */
    public static double entre(double a, double b, double t) {
        return a + (b - a) * t;
    }
}
