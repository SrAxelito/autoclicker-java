package autoclicker;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Cierra el programa y lo vuelve a abrir (por ejemplo, al cargar un perfil,
 * para que todas las pestañas lean los ajustes nuevos).
 */
public final class Reinicio {

    private static volatile InstanciaUnica instancia;

    private Reinicio() { }

    static void configurar(InstanciaUnica deEsteProceso) {
        instancia = deEsteProceso;
    }

    /** Abre una copia nueva y cierra esta. Si no se puede abrir, no cierra y devuelve false. */
    public static boolean ahora() {
        List<String> comando = comando(ProcessHandle.current().info().command(),
                ProcessHandle.current().info().arguments(), System.getProperty("java.class.path"));
        if (comando.isEmpty()) return false;
        // Suelta el candado antes de abrir la copia nueva, para que no se crea la segunda
        if (instancia != null) instancia.liberar();
        try {
            new ProcessBuilder(comando).start();
        } catch (IOException e) {
            RegistroErrores.error("No se pudo reiniciar", e);
            return false;
        }
        RegistroErrores.info("Reiniciando para aplicar los ajustes");
        System.exit(0);
        return true;
    }

    /**
     * El comando para abrir el programa otra vez. Con el lanzador instalado basta
     * su ruta; con {@code java} sin argumentos conocidos (Windows no los da) se
     * arma con el classpath.
     */
    static List<String> comando(Optional<String> ejecutable, Optional<String[]> argumentos, String classpath) {
        List<String> c = new ArrayList<>();
        if (ejecutable.isEmpty()) return c;
        c.add(ejecutable.get());
        if (argumentos.isPresent() && argumentos.get().length > 0) {
            c.addAll(List.of(argumentos.get()));
        } else if (esJava(ejecutable.get()) && classpath != null && !classpath.isBlank()) {
            c.add("-cp");
            c.add(classpath);
            c.add(Main.class.getName());
        }
        return c;
    }

    private static boolean esJava(String ruta) {
        String archivo = ruta.replace('\\', '/');
        archivo = archivo.substring(archivo.lastIndexOf('/') + 1).toLowerCase(java.util.Locale.ROOT);
        return archivo.equals("java") || archivo.equals("java.exe") || archivo.equals("javaw.exe");
    }
}
