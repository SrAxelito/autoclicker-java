package autoclicker.servicio;

import java.util.concurrent.ThreadLocalRandom;
import java.util.function.DoubleSupplier;

/**
 * Variación aleatoria de los tiempos: cada intervalo o espera se alarga o
 * acorta hasta un porcentaje, para que el ritmo no sea perfectamente regular.
 * Desactivada (0 %) a menos que se elija en Opciones.
 */
public final class Variacion {

    /** Los porcentajes que se ofrecen en Opciones. */
    public static final int[] OPCIONES = {0, 10, 25};
    public static final int MAXIMO = 50;

    private Variacion() { }

    /** Igual que {@link #aplicar(long, int, long, DoubleSupplier)} con azar de verdad. */
    public static long aplicar(long valor, int porcentaje, long minimo) {
        return aplicar(valor, porcentaje, minimo, () -> ThreadLocalRandom.current().nextDouble());
    }

    /**
     * @param valor      el tiempo de siempre (en la unidad que sea)
     * @param porcentaje cuánto puede variar, de 0 a {@link #MAXIMO}
     * @param minimo     nunca devuelve menos que esto (el intervalo mínimo seguro)
     * @param azar       número en [0, 1)
     */
    static long aplicar(long valor, int porcentaje, long minimo, DoubleSupplier azar) {
        if (porcentaje <= 0 || valor <= 0) return valor;
        double fraccion = Math.min(porcentaje, MAXIMO) / 100.0;
        double factor = 1 + fraccion * (2 * azar.getAsDouble() - 1);
        return Math.max(minimo, Math.round(valor * factor));
    }
}
