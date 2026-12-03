package autoclicker;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.logging.FileHandler;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.logging.SimpleFormatter;

/**
 * Guarda los errores en {@code autoclicker.log} (en la carpeta de datos), para
 * poder saber qué pasó después. Son dos archivos de hasta 512 KB que se van
 * turnando, así que nunca crece sin límite.
 */
public final class RegistroErrores {

    private static final Logger REGISTRO = Logger.getLogger("autoclicker");
    private static Path archivo;

    private RegistroErrores() { }

    /** Empieza a guardar en esa carpeta, incluidos los errores que nadie atrapó. */
    public static synchronized void iniciar(Path carpeta) {
        if (archivo != null) return;
        try {
            Files.createDirectories(carpeta);
            System.setProperty("java.util.logging.SimpleFormatter.format",
                    "%1$tF %1$tT %4$s %5$s%6$s%n");
            FileHandler manejador = new FileHandler(
                    carpeta.resolve("autoclicker%g.log").toString(), 512 * 1024, 2, true);
            manejador.setEncoding(StandardCharsets.UTF_8.name());
            manejador.setFormatter(new SimpleFormatter());
            REGISTRO.addHandler(manejador);
            REGISTRO.setUseParentHandlers(false);
            archivo = carpeta.resolve("autoclicker0.log");
        } catch (IOException | RuntimeException e) {
            return;   // sin registro el programa funciona igual
        }
        Thread.setDefaultUncaughtExceptionHandler((hilo, error) ->
                error("Error no controlado en el hilo " + hilo.getName(), error));
        info("AutoClicker " + version() + " · " + sistema());
    }

    public static void error(String mensaje, Throwable causa) {
        REGISTRO.log(Level.SEVERE, mensaje, causa);
    }

    public static void info(String mensaje) {
        REGISTRO.info(mensaje);
    }

    /** Versión del programa (la escriben los scripts de compilación), o "desarrollo". */
    public static String version() {
        String v = RegistroErrores.class.getPackage().getImplementationVersion();
        return (v != null) ? v : "desarrollo";
    }

    public static String sistema() {
        return System.getProperty("os.name") + " " + System.getProperty("os.version")
                + " (" + System.getProperty("os.arch") + "), Java " + System.getProperty("java.version")
                + ", idioma " + Locale.getDefault();
    }

    /**
     * Texto para pegar al pedir ayuda: versión, sistema y las últimas líneas
     * del registro.
     */
    public static String informeParaSoporte(int lineas) {
        StringBuilder sb = new StringBuilder();
        sb.append("AutoClicker ").append(version()).append('\n').append(sistema()).append('\n');
        if (archivo != null && Files.isRegularFile(archivo)) {
            try {
                List<String> todas = Files.readAllLines(archivo, StandardCharsets.UTF_8);
                sb.append("\nÚltimas líneas del registro:\n");
                todas.subList(Math.max(0, todas.size() - lineas), todas.size())
                        .forEach(l -> sb.append(l).append('\n'));
            } catch (IOException | RuntimeException e) {
                sb.append("\n(No se pudo leer el registro)\n");
            }
        }
        return sb.toString();
    }
}
