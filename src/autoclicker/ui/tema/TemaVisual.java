package autoclicker.ui.tema;

import java.awt.Color;

/**
 * Temas disponibles para la interfaz.
 */
public enum TemaVisual {

    /** "Porcelana": blancos limpios y grises fríos. */
    CLARO("Claro", false, new Paleta(
            new Color(0xF5F6F8),   // fondo
            Color.WHITE,           // tarjeta
            new Color(0xE5E7EC),   // borde
            new Color(0xF3F4F7),   // campo
            new Color(0x12141C),   // texto
            new Color(0x687082),   // textoSuave
            Acento.PREDETERMINADO.color(false),
            new Color(0x059669),   // exito
            new Color(0xECFDF5),   // exitoFondo
            new Color(0xA7F3D0),   // exitoBorde
            new Color(0xDC2626),   // peligro
            new Color(0xFEF2F2),   // peligroFondo
            new Color(0xECEEF2),   // deshabilitado
            new Color(0xA5ABB8),   // textoDeshabilitado
            Acento.PREDETERMINADO.textoEncima(false))),

    /** "Medianoche": casi negro con un tono frío; las tarjetas se separan por luz, no por bordes. */
    OSCURO("Oscuro", true, new Paleta(
            new Color(0x0B0D12),
            new Color(0x141821),
            new Color(0x1F2430),
            new Color(0x0F1218),
            new Color(0xE8ECF3),
            new Color(0x8A93A6),
            Acento.PREDETERMINADO.color(true),
            new Color(0x34D399),
            new Color(0x0F2A22),
            new Color(0x1D4D3D),
            new Color(0xF87171),
            new Color(0x2E1518),
            new Color(0x1A1F2A),
            new Color(0x535B6E),
            Acento.PREDETERMINADO.textoEncima(true)));

    private final String nombre;
    private final boolean oscuro;
    private final Paleta paleta;

    TemaVisual(String nombre, boolean oscuro, Paleta paleta) {
        this.nombre = nombre;
        this.oscuro = oscuro;
        this.paleta = paleta;
    }

    /** La paleta con el acento predeterminado. */
    public Paleta paleta() {
        return paleta;
    }

    /** La paleta con ese acento. */
    public Paleta paleta(Acento acento) {
        return paleta.conAcento(acento.color(oscuro), acento.textoEncima(oscuro));
    }

    public boolean esOscuro() {
        return oscuro;
    }

    /** Busca un tema por su nombre interno; si no existe devuelve CLARO. */
    public static TemaVisual desde(String nombreInterno) {
        if (nombreInterno != null) {
            for (TemaVisual t : values()) {
                if (t.name().equals(nombreInterno)) return t;
            }
        }
        return CLARO;
    }

    @Override
    public String toString() {
        return nombre;
    }
}
