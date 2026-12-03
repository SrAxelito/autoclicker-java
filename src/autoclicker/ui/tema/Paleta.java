package autoclicker.ui.tema;

import java.awt.Color;

/**
 * Colores de la interfaz. Los neutros salen del tema (claro u oscuro) y el
 * acento del color elegido en Opciones; {@code textoSobreAcento} es el que se
 * lee bien encima del acento (oscuro sobre acentos claros, blanco sobre oscuros).
 */
public record Paleta(
        Color fondo,
        Color tarjeta,
        Color borde,
        Color campo,
        Color texto,
        Color textoSuave,
        Color acento,
        Color exito,
        Color exitoFondo,
        Color exitoBorde,
        Color peligro,
        Color peligroFondo,
        Color deshabilitado,
        Color textoDeshabilitado,
        Color textoSobreAcento) {

    /** La misma paleta con otro acento. */
    public Paleta conAcento(Color nuevo, Color sobre) {
        return new Paleta(fondo, tarjeta, borde, campo, texto, textoSuave, nuevo, exito, exitoFondo, exitoBorde,
                peligro, peligroFondo, deshabilitado, textoDeshabilitado, sobre);
    }

    /** Si el acento es claro (entonces se oscurece al pasar el mouse en vez de aclararse). */
    public boolean acentoClaro() {
        return luminancia(acento) > 0.55;
    }

    static double luminancia(Color c) {
        return (0.2126 * c.getRed() + 0.7152 * c.getGreen() + 0.0722 * c.getBlue()) / 255.0;
    }
}
