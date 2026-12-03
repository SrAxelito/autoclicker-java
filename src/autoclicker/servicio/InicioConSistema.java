package autoclicker.servicio;

import java.io.IOException;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.concurrent.TimeUnit;

/**
 * Abrir AutoClicker al iniciar Windows (minimizado en la bandeja), con la
 * clave "Run" del usuario en el registro. Solo con el programa instalado o
 * descomprimido (AutoClicker.exe); no con la versión portable.
 */
public final class InicioConSistema {

    static final String CLAVE = "HKCU\\Software\\Microsoft\\Windows\\CurrentVersion\\Run";
    static final String VALOR = "AutoClicker";
    /** Argumento con el que se abre al iniciar Windows. */
    public static final String ARGUMENTO = "--minimizado";

    private InicioConSistema() { }

    /** El ejecutable para registrar, si se puede (Windows y AutoClicker.exe). */
    public static Optional<String> ejecutable() {
        if (!System.getProperty("os.name", "").toLowerCase(Locale.ROOT).contains("win")) return Optional.empty();
        return ProcessHandle.current().info().command().filter(InicioConSistema::esLanzador);
    }

    static boolean esLanzador(String ruta) {
        String nombre = ruta.replace('\\', '/');
        nombre = nombre.substring(nombre.lastIndexOf('/') + 1);
        return nombre.equalsIgnoreCase("AutoClicker.exe");
    }

    public static boolean disponible() {
        return ejecutable().isPresent();
    }

    public static boolean activado() {
        return disponible() && ejecutar(List.of("reg", "query", CLAVE, "/v", VALOR));
    }

    /** @return si quedó como se pidió */
    public static boolean activar(boolean activo) {
        Optional<String> exe = ejecutable();
        if (exe.isEmpty()) return false;
        return activo ? ejecutar(comandoActivar(exe.get())) : ejecutar(List.of("reg", "delete", CLAVE, "/v", VALOR, "/f"));
    }

    static List<String> comandoActivar(String exe) {
        return List.of("reg", "add", CLAVE, "/v", VALOR, "/t", "REG_SZ", "/d", "\"" + exe + "\" " + ARGUMENTO, "/f");
    }

    private static boolean ejecutar(List<String> comando) {
        try {
            Process p = new ProcessBuilder(comando).redirectErrorStream(true).start();
            p.getInputStream().transferTo(java.io.OutputStream.nullOutputStream());
            return p.waitFor(10, TimeUnit.SECONDS) && p.exitValue() == 0;
        } catch (IOException e) {
            return false;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        }
    }
}
