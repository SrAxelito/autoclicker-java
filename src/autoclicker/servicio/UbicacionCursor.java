package autoclicker.servicio;

/**
 * Consulta si el cursor del mouse se encuentra en el monitor objetivo.
 * Se define como interfaz para permitir pruebas unitarias sin dependencias
 * del entorno gráfico nativo (entornos headless).
 */
@FunctionalInterface
public interface UbicacionCursor {

    /**
     * @return true si el cursor está en el monitor objetivo o si no aplica filtro;
     *         false si está en otro monitor o si no se puede determinar
     */
    boolean estaEnMonitorObjetivo();

    /**
     * Si el monitor objetivo está conectado en este momento. Solo se consulta
     * mientras el cursor está fuera de él, para explicar por qué se pausó.
     *
     * @return true por defecto (se asume conectado si no se puede saber)
     */
    default boolean monitorConectado() {
        return true;
    }
}
