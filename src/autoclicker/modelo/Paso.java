package autoclicker.modelo;

import java.util.Locale;
import java.util.Objects;

/**
 * Un paso de una {@link Rutina}. Los tiempos van en milisegundos.
 */
public sealed interface Paso {

    /** Lo que se muestra en la lista de pasos, por ejemplo "Pulsar E" o "Esperar 2 s". */
    String descripcion();

    /** Clic (o doble clic) donde esté el cursor o en un punto. */
    record Clic(BotonMouse boton, Posicion punto, boolean doble) implements Paso {
        public Clic {
            Objects.requireNonNull(boton, "Falta el botón del clic.");
        }

        @Override public String descripcion() {
            return (doble ? "Doble clic " : "Clic ") + boton.toString().toLowerCase(Locale.ROOT)
                    + (punto == null ? " donde esté el cursor" : " en " + punto);
        }
    }

    /** Mantener un botón del mouse presionado un rato. */
    record MantenerClic(BotonMouse boton, long ms) implements Paso {
        public MantenerClic {
            Objects.requireNonNull(boton, "Falta el botón.");
            if (ms <= 0) throw new IllegalArgumentException("El tiempo debe ser mayor que 0.");
        }

        @Override public String descripcion() {
            return "Mantener clic " + boton.toString().toLowerCase(Locale.ROOT) + " " + Rutina.tiempo(ms);
        }
    }

    /** Pulsar y soltar una tecla o combinación. */
    record Tecla(Atajo tecla) implements Paso {
        public Tecla {
            if (tecla == null || tecla.tipo() != Atajo.Tipo.TECLA) throw new IllegalArgumentException("Falta la tecla.");
        }

        @Override public String descripcion() {
            return "Pulsar " + tecla.nombre();
        }
    }

    /** Mantener una tecla presionada un rato (por ejemplo, W 2 s para caminar). */
    record MantenerTecla(Atajo tecla, long ms) implements Paso {
        public MantenerTecla {
            if (tecla == null || tecla.tipo() != Atajo.Tipo.TECLA) throw new IllegalArgumentException("Falta la tecla.");
            if (ms <= 0) throw new IllegalArgumentException("El tiempo debe ser mayor que 0.");
        }

        @Override public String descripcion() {
            return "Mantener " + tecla.nombre() + " " + Rutina.tiempo(ms);
        }
    }

    /** No hacer nada un rato. */
    record Esperar(long ms) implements Paso {
        public Esperar {
            if (ms < 0) throw new IllegalArgumentException("La espera no puede ser negativa.");
        }

        @Override public String descripcion() {
            return "Esperar " + Rutina.tiempo(ms);
        }
    }

    /** Mover el mouse: a un punto, o desde donde esté (dx, dy), por ejemplo para girar la cámara. */
    record MoverMouse(int x, int y, boolean relativo) implements Paso {
        @Override public String descripcion() {
            return relativo
                    ? "Mover el mouse " + (x >= 0 ? "+" : "") + x + ", " + (y >= 0 ? "+" : "") + y
                    : "Mover el mouse a X: " + x + ", Y: " + y;
        }
    }

    /**
     * Esperar a que un punto de la pantalla tenga un color (o a que deje de
     * tenerlo): por ejemplo, a que se hunda el corcho al pescar.
     *
     * @param rgb        color como 0xRRGGBB
     * @param tolerancia cuánto puede diferir cada canal (0 = exacto, 255 = cualquiera)
     * @param cambie     true: esperar a que el punto deje de tener ese color
     * @param maximoMs   si pasa este tiempo, se sigue igual (0 = esperar sin límite)
     */
    record EsperarColor(int x, int y, int rgb, int tolerancia, boolean cambie, long maximoMs) implements Paso {
        public static final int TOLERANCIA_MAXIMA = 255;

        public EsperarColor {
            if (rgb < 0 || rgb > 0xFFFFFF) throw new IllegalArgumentException("Color no válido.");
            if (tolerancia < 0 || tolerancia > TOLERANCIA_MAXIMA) {
                throw new IllegalArgumentException("La tolerancia va de 0 a " + TOLERANCIA_MAXIMA + ".");
            }
            if (maximoMs < 0) throw new IllegalArgumentException("El tiempo máximo no puede ser negativo.");
        }

        /** Si el color leído cuenta como "el color" (cada canal dentro de la tolerancia). */
        public boolean coincide(int leido) {
            if (leido < 0) return false;
            for (int desplazamiento = 0; desplazamiento <= 16; desplazamiento += 8) {
                int a = (rgb >> desplazamiento) & 0xFF;
                int b = (leido >> desplazamiento) & 0xFF;
                if (Math.abs(a - b) > tolerancia) return false;
            }
            return true;
        }

        /** Si ya se puede seguir con este color leído. */
        public boolean listo(int leido) {
            return cambie ? (leido >= 0 && !coincide(leido)) : coincide(leido);
        }

        public String colorHex() {
            return String.format(Locale.ROOT, "#%06X", rgb);
        }

        @Override public String descripcion() {
            String donde = " en X: " + x + ", Y: " + y;
            String hasta = (maximoMs > 0) ? " (máx. " + Rutina.tiempo(maximoMs) + ")" : "";
            return (cambie ? "Esperar a que cambie " + colorHex() : "Esperar color " + colorHex()) + donde + hasta;
        }
    }
}
