package autoclicker.ui;

import java.util.Locale;

/**
 * Cuánto lleva y cuánto falta en una sesión del autoclicker o del autoteclado,
 * para la barra de progreso y el texto del estado. Funciones puras, para
 * poder probarlas sin interfaz.
 *
 * @param fraccion  parte hecha, de 0 a 1; -1 si no se sabe (sin repeticiones ni límite)
 * @param restanteMs milisegundos que faltan; -1 si no se sabe
 */
record ProgresoSesion(double fraccion, long restanteMs) {

    static final ProgresoSesion DESCONOCIDO = new ProgresoSesion(-1, -1);

    /**
     * @param hechos        clics o pulsaciones hechas
     * @param total         cuántas hay que hacer; 0 = hasta detener
     * @param intervaloMs   tiempo entre una y otra
     * @param transcurridoMs tiempo desde que empezó (después de la cuenta regresiva)
     * @param limiteMinutos límite de tiempo; 0 = sin límite
     */
    static ProgresoSesion calcular(int hechos, int total, long intervaloMs, long transcurridoMs, int limiteMinutos) {
        double fraccion = -1;
        long restante = -1;
        if (total > 0) {
            fraccion = Math.min(1.0, (double) hechos / total);
            restante = Math.max(0, (long) (total - hechos) * intervaloMs);
        }
        if (limiteMinutos > 0) {
            long limiteMs = limiteMinutos * 60_000L;
            double porTiempo = Math.min(1.0, (double) Math.max(0, transcurridoMs) / limiteMs);
            long faltaPorTiempo = Math.max(0, limiteMs - transcurridoMs);
            // Termina lo que llegue antes: las repeticiones o el límite
            if (restante < 0 || faltaPorTiempo < restante) restante = faltaPorTiempo;
            fraccion = Math.max(fraccion, porTiempo);
        }
        return new ProgresoSesion(fraccion, restante);
    }

    /**
     * El texto del estado: "Clicando... 23 / 100 clics  ·  faltan 8 s", o
     * "Clicando... 23 clics  ·  42 s" si no tiene final.
     *
     * @param accion   por ejemplo "Clicando..."
     * @param hechos   cuántas lleva
     * @param total    cuántas hay que hacer (0 = hasta detener)
     * @param unidad   por ejemplo "clics" o "pulsaciones"
     */
    String texto(String accion, int hechos, int total, String unidad, long transcurridoMs) {
        String cuenta = (total > 0) ? hechos + " / " + total + " " + unidad : hechos + " " + unidad;
        return accion + " " + cuenta + "  ·  " + cola(transcurridoMs);
    }

    /** "faltan 8 s" si se sabe cuánto falta; si no, cuánto lleva. */
    String cola(long transcurridoMs) {
        return (restanteMs >= 0) ? "faltan " + tiempo(restanteMs) : tiempo(Math.max(0, transcurridoMs));
    }

    /** "8 s", "1 min 05 s" o "1 h 02 min" (redondeando hacia arriba los segundos que faltan). */
    static String tiempo(long ms) {
        long segundos = (ms + 999) / 1000;
        if (segundos < 60) return segundos + " s";
        long horas = segundos / 3600;
        long minutos = (segundos % 3600) / 60;
        if (horas > 0) return String.format(Locale.ROOT, "%d h %02d min", horas, minutos);
        return String.format(Locale.ROOT, "%d min %02d s", minutos, segundos % 60);
    }
}
