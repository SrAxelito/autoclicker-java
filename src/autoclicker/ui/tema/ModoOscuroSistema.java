package autoclicker.ui.tema;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

/**
 * Averigua si el sistema operativo está en modo oscuro y avisa cuando cambia.
 *
 * <ul>
 *   <li>Windows: valor AppsUseLightTheme del registro (0 = oscuro).</li>
 *   <li>macOS: AppleInterfaceStyle = Dark.</li>
 *   <li>Linux (GNOME y parecidos): color-scheme 'prefer-dark' o un tema GTK "dark".</li>
 * </ul>
 * Si no se puede saber, se toma como modo claro.
 */
public final class ModoOscuroSistema {

    private static final long SEGUNDOS_ENTRE_REVISIONES = 5;
    private static final long ESPERA_MAXIMA_COMANDO_MS = 2_000;

    private ModoOscuroSistema() { }

    /** true si el sistema está en modo oscuro (tarda unos milisegundos: ejecuta un comando). */
    public static boolean estaActivo() {
        String sistema = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
        try {
            if (sistema.contains("win")) {
                String salida = ejecutar(List.of("reg", "query",
                        "HKCU\\Software\\Microsoft\\Windows\\CurrentVersion\\Themes\\Personalize",
                        "/v", "AppsUseLightTheme"));
                return esOscuroEnWindows(salida);
            }
            if (sistema.contains("mac")) {
                return ejecutar(List.of("defaults", "read", "-g", "AppleInterfaceStyle"))
                        .trim().equalsIgnoreCase("Dark");
            }
            String esquema = ejecutar(List.of("gsettings", "get", "org.gnome.desktop.interface", "color-scheme"));
            if (esquema.contains("prefer-dark")) return true;
            String temaGtk = ejecutar(List.of("gsettings", "get", "org.gnome.desktop.interface", "gtk-theme"));
            return temaGtk.toLowerCase(Locale.ROOT).contains("dark");
        } catch (IOException | RuntimeException e) {
            return false;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        }
    }

    /** Lee la salida de "reg query ... AppsUseLightTheme": REG_DWORD 0x0 es oscuro. */
    static boolean esOscuroEnWindows(String salida) {
        for (String linea : salida.split("\\R")) {
            if (linea.contains("AppsUseLightTheme")) {
                String[] partes = linea.trim().split("\\s+");
                String valor = partes[partes.length - 1];
                return valor.equalsIgnoreCase("0x0") || valor.equals("0");
            }
        }
        return false;
    }

    /**
     * Revisa cada pocos segundos, en un hilo aparte, y llama a {@code alCambiar}
     * (desde ese hilo) cuando el sistema pasa de claro a oscuro o al revés.
     *
     * @param actual lo que se sabe ahora, para avisar solo de los cambios
     * @return el servicio que revisa; se puede detener con shutdownNow()
     */
    public static ScheduledExecutorService seguir(boolean actual, Consumer<Boolean> alCambiar) {
        ScheduledExecutorService revisor = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread hilo = new Thread(r, "revision-modo-oscuro");
            hilo.setDaemon(true);
            return hilo;
        });
        boolean[] ultimo = {actual};
        revisor.scheduleWithFixedDelay(() -> {
            boolean ahora = estaActivo();
            if (ahora != ultimo[0]) {
                ultimo[0] = ahora;
                alCambiar.accept(ahora);
            }
        }, SEGUNDOS_ENTRE_REVISIONES, SEGUNDOS_ENTRE_REVISIONES, TimeUnit.SECONDS);
        return revisor;
    }

    private static String ejecutar(List<String> comando) throws IOException, InterruptedException {
        Process proceso = new ProcessBuilder(comando).redirectErrorStream(true).start();
        try (InputStream salida = proceso.getInputStream()) {
            if (!proceso.waitFor(ESPERA_MAXIMA_COMANDO_MS, TimeUnit.MILLISECONDS)) {
                proceso.destroyForcibly();
                return "";
            }
            return new String(salida.readAllBytes(), StandardCharsets.UTF_8);
        }
    }
}
