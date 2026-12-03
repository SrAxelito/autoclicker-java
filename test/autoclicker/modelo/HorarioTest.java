package autoclicker.modelo;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HorarioTest {

    private static LocalDateTime a(int hora, int minuto, int segundo) {
        return LocalDateTime.of(2026, 12, 3, hora, minuto, segundo);
    }

    @Test
    void tocaDesdeLaHoraYDuranteLosMinutosDeGracia() {
        Horario h = new Horario(true, 22, 30);
        assertFalse(h.toca(a(22, 29, 30), null), "medio minuto antes no");
        assertTrue(h.toca(a(22, 30, 0), null));
        assertTrue(h.toca(a(22, 34, 59), null));
        assertFalse(h.toca(a(22, 35, 0), null));
        assertFalse(new Horario(false, 22, 30).toca(a(22, 30, 0), null), "desactivado");
    }

    @Test
    void noSeDisparaDosVecesEnLaMismaVentana() {
        Horario h = new Horario(true, 8, 0);
        assertFalse(h.toca(a(8, 1, 0), a(8, 0, 10)));
        assertTrue(h.toca(a(8, 0, 30), LocalDateTime.of(2026, 12, 2, 8, 0, 10)), "ayer no cuenta");
    }

    @Test
    void funcionaPasandoLaMedianoche() {
        Horario h = new Horario(true, 23, 58);
        assertTrue(h.toca(LocalDateTime.of(2026, 12, 4, 0, 1, 0), null));
        assertFalse(h.toca(LocalDateTime.of(2026, 12, 4, 0, 1, 0), a(23, 58, 5)), "ya se disparó antes de medianoche");
    }

    @Test
    void validaYSeEscribeConDosCifras() {
        assertEquals("07:05", new Horario(true, 7, 5).texto());
        assertThrows(IllegalArgumentException.class, () -> new Horario(true, 24, 0));
        assertThrows(IllegalArgumentException.class, () -> new Horario(true, 0, 60));
    }
}
