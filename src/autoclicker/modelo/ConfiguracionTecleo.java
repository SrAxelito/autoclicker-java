package autoclicker.modelo;

import java.util.List;
import java.util.Objects;

/**
 * Parámetros de una sesión de pulsaciones repetidas de teclado. Es inmutable:
 * si algo cambia, se crea una configuración nueva.
 *
 * @param tecla           tecla o combinación a presionar
 * @param intervaloMs     milisegundos entre el inicio de una pulsación y el siguiente (mínimo 10)
 * @param repeticiones    cantidad de pulsaciones a realizar; 0 significa infinito
 * @param esperaSegundos  cuenta regresiva antes de empezar
 * @param monitor         monitor objetivo (-1 = todos, 0 = Monitor 1, etc.)
 * @param limiteMinutos   minutos tras los que la sesión se detiene sola; 0 = sin límite
 * @param modo            pulsar la tecla, mantenerla presionada o alternar varias
 * @param alternas        al alternar, las teclas que siguen a {@code tecla} (A → D → A…)
 */
public record ConfiguracionTecleo(
        Atajo tecla,
        long intervaloMs,
        int repeticiones,
        int esperaSegundos,
        int monitor,
        int limiteMinutos,
        Modo modo,
        List<Atajo> alternas) {

    /** Qué hace el autoteclado con la tecla. */
    public enum Modo {
        /** Pulsa y suelta cada intervalo. */
        PULSAR,
        /** La deja presionada hasta detener (por ejemplo, W para caminar). */
        MANTENER,
        /** Pulsa una tecla distinta cada vez, en orden (A, D, A, D...). */
        ALTERNAR
    }

    /** Cuántas teclas se pueden alternar como mucho (contando la primera). */
    public static final int MAXIMO_TECLAS = 10;

    public static final long INTERVALO_MINIMO_MS = 10;
    public static final int TODOS_LOS_MONITORES = ConfiguracionClics.TODOS_LOS_MONITORES;

    public ConfiguracionTecleo(Atajo tecla, long intervaloMs, int repeticiones, int esperaSegundos) {
        this(tecla, intervaloMs, repeticiones, esperaSegundos, TODOS_LOS_MONITORES);
    }

    public ConfiguracionTecleo(Atajo tecla, long intervaloMs, int repeticiones, int esperaSegundos, int monitor) {
        this(tecla, intervaloMs, repeticiones, esperaSegundos, monitor, 0);
    }

    public ConfiguracionTecleo(Atajo tecla, long intervaloMs, int repeticiones, int esperaSegundos, int monitor,
                               int limiteMinutos) {
        this(tecla, intervaloMs, repeticiones, esperaSegundos, monitor, limiteMinutos, Modo.PULSAR, List.of());
    }

    public ConfiguracionTecleo {
        Objects.requireNonNull(tecla, "Debes elegir una tecla.");
        if (tecla.tipo() != Atajo.Tipo.TECLA) {
            throw new IllegalArgumentException("La tecla debe ser de tipo TECLA.");
        }
        if (intervaloMs < INTERVALO_MINIMO_MS) {
            throw new IllegalArgumentException("El intervalo debe ser de al menos " + INTERVALO_MINIMO_MS + " ms.");
        }
        if (repeticiones < 0) {
            throw new IllegalArgumentException("Las repeticiones no pueden ser negativas.");
        }
        if (esperaSegundos < 0) {
            throw new IllegalArgumentException("La espera no puede ser negativa.");
        }
        if (monitor < TODOS_LOS_MONITORES) {
            throw new IllegalArgumentException("El monitor no puede ser menor que " + TODOS_LOS_MONITORES + ".");
        }
        if (modo == null) modo = Modo.PULSAR;
        alternas = (alternas == null) ? List.of() : List.copyOf(alternas);
        for (Atajo otra : alternas) {
            if (otra.tipo() != Atajo.Tipo.TECLA) throw new IllegalArgumentException("Solo se pueden alternar teclas.");
        }
        if (alternas.size() + 1 > MAXIMO_TECLAS) {
            throw new IllegalArgumentException("Se pueden alternar como mucho " + MAXIMO_TECLAS + " teclas.");
        }
        if (limiteMinutos < 0 || limiteMinutos > ConfiguracionClics.LIMITE_MAXIMO_MINUTOS) {
            throw new IllegalArgumentException("El límite de tiempo debe estar entre 0 y "
                    + ConfiguracionClics.LIMITE_MAXIMO_MINUTOS + " minutos.");
        }
    }

    /**
     * La tecla de la pulsación número {@code indice} (0, 1, 2...): al alternar,
     * van en orden y luego se vuelve a la primera; si no, siempre {@code tecla}.
     */
    public Atajo teclaDeLaPulsacion(int indice) {
        if (modo != Modo.ALTERNAR || alternas.isEmpty()) return tecla;
        int i = Math.floorMod(indice, alternas.size() + 1);
        return (i == 0) ? tecla : alternas.get(i - 1);
    }

    /** La misma configuración con otro modo y otras teclas alternas. */
    public ConfiguracionTecleo conModo(Modo nuevo, List<Atajo> nuevasAlternas) {
        return new ConfiguracionTecleo(tecla, intervaloMs, repeticiones, esperaSegundos, monitor, limiteMinutos,
                nuevo, nuevasAlternas);
    }

    public boolean tieneLimite() {
        return limiteMinutos > 0;
    }

    public boolean esInfinito() {
        return repeticiones == 0;
    }
}
