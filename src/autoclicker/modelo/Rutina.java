package autoclicker.modelo;

import java.util.List;
import java.util.Locale;

/**
 * Una secuencia de pasos hecha a mano (sin grabar), que se repite las veces
 * indicadas: por ejemplo "pulsar E, esperar 2 s, mantener W 3 s".
 *
 * @param nombre       nombre con el que se guarda
 * @param pasos        los pasos, en orden
 * @param repeticiones cuántas veces se hace toda la lista; 0 = hasta detener
 */
public record Rutina(String nombre, List<Paso> pasos, int repeticiones) {

    public static final int MAXIMO_PASOS = 100;

    public Rutina {
        if (nombre == null || nombre.isBlank()) throw new IllegalArgumentException("La rutina necesita un nombre.");
        nombre = nombre.trim();
        pasos = (pasos == null) ? List.of() : List.copyOf(pasos);
        if (pasos.size() > MAXIMO_PASOS) {
            throw new IllegalArgumentException("Una rutina puede tener como mucho " + MAXIMO_PASOS + " pasos.");
        }
        if (repeticiones < 0) throw new IllegalArgumentException("Las repeticiones no pueden ser negativas.");
    }

    public boolean esInfinita() {
        return repeticiones == 0;
    }

    public Rutina conPasos(List<Paso> nuevos) {
        return new Rutina(nombre, nuevos, repeticiones);
    }

    public Rutina conRepeticiones(int nuevas) {
        return new Rutina(nombre, pasos, nuevas);
    }

    public Rutina conNombre(String nuevo) {
        return new Rutina(nuevo, pasos, repeticiones);
    }

    /** Lo que dura una vuelta contando solo las esperas y lo mantenido (los clics y teclas son casi instantáneos). */
    public long duracionAproximadaMs() {
        long total = 0;
        for (Paso p : pasos) {
            if (p instanceof Paso.Esperar e) total += e.ms();
            else if (p instanceof Paso.MantenerTecla m) total += m.ms();
            else if (p instanceof Paso.MantenerClic m) total += m.ms();
        }
        return total;
    }

    /** "500 ms", "2 s", "1,5 s", "3 min" o "1 min 30 s". */
    static String tiempo(long ms) {
        if (ms < 1000) return ms + " ms";
        if (ms < 60_000) {
            return (ms % 1000 == 0) ? (ms / 1000) + " s" : String.format(Locale.forLanguageTag("es"), "%.1f s", ms / 1000.0);
        }
        long s = ms / 1000;
        return (s % 60 == 0) ? (s / 60) + " min" : (s / 60) + " min " + (s % 60) + " s";
    }
}
