package autoclicker.servicio;

import autoclicker.modelo.ConfiguracionClics;

import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * Filtro que decide si una acción de clic o pulsación puede ejecutarse según
 * el monitor en el que se encuentre el cursor.
 *
 * Es una clase pura sin dependencias de AWT, lo que permite probarla en
 * entornos headless. Recibe la hora actual en nanosegundos (System.nanoTime())
 * y aplica la regla de espera de 500 ms consecutivos tras volver de otro monitor
 * antes de reanudar la actividad.
 *
 * Mientras está en pausa distingue si el cursor está en otro monitor o si el
 * monitor objetivo ya no está conectado, para mostrar el mensaje correcto.
 * Si el monitor se conecta (o se desconecta) durante la pausa, vuelve a
 * avisar {@link CambioEstado#PAUSADO} para que se actualice el mensaje.
 */
public class FiltroMonitor {

    public static final long ESPERA_REANUDACION_NS = TimeUnit.MILLISECONDS.toNanos(500);

    public enum CambioEstado {
        NINGUNO,
        PAUSADO,
        REANUDADO
    }

    public record Decision(boolean puedeActuar, CambioEstado cambio) {
        public boolean cambioDeEstado() {
            return cambio != CambioEstado.NINGUNO;
        }
    }

    private final int monitor;
    private final UbicacionCursor ubicacion;
    private final long esperaReanudacionNs;
    private final List<CondicionPausa> condiciones;

    private boolean pausado;
    private String motivoPausa;
    private long instanteRetornoNs;

    public FiltroMonitor(int monitor, UbicacionCursor ubicacion) {
        this(monitor, ubicacion, ESPERA_REANUDACION_NS);
    }

    public FiltroMonitor(int monitor, UbicacionCursor ubicacion, long esperaReanudacionNs) {
        this(monitor, ubicacion, esperaReanudacionNs, List.of());
    }

    /**
     * @param condiciones otras razones para pausar (usuario presente, ventana del juego...),
     *                    que se revisan después del monitor
     */
    public FiltroMonitor(int monitor, UbicacionCursor ubicacion, long esperaReanudacionNs,
                         List<CondicionPausa> condiciones) {
        this.monitor = monitor;
        this.ubicacion = (ubicacion != null) ? ubicacion : () -> true;
        this.esperaReanudacionNs = esperaReanudacionNs;
        this.condiciones = (condiciones != null) ? List.copyOf(condiciones) : List.of();
        this.pausado = false;
        this.instanteRetornoNs = -1;
    }

    public boolean esTodos() {
        return monitor == ConfiguracionClics.TODOS_LOS_MONITORES;
    }

    public int monitor() {
        return monitor;
    }

    public boolean estaPausado() {
        return pausado;
    }

    /** true si la pausa actual se debe a que el monitor objetivo no está conectado. */
    public boolean monitorDesconectado() {
        return pausado && mensajeDesconectado().equals(motivoPausa);
    }

    public String mensajePausa() {
        return (motivoPausa != null) ? motivoPausa : mensajeFuera();
    }

    private String mensajeFuera() {
        return "En pausa: el cursor está fuera del Monitor " + (monitor + 1);
    }

    private String mensajeDesconectado() {
        return "En pausa: el Monitor " + (monitor + 1) + " no está conectado";
    }

    /** Por qué habría que estar en pausa ahora, o null si se puede actuar. */
    private String motivoDeBloqueo(long ahoraNs) {
        if (!esTodos() && !ubicacion.estaEnMonitorObjetivo()) {
            return ubicacion.monitorConectado() ? mensajeFuera() : mensajeDesconectado();
        }
        for (CondicionPausa condicion : condiciones) {
            if (condicion.bloquea(ahoraNs)) return condicion.motivo();
        }
        return null;
    }

    /**
     * Evalúa si en el instante dado se puede ejecutar la acción programada.
     * Tras una pausa, se reanuda cuando no hay ningún motivo durante 500 ms seguidos.
     * Si durante la pausa cambia el motivo (por ejemplo, el monitor se desconecta),
     * se vuelve a avisar {@link CambioEstado#PAUSADO} para actualizar el mensaje.
     *
     * @param ahoraNs marca de tiempo en nanosegundos (System.nanoTime())
     * @return la decisión tomada: si puede actuar y si se produjo un cambio de estado
     */
    public Decision evaluar(long ahoraNs) {
        if (esTodos() && condiciones.isEmpty()) {
            return new Decision(true, CambioEstado.NINGUNO);
        }

        String motivo = motivoDeBloqueo(ahoraNs);

        if (pausado) {
            if (motivo != null) {
                // Sigue habiendo motivo: se reinicia cualquier contador de retorno
                instanteRetornoNs = -1;
                if (!motivo.equals(motivoPausa)) {
                    motivoPausa = motivo;
                    return new Decision(false, CambioEstado.PAUSADO);
                }
                return new Decision(false, CambioEstado.NINGUNO);
            }
            if (instanteRetornoNs < 0) {
                instanteRetornoNs = ahoraNs;
            }
            if (ahoraNs - instanteRetornoNs >= esperaReanudacionNs) {
                // 500 ms seguidos sin motivo: reanudar
                pausado = false;
                motivoPausa = null;
                instanteRetornoNs = -1;
                return new Decision(true, CambioEstado.REANUDADO);
            }
            return new Decision(false, CambioEstado.NINGUNO);
        }

        if (motivo == null) {
            return new Decision(true, CambioEstado.NINGUNO);
        }
        pausado = true;
        motivoPausa = motivo;
        instanteRetornoNs = -1;
        return new Decision(false, CambioEstado.PAUSADO);
    }
}
