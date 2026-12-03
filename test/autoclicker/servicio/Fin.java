package autoclicker.servicio;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertTrue;

/** Listener de prueba: guarda los mensajes y deja esperar el final de la sesión. */
final class Fin implements EstadoListener {

    private final CountDownLatch termino = new CountDownLatch(1);
    private final List<String> mensajes = new ArrayList<>();
    private volatile String mensajeFinal;

    @Override public synchronized void alCambiarEstado(String mensaje) { mensajes.add(mensaje); }

    @Override public void alTerminar(String mensaje) {
        mensajeFinal = mensaje;
        termino.countDown();
    }

    /** Espera a que termine (falla la prueba si tarda más de 5 s) y devuelve el mensaje final. */
    String esperar() throws InterruptedException {
        assertTrue(termino.await(5, TimeUnit.SECONDS), "la sesión no terminó a tiempo");
        return mensajeFinal;
    }

    synchronized List<String> mensajes() { return List.copyOf(mensajes); }
}
