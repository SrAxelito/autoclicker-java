package autoclicker.persistencia;

import java.nio.file.Path;
import java.util.Locale;

/**
 * Carpeta donde AutoClicker guarda sus archivos (la biblioteca nativa de
 * JNativeHook, la última grabación de cada pestaña), según el sistema:
 * <ul>
 *   <li>Windows: %LOCALAPPDATA%\AutoClicker</li>
 *   <li>macOS: ~/Library/Application Support/AutoClicker</li>
 *   <li>Linux: $XDG_DATA_HOME/autoclicker o ~/.local/share/autoclicker</li>
 * </ul>
 */
public final class CarpetaDatos {

    private CarpetaDatos() { }

    public static Path usuario() {
        String sistema = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
        String inicio = System.getProperty("user.home");
        if (sistema.contains("win")) {
            String local = System.getenv("LOCALAPPDATA");
            return Path.of(local != null && !local.isBlank() ? local : inicio, "AutoClicker");
        }
        if (sistema.contains("mac")) {
            return Path.of(inicio, "Library", "Application Support", "AutoClicker");
        }
        String xdg = System.getenv("XDG_DATA_HOME");
        Path datos = (xdg != null && !xdg.isBlank()) ? Path.of(xdg) : Path.of(inicio, ".local", "share");
        return datos.resolve("autoclicker");
    }
}
