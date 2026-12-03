package autoclicker.modelo;

/**
 * Velocidad a la que se reproduce una grabación. Cambia solo los tiempos
 * entre acciones: las acciones son las mismas.
 */
public enum Velocidad {

    LENTA(0.5, "×0.5"),
    NORMAL(1.0, "×1"),
    RAPIDA(2.0, "×2"),
    MUY_RAPIDA(4.0, "×4");

    private final double factor;
    private final String etiqueta;

    Velocidad(double factor, String etiqueta) {
        this.factor = factor;
        this.etiqueta = etiqueta;
    }

    public double factor() {
        return factor;
    }

    public String etiqueta() {
        return etiqueta;
    }

    /** Un instante de la grabación (ms desde que empezó) llevado a esta velocidad. */
    public long escalar(long milisegundos) {
        return Math.round(milisegundos / factor);
    }

    /** La velocidad con ese nombre (por ejemplo, guardada en preferencias), o NORMAL si no existe. */
    public static Velocidad desde(String nombre) {
        if (nombre != null) {
            for (Velocidad v : values()) {
                if (v.name().equals(nombre)) return v;
            }
        }
        return NORMAL;
    }
}
