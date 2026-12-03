package autoclicker.servicio;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import java.util.regex.Pattern;

/** Manda avisos a un canal de Discord con un webhook (la URL se crea en los ajustes del canal). */
public final class Discord {

    private static final Pattern URL_VALIDA = Pattern.compile(
            "https://(ptb\\.|canary\\.)?(discord|discordapp)\\.com/api/webhooks/\\d+/[\\w-]+/?");
    private static final int LARGO_MAXIMO = 1_900; // Discord admite hasta 2000 caracteres

    private Discord() { }

    public static boolean esUrlValida(String url) {
        return url != null && URL_VALIDA.matcher(url.trim()).matches();
    }

    /** Manda el mensaje sin bloquear; el resultado dice si Discord lo aceptó. */
    public static CompletableFuture<Boolean> enviar(String url, String mensaje) {
        if (!esUrlValida(url)) return CompletableFuture.completedFuture(false);
        HttpRequest pedido = HttpRequest.newBuilder(URI.create(url.trim()))
                .timeout(Duration.ofSeconds(10))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(json(mensaje)))
                .build();
        return HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build()
                .sendAsync(pedido, HttpResponse.BodyHandlers.discarding())
                .thenApply(r -> r.statusCode() / 100 == 2)
                .exceptionally(e -> false);
    }

    /** El cuerpo que espera Discord: {"content": "..."}, con el texto escapado. */
    static String json(String mensaje) {
        String texto = (mensaje.length() > LARGO_MAXIMO) ? mensaje.substring(0, LARGO_MAXIMO) + "…" : mensaje;
        StringBuilder sb = new StringBuilder("{\"username\":\"AutoClicker\",\"content\":\"");
        for (char c : texto.toCharArray()) {
            switch (c) {
                case '"' -> sb.append("\\\"");
                case '\\' -> sb.append("\\\\");
                case '\n' -> sb.append("\\n");
                case '\r' -> sb.append("\\r");
                case '\t' -> sb.append("\\t");
                default -> {
                    if (c < 0x20) sb.append(String.format("\\u%04x", (int) c));
                    else sb.append(c);
                }
            }
        }
        return sb.append("\"}").toString();
    }
}
