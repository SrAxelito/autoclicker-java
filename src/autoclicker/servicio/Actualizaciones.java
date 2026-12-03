package autoclicker.servicio;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Pregunta a GitHub cuál es la última versión publicada. */
public final class Actualizaciones {

    static final String URL_ULTIMA = "https://api.github.com/repos/SrAxelito/autoclicker-java/releases/latest";
    public static final String PAGINA_DESCARGAS = "https://github.com/SrAxelito/autoclicker-java/releases/latest";

    private static final Pattern ETIQUETA = Pattern.compile("\"tag_name\"\\s*:\\s*\"v?([0-9]+\\.[0-9]+\\.[0-9]+)\"");
    private static final Pattern PAGINA = Pattern.compile("\"html_url\"\\s*:\\s*\"(https://github\\.com/[^\"]+/releases/tag/[^\"]+)\"");

    /** Una versión publicada y su página de descarga. */
    public record Version(String numero, String pagina) { }

    private Actualizaciones() { }

    /** La última versión publicada, o vacío si no se pudo saber (sin conexión, límite de GitHub…). */
    public static CompletableFuture<Optional<Version>> ultima() {
        HttpRequest pedido = HttpRequest.newBuilder(URI.create(URL_ULTIMA))
                .timeout(Duration.ofSeconds(10))
                .header("Accept", "application/vnd.github+json")
                .header("User-Agent", "AutoClicker-Java")
                .GET().build();
        return HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10))
                .followRedirects(HttpClient.Redirect.NORMAL).build()
                .sendAsync(pedido, HttpResponse.BodyHandlers.ofString())
                .thenApply(r -> r.statusCode() == 200 ? leer(r.body()) : Optional.<Version>empty())
                .exceptionally(e -> Optional.empty());
    }

    static Optional<Version> leer(String json) {
        Matcher m = ETIQUETA.matcher(json);
        if (!m.find()) return Optional.empty();
        Matcher p = PAGINA.matcher(json);
        return Optional.of(new Version(m.group(1), p.find() ? p.group(1) : PAGINA_DESCARGAS));
    }

    /** Si {@code nueva} es mayor que {@code actual} (X.Y.Z). Con una versión de desarrollo, nunca. */
    public static boolean esMasNueva(String nueva, String actual) {
        int[] a = partes(nueva);
        int[] b = partes(actual);
        if (a == null || b == null) return false;
        for (int i = 0; i < 3; i++) {
            if (a[i] != b[i]) return a[i] > b[i];
        }
        return false;
    }

    private static int[] partes(String v) {
        if (v == null || !v.matches("v?[0-9]+\\.[0-9]+\\.[0-9]+")) return null;
        String[] s = v.replaceFirst("^v", "").split("\\.");
        return new int[]{Integer.parseInt(s[0]), Integer.parseInt(s[1]), Integer.parseInt(s[2])};
    }
}
