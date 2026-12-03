package autoclicker.ui.tema;

/**
 * Tema que eligió el usuario en Opciones. "Sistema" sigue el modo claro u
 * oscuro del sistema operativo; los otros dos fijan uno.
 */
public enum PreferenciaTema {

    SISTEMA("Sistema"),
    CLARO("Claro"),
    OSCURO("Oscuro");

    private final String nombre;

    PreferenciaTema(String nombre) {
        this.nombre = nombre;
    }

    /** El tema que se ve con esta preferencia, sabiendo si el sistema está en modo oscuro. */
    public TemaVisual resolver(boolean sistemaOscuro) {
        return switch (this) {
            case CLARO -> TemaVisual.CLARO;
            case OSCURO -> TemaVisual.OSCURO;
            case SISTEMA -> sistemaOscuro ? TemaVisual.OSCURO : TemaVisual.CLARO;
        };
    }

    /**
     * La preferencia guardada con ese nombre. Sin nada guardado (primera vez)
     * se sigue al sistema; un nombre desconocido se toma como Claro.
     */
    public static PreferenciaTema desde(String guardada) {
        if (guardada == null) return SISTEMA;
        for (PreferenciaTema p : values()) {
            if (p.name().equals(guardada)) return p;
        }
        return CLARO;
    }

    @Override
    public String toString() {
        return nombre;
    }
}
