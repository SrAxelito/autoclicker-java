package autoclicker.servicio;

import com.github.kwhat.jnativehook.keyboard.NativeKeyEvent;
import com.github.kwhat.jnativehook.mouse.NativeMouseEvent;
import com.github.kwhat.jnativehook.mouse.NativeMouseWheelEvent;

import java.util.concurrent.TimeUnit;

/**
 * "Pausa al volver": se da cuenta de que el usuario está usando el mouse o el
 * teclado y, mientras tanto (y hasta N segundos después de la última vez),
 * pausa las sesiones.
 *
 * Recibe todo lo que escucha {@link AtajoService} y descarta lo que hizo el
 * propio programa (ver {@link ActividadPropia}).
 */
public final class VigilanteUsuario implements EntradaListener, CondicionPausa {

    private final ActividadPropia propia;
    private volatile boolean activo;
    private volatile long esperaNs = TimeUnit.SECONDS.toNanos(5);
    private volatile long ultimaActividadNs = Long.MIN_VALUE / 2;

    public VigilanteUsuario() {
        this(ActividadPropia.global());
    }

    VigilanteUsuario(ActividadPropia propia) {
        this.propia = propia;
    }

    /**
     * @param activar  si se pausa al usar el mouse o el teclado
     * @param segundos cuánto esperar sin actividad antes de reanudar
     */
    public void configurar(boolean activar, int segundos) {
        this.esperaNs = TimeUnit.SECONDS.toNanos(Math.max(1, segundos));
        this.activo = activar;
    }

    public boolean estaActivo() {
        return activo;
    }

    /** El usuario hizo algo en ese instante. */
    void registrarActividad(long instanteNs) {
        ultimaActividadNs = instanteNs;
    }

    @Override
    public boolean bloquea(long ahoraNs) {
        return activo && ahoraNs - ultimaActividadNs < esperaNs;
    }

    @Override
    public String motivo() {
        return "En pausa: estás usando el mouse o el teclado (sigue sola al dejarlos "
                + TimeUnit.NANOSECONDS.toSeconds(esperaNs) + " s)";
    }

    // ---- Avisos de la escucha global ----

    @Override
    public void teclaPresionada(NativeKeyEvent e, long instanteNs) {
        int codigo = ConversorTeclas.aCodigoJava(e.getKeyCode());
        if (!propia.esTeclaPropia(codigo, instanteNs)) registrarActividad(instanteNs);
    }

    @Override
    public void botonPresionado(NativeMouseEvent e, long instanteNs) {
        if (!propia.esBotonPropio(instanteNs)) registrarActividad(instanteNs);
    }

    @Override
    public void ruedaMovida(NativeMouseWheelEvent e, long instanteNs) {
        if (!propia.esBotonPropio(instanteNs)) registrarActividad(instanteNs);
    }

    @Override
    public void mouseMovido(int x, int y, long instanteNs) {
        if (!propia.esMovimientoPropio(instanteNs)) registrarActividad(instanteNs);
    }
}
