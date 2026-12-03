package autoclicker.servicio;

/**
 * Algo que, mientras se cumple, pausa las sesiones (además del monitor activo):
 * por ejemplo, que estés usando el mouse, o que la ventana del juego no esté
 * al frente. Lo consulta el hilo de la sesión cada pocos milisegundos.
 */
public interface CondicionPausa {

    /** true si ahora hay que estar en pausa. */
    boolean bloquea(long ahoraNs);

    /** El mensaje de la pausa, por ejemplo "En pausa: la ventana del juego no está al frente". */
    String motivo();
}
