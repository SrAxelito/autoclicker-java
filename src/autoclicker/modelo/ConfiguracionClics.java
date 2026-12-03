package autoclicker.modelo;

import java.util.List;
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
 * @param puntos          puntos fijos donde hacer clic, en rotación (el clic 1 va al
 *                        primero, el 2 al segundo...); vacío = donde esté el cursor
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
        List<Posicion> puntos,
        boolean mantener,
        int limiteMinutos) {

    public static final long INTERVALO_MINIMO_MS = 10;
    public static final long INTERVALO_MINIMO_DOBLE_MS = 20;
    public static final int TODOS_LOS_MONITORES = -1;
    /** Mayor límite de tiempo: 24 horas. */
    public static final int LIMITE_MAXIMO_MINUTOS = 1_440;
    /** Cuántos puntos fijos se pueden encadenar como mucho. */
    public static final int MAXIMO_PUNTOS = 20;

    public ConfiguracionClics(long intervaloMs, int maxClics, int esperaSegundos, BotonMouse boton, boolean dobleClic) {
        this(intervaloMs, maxClics, esperaSegundos, boton, dobleClic, TODOS_LOS_MONITORES);
    }

    public ConfiguracionClics(long intervaloMs, int maxClics, int esperaSegundos, BotonMouse boton,
                              boolean dobleClic, int monitor) {
        this(intervaloMs, maxClics, esperaSegundos, boton, dobleClic, monitor, (Posicion) null);
    }

    /** Con un solo punto fijo (null = donde esté el cursor). */
    public ConfiguracionClics(long intervaloMs, int maxClics, int esperaSegundos, BotonMouse boton,
                              boolean dobleClic, int monitor, Posicion posicion) {
        this(intervaloMs, maxClics, esperaSegundos, boton, dobleClic, monitor, posicion, false);
    }

    /** Con un solo punto fijo (null = donde esté el cursor). */
    public ConfiguracionClics(long intervaloMs, int maxClics, int esperaSegundos, BotonMouse boton,
                              boolean dobleClic, int monitor, Posicion posicion, boolean mantener) {
        this(intervaloMs, maxClics, esperaSegundos, boton, dobleClic, monitor, unPunto(posicion), mantener, 0);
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
        puntos = (puntos == null) ? List.of() : List.copyOf(puntos);
        if (puntos.size() > MAXIMO_PUNTOS) {
            throw new IllegalArgumentException("Se pueden usar como mucho " + MAXIMO_PUNTOS + " puntos fijos.");
        }
    }

    private static List<Posicion> unPunto(Posicion posicion) {
        return (posicion == null) ? List.of() : List.of(posicion);
    }

    public boolean esInfinito() {
        return maxClics == 0;
    }

    /** true si los clics van a puntos fijos en vez de a la posición del cursor. */
    public boolean usaPosicionFija() {
        return !puntos.isEmpty();
    }

    /** El primer punto fijo (al mantener presionado, el único que se usa), o null si se usa el cursor. */
    public Posicion posicion() {
        return puntos.isEmpty() ? null : puntos.get(0);
    }

    /**
     * El punto del clic número {@code indice} (0, 1, 2...): los puntos se
     * recorren en orden y al terminar se vuelve al primero.
     *
     * @return null si se usa el cursor
     */
    public Posicion puntoDelClic(int indice) {
        return puntos.isEmpty() ? null : puntos.get(Math.floorMod(indice, puntos.size()));
    }

    /** La misma configuración, con un solo punto fijo (null = donde esté el cursor). */
    public ConfiguracionClics conPosicion(Posicion nueva) {
        return conPuntos(unPunto(nueva));
    }

    /** La misma configuración, con otros puntos fijos (vacío = donde esté el cursor). */
    public ConfiguracionClics conPuntos(List<Posicion> nuevos) {
        return new ConfiguracionClics(intervaloMs, maxClics, esperaSegundos, boton, dobleClic, monitor, nuevos,
                mantener, limiteMinutos);
    }

    /** La misma configuración, manteniendo presionado o no (si se mantiene, deja de ser doble clic). */
    public ConfiguracionClics conMantener(boolean nuevo) {
        return new ConfiguracionClics(intervaloMs, maxClics, esperaSegundos, boton, dobleClic && !nuevo,
                monitor, puntos, nuevo, limiteMinutos);
    }

    /** La misma configuración, para otro monitor (-1 = todos). */
    public ConfiguracionClics conMonitor(int nuevo) {
        return new ConfiguracionClics(intervaloMs, maxClics, esperaSegundos, boton, dobleClic, nuevo, puntos,
                mantener, limiteMinutos);
    }

    /** La misma configuración, con otro límite de tiempo (0 = sin límite). */
    public ConfiguracionClics conLimite(int minutos) {
        return new ConfiguracionClics(intervaloMs, maxClics, esperaSegundos, boton, dobleClic, monitor, puntos,
                mantener, minutos);
    }

    public boolean tieneLimite() {
        return limiteMinutos > 0;
    }
}
