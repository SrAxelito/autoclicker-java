package autoclicker.modelo;

import java.util.Objects;

/**
 * Parámetros de una sesión de clics. Es inmutable: si algo cambia,
 * se crea una configuración nueva.
 *
 * @param intervaloMs     milisegundos entre cada clic (mínimo 10, o 20 con doble clic)
 * @param maxClics        cantidad de clics a realizar; 0 significa infinito
 * @param esperaSegundos  cuenta regresiva antes de empezar
 * @param boton           botón del mouse a presionar
 * @param dobleClic       si cada clic debe ser doble
 * @param monitor         monitor objetivo (-1 = todos, 0 = Monitor 1, etc.)
 * @param posicion        punto fijo donde hacer clic; null = donde esté el cursor
 * @param mantener        si en vez de clics repetidos se deja el botón presionado hasta
 *                        detener (no se usan el intervalo ni las repeticiones)
 * @param limiteMinutos   minutos tras los que la sesión se detiene sola; 0 = sin límite
 */
public record ConfiguracionClics(
        long intervaloMs,
        int maxClics,
        int esperaSegundos,
        BotonMouse boton,
        boolean dobleClic,
        int monitor,
        Posicion posicion,
        boolean mantener,
        int limiteMinutos) {

    public static final long INTERVALO_MINIMO_MS = 10;
    public static final long INTERVALO_MINIMO_DOBLE_MS = 20;
    public static final int TODOS_LOS_MONITORES = -1;
    /** Mayor límite de tiempo: 24 horas. */
    public static final int LIMITE_MAXIMO_MINUTOS = 1_440;

    public ConfiguracionClics(long intervaloMs, int maxClics, int esperaSegundos, BotonMouse boton, boolean dobleClic) {
        this(intervaloMs, maxClics, esperaSegundos, boton, dobleClic, TODOS_LOS_MONITORES);
    }

    public ConfiguracionClics(long intervaloMs, int maxClics, int esperaSegundos, BotonMouse boton,
                              boolean dobleClic, int monitor) {
        this(intervaloMs, maxClics, esperaSegundos, boton, dobleClic, monitor, null);
    }

    public ConfiguracionClics(long intervaloMs, int maxClics, int esperaSegundos, BotonMouse boton,
                              boolean dobleClic, int monitor, Posicion posicion) {
        this(intervaloMs, maxClics, esperaSegundos, boton, dobleClic, monitor, posicion, false);
    }

    public ConfiguracionClics(long intervaloMs, int maxClics, int esperaSegundos, BotonMouse boton,
                              boolean dobleClic, int monitor, Posicion posicion, boolean mantener) {
        this(intervaloMs, maxClics, esperaSegundos, boton, dobleClic, monitor, posicion, mantener, 0);
    }

    public ConfiguracionClics {
        if (intervaloMs < INTERVALO_MINIMO_MS) {
            throw new IllegalArgumentException("El intervalo debe ser de al menos " + INTERVALO_MINIMO_MS + " ms.");
        }
        if (dobleClic && intervaloMs < INTERVALO_MINIMO_DOBLE_MS) {
            throw new IllegalArgumentException("Con doble clic el intervalo debe ser de al menos " + INTERVALO_MINIMO_DOBLE_MS + " ms.");
        }
        if (maxClics < 0) {
            throw new IllegalArgumentException("El número de clics no puede ser negativo.");
        }
        if (esperaSegundos < 0) {
            throw new IllegalArgumentException("La espera no puede ser negativa.");
        }
        Objects.requireNonNull(boton, "Debes elegir un botón del mouse.");
        if (monitor < TODOS_LOS_MONITORES) {
            throw new IllegalArgumentException("El monitor no puede ser menor que " + TODOS_LOS_MONITORES + ".");
        }
        if (limiteMinutos < 0 || limiteMinutos > LIMITE_MAXIMO_MINUTOS) {
            throw new IllegalArgumentException("El límite de tiempo debe estar entre 0 y " + LIMITE_MAXIMO_MINUTOS + " minutos.");
        }
        if (mantener && dobleClic) {
            throw new IllegalArgumentException("No se puede mantener presionado y hacer doble clic a la vez.");
        }
    }

    public boolean esInfinito() {
        return maxClics == 0;
    }

    /** true si los clics van a un punto fijo en vez de a la posición del cursor. */
    public boolean usaPosicionFija() {
        return posicion != null;
    }

    /** La misma configuración, con otro punto fijo (null = donde esté el cursor). */
    public ConfiguracionClics conPosicion(Posicion nueva) {
        return new ConfiguracionClics(intervaloMs, maxClics, esperaSegundos, boton, dobleClic, monitor, nueva,
                mantener, limiteMinutos);
    }

    /** La misma configuración, manteniendo presionado o no (si se mantiene, deja de ser doble clic). */
    public ConfiguracionClics conMantener(boolean nuevo) {
        return new ConfiguracionClics(intervaloMs, maxClics, esperaSegundos, boton, dobleClic && !nuevo,
                monitor, posicion, nuevo, limiteMinutos);
    }

    /** La misma configuración, para otro monitor (-1 = todos). */
    public ConfiguracionClics conMonitor(int nuevo) {
        return new ConfiguracionClics(intervaloMs, maxClics, esperaSegundos, boton, dobleClic, nuevo, posicion,
                mantener, limiteMinutos);
    }

    /** La misma configuración, con otro límite de tiempo (0 = sin límite). */
    public ConfiguracionClics conLimite(int minutos) {
        return new ConfiguracionClics(intervaloMs, maxClics, esperaSegundos, boton, dobleClic, monitor, posicion,
                mantener, minutos);
    }

    public boolean tieneLimite() {
        return limiteMinutos > 0;
    }
}
