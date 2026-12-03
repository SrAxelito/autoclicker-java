package autoclicker.modelo;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.LocalTime;

/**
 * Una hora del día a la que pasa algo (iniciar o detener). Se dispara una vez
 * por día: al llegar la hora, o durante los minutos siguientes si el equipo
 * estaba ocupado o suspendido justo en ese momento.
 *
 * @param activo si está programado
 */
public record Horario(boolean activo, int hora, int minuto) {

    /** Cuánto después de la hora todavía se dispara (si se pasó el momento justo). */
    public static final int MINUTOS_DE_GRACIA = 5;

    public static final Horario NINGUNO = new Horario(false, 0, 0);

    public Horario {
        if (hora < 0 || hora > 23) throw new IllegalArgumentException("La hora va de 0 a 23.");
        if (minuto < 0 || minuto > 59) throw new IllegalArgumentException("Los minutos van de 0 a 59.");
    }

    public LocalTime momento() {
        return LocalTime.of(hora, minuto);
    }

    /**
     * Si toca disparar ahora: dentro de los minutos de gracia desde la hora
     * (también pasando la medianoche) y sin haberse disparado ya en esa ventana.
     *
     * @param ahora          la fecha y hora actual
     * @param ultimoDisparo  cuándo se disparó por última vez (null si nunca)
     */
    public boolean toca(LocalDateTime ahora, LocalDateTime ultimoDisparo) {
        if (!activo) return false;
        long segundosDesdeLaHora = Math.floorMod(
                Duration.between(momento(), ahora.toLocalTime()).getSeconds(), 24 * 60 * 60);
        if (segundosDesdeLaHora >= MINUTOS_DE_GRACIA * 60L) return false;
        return ultimoDisparo == null || Duration.between(ultimoDisparo, ahora).toMinutes() > MINUTOS_DE_GRACIA;
    }

    public String texto() {
        return String.format("%02d:%02d", hora, minuto);
    }
}
