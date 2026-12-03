package autoclicker.servicio;

import java.util.Locale;
import java.util.function.Supplier;

/**
 * "Solo con el juego al frente": pausa las sesiones mientras la ventana que
 * está al frente no es la del juego elegido. Se reconoce por un texto de su
 * título (por ejemplo, "Minecraft"), sin distinguir mayúsculas.
 */
public final class VentanaJuego implements CondicionPausa {

    private final Supplier<String> tituloAlFrente;
    private volatile String buscado;

    /** @param tituloAlFrente título de la ventana activa (null si no se puede saber) */
    public VentanaJuego(Supplier<String> tituloAlFrente) {
        this.tituloAlFrente = tituloAlFrente;
    }

    /** El texto que debe tener el título del juego; null o vacío = no se usa. */
    public void setBuscado(String texto) {
        this.buscado = (texto == null || texto.isBlank()) ? null : texto.trim();
    }

    public String buscado() {
        return buscado;
    }

    @Override
    public boolean bloquea(long ahoraNs) {
        String texto = buscado;
        if (texto == null) return false;
        String titulo = tituloAlFrente.get();
        if (titulo == null) return false;   // si no se puede saber, no se pausa
        return !titulo.toLowerCase(Locale.ROOT).contains(texto.toLowerCase(Locale.ROOT));
    }

    @Override
    public String motivo() {
        return "En pausa: \"" + buscado + "\" no está al frente";
    }
}
