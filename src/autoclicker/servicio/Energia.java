package autoclicker.servicio;

import java.io.IOException;
import java.util.List;
import java.util.Locale;

/** Suspender o apagar el equipo con el comando de cada sistema. */
public final class Energia {

    public enum Accion {
        NADA("Nada"), SUSPENDER("Suspender"), APAGAR("Apagar el PC");

        private final String texto;

        Accion(String texto) {
            this.texto = texto;
        }

        @Override
        public String toString() {
            return texto;
        }
    }

    private Energia() { }

    /** El comando para hacer la acción en el sistema dado (por su os.name); vacío si no hay. */
    static List<String> comando(Accion accion, String sistema) {
        String os = sistema.toLowerCase(Locale.ROOT);
        if (accion == Accion.NADA) return List.of();
        if (os.contains("win")) {
            return (accion == Accion.APAGAR)
                    ? List.of("shutdown", "/s", "/t", "0")
                    : List.of("rundll32.exe", "powrprof.dll,SetSuspendState", "0,1,0");
        }
        if (os.contains("mac")) {
            return (accion == Accion.APAGAR)
                    ? List.of("osascript", "-e", "tell application \"System Events\" to shut down")
                    : List.of("pmset", "sleepnow");
        }
        return (accion == Accion.APAGAR) ? List.of("systemctl", "poweroff") : List.of("systemctl", "suspend");
    }

    /** Lo hace ya. @throws IOException si el sistema no dejó ejecutar el comando */
    public static void hacer(Accion accion) throws IOException {
        List<String> c = comando(accion, System.getProperty("os.name", ""));
        if (!c.isEmpty()) new ProcessBuilder(c).start();
    }
}
