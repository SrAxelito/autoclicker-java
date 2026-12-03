package autoclicker.ui;

import javax.swing.JComponent;
import java.util.List;

/**
 * Un modo de la aplicación que se muestra en su propia pestaña.
 */
interface ModoPanel {

    /** Texto de la pestaña. */
    String titulo();

    /** Contenido de la pestaña. */
    JComponent vista();

    /** Claves de los atajos que deben responder mientras este modo está visible. */
    List<String> clavesAtajo();

    /** true si está grabando, reproduciendo o clicando (no se puede cambiar de pestaña). */
    boolean estaOcupado();

    /** true si está grabando (para mostrarlo distinto, por ejemplo en la bandeja). */
    default boolean estaGrabando() {
        return false;
    }

    /** Lo que dice ahora su barra de estado, por ejemplo "Clicando... 23 clics". */
    String textoEstado();

    /** Avisa a la ventana cada vez que cambia estaOcupado(). */
    void setAlCambiarOcupado(Runnable accion);

    /** Detiene todo lo que esté en marcha (al cerrar la ventana). */
    void detenerTodo();

    /** Guarda los parámetros que el usuario eligió para encontrarlos igual la próxima vez. */
    void guardarParametros();

    /** Si se puede iniciar sola a una hora (Opciones > Programar). */
    default boolean sePuedeProgramar() {
        return false;
    }

    /** Inicia con lo que tenga puesto, si no está ya en marcha (lo usa el horario). */
    default void iniciarProgramado() {
    }
}
