package autoclicker;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.channels.FileChannel;
import java.nio.channels.FileLock;
import java.nio.channels.OverlappingFileLockException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;

/**
 * Evita que haya dos AutoClicker abiertos a la vez: los dos escucharían F6 y
 * una sola pulsación arrancaría dos sesiones de clics.
 *
 * La primera instancia toma un candado sobre un archivo de la carpeta de
 * datos y abre un puerto local (solo 127.0.0.1) cuyo número deja en otro
 * archivo. Si se abre una segunda, no consigue el candado: avisa a la primera
 * por ese puerto para que muestre su ventana, y se cierra.
 */
public final class InstanciaUnica {

    private static final String SALUDO = "mostrar";

    private final Path carpeta;
    private FileChannel canal;
    private FileLock candado;
    private ServerSocket servidor;

    public InstanciaUnica(Path carpeta) {
        this.carpeta = carpeta;
    }

    /**
     * Intenta ser la única instancia.
     *
     * @param alPedirMostrar se ejecuta (en un hilo aparte) cuando otra instancia
     *                       pide que esta muestre su ventana
     * @return true si esta es la única; false si ya había otra (a la que se avisó)
     */
    public boolean adquirir(Runnable alPedirMostrar) {
        try {
            Files.createDirectories(carpeta);
            canal = FileChannel.open(carpeta.resolve("instancia.lock"),
                    StandardOpenOption.CREATE, StandardOpenOption.WRITE);
            candado = canal.tryLock();
        } catch (OverlappingFileLockException e) {
            candado = null;   // la tiene otra instancia dentro de esta misma JVM
        } catch (IOException | RuntimeException e) {
            return true;   // si no se puede comprobar, no se impide abrir el programa
        }
        if (candado == null) {
            avisarALaOtra();
            return false;
        }
        escuchar(alPedirMostrar);
        return true;
    }

    private void escuchar(Runnable alPedirMostrar) {
        try {
            servidor = new ServerSocket(0, 5, InetAddress.getLoopbackAddress());
            Files.writeString(carpeta.resolve("instancia.puerto"), String.valueOf(servidor.getLocalPort()));
            Thread hilo = new Thread(() -> {
                while (!servidor.isClosed()) {
                    try (Socket cliente = servidor.accept(); InputStream entrada = cliente.getInputStream()) {
                        cliente.setSoTimeout(1_000);
                        String mensaje = new String(entrada.readNBytes(SALUDO.length()), StandardCharsets.UTF_8);
                        if (SALUDO.equals(mensaje)) alPedirMostrar.run();
                    } catch (IOException e) {
                        // cliente raro o servidor cerrado: se sigue (o se sale del bucle)
                    }
                }
            }, "instancia-unica");
            hilo.setDaemon(true);
            hilo.start();
        } catch (IOException e) {
            // Sin puerto no se puede traer la ventana al frente, pero el candado sigue
        }
    }

    private void avisarALaOtra() {
        try {
            int puerto = Integer.parseInt(Files.readString(carpeta.resolve("instancia.puerto")).trim());
            try (Socket socket = new Socket(InetAddress.getLoopbackAddress(), puerto);
                 OutputStream salida = socket.getOutputStream()) {
                salida.write(SALUDO.getBytes(StandardCharsets.UTF_8));
            }
        } catch (IOException | RuntimeException e) {
            // La otra no responde: igual no se abre una segunda
        }
    }

    /** Suelta el candado y cierra el puerto (al salir del programa). */
    public void liberar() {
        try {
            if (servidor != null) servidor.close();
            if (candado != null) candado.release();
            if (canal != null) canal.close();
        } catch (IOException ignorada) {
            // Al salir no importa
        }
    }
}
