package autoclicker.ui.tema;

import java.awt.Color;

/**
 * Colores de acento que se pueden elegir en Opciones. Cada uno tiene un tono
 * para el tema oscuro y otro (más profundo, para que contraste sobre blanco)
 * para el claro, con el color de texto que se lee encima.
 */
public enum Acento {

    PLATA("Plata", 0xE4E7EE, 0x0B0D12, 0x1C1F27, 0xFFFFFF),
    LAVANDA("Lavanda", 0xA78BFA, 0x1A1236, 0x7357E6, 0xFFFFFF),
    AMBAR("Ámbar", 0xF5B544, 0x2A1C02, 0x9A6108, 0xFFFFFF),
    CORAL("Coral", 0xFF7A6B, 0x3A0F0A, 0xC8412E, 0xFFFFFF),
    LIMA("Lima", 0xB5E550, 0x1A2404, 0x4A7C0A, 0xFFFFFF),
    CELESTE("Celeste hielo", 0x8CCBFF, 0x06233D, 0x1F6FB8, 0xFFFFFF),
    ROSA("Rosa", 0xF58BC2, 0x3B0A24, 0xC2346C, 0xFFFFFF),
    INDIGO("Índigo", 0x8B93FF, 0x10123A, 0x4F5BEA, 0xFFFFFF),
    ARENA("Arena", 0xD8C3A0, 0x2A2113, 0x7E6036, 0xFFFFFF);

    /** El de siempre, si no se eligió otro. */
    public static final Acento PREDETERMINADO = PLATA;

    private final String nombre;
    private final Color oscuro;
    private final Color sobreOscuro;
    private final Color claro;
    private final Color sobreClaro;

    Acento(String nombre, int oscuro, int sobreOscuro, int claro, int sobreClaro) {
        this.nombre = nombre;
        this.oscuro = new Color(oscuro);
        this.sobreOscuro = new Color(sobreOscuro);
        this.claro = new Color(claro);
        this.sobreClaro = new Color(sobreClaro);
    }

    /** El tono para ese tema. */
    public Color color(boolean temaOscuro) {
        return temaOscuro ? oscuro : claro;
    }

    public Color textoEncima(boolean temaOscuro) {
        return temaOscuro ? sobreOscuro : sobreClaro;
    }

    public static Acento desde(String guardado) {
        if (guardado != null) {
            for (Acento a : values()) {
                if (a.name().equals(guardado)) return a;
            }
        }
        return PREDETERMINADO;
    }

    @Override
    public String toString() {
        return nombre;
    }
}
