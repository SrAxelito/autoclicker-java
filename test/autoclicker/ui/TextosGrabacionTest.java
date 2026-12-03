package autoclicker.ui;

import autoclicker.modelo.EventoMacro.MovimientoMouse;
import autoclicker.modelo.EventoMacro.PresionBoton;
import autoclicker.modelo.EventoMacro.PresionTecla;
import autoclicker.modelo.EventoMacro.SueltaBoton;
import autoclicker.modelo.EventoMacro.SueltaTecla;
import autoclicker.modelo.Grabacion;
import autoclicker.modelo.TipoGrabacion;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TextosGrabacionTest {

    private static final ZoneId BOGOTA = ZoneId.of("America/Bogota");
    private static final ZonedDateTime AHORA = ZonedDateTime.of(2026, 12, 2, 21, 0, 0, 0, BOGOTA);

    private static final Grabacion G = new Grabacion(List.of(
            new MovimientoMouse(0, 1, 1),
            new PresionBoton(10, 1, 1, 1),
            new SueltaBoton(20, 1, 1, 1),
            new PresionTecla(30, 65),
            new SueltaTecla(40, 65)), 12_340);

    @Test
    void elResumenSoloMuestraLoQueGrabaLaPestana() {
        assertEquals("12,3 s  ·  1 clic", TextosGrabacion.resumen(G, TipoGrabacion.MOUSE));
        assertEquals("12,3 s  ·  1 tecla", TextosGrabacion.resumen(G, TipoGrabacion.TECLADO));
        assertEquals("12,3 s  ·  1 clic  ·  1 tecla", TextosGrabacion.resumen(G, TipoGrabacion.COMPLETA));
    }

    @Test
    void laDuracionLargaSeMuestraEnMinutosYHoras() {
        assertEquals("0,5 s", TextosGrabacion.duracion(500));
        assertEquals("1 min 05 s", TextosGrabacion.duracion(65_000));
        assertEquals("1 h 02 min", TextosGrabacion.duracion(3_725_000));
    }

    @Test
    void cuandoDiceHoyAyerOLaFecha() {
        Instant hoy = AHORA.withHour(20).withMinute(15).toInstant();
        Instant ayer = AHORA.minusDays(1).withHour(9).withMinute(2).toInstant();
        Instant antes = AHORA.minusDays(5).withHour(18).withMinute(40).toInstant();

        assertEquals("hoy a las 20:15", TextosGrabacion.cuando(hoy, AHORA));
        assertEquals("ayer a las 09:02", TextosGrabacion.cuando(ayer, AHORA));
        String otra = TextosGrabacion.cuando(antes, AHORA);
        assertTrue(otra.startsWith("el 27 nov") && otra.endsWith(" a las 18:40"), otra);
    }

    @Test
    void elDetalleDiceCuantasAccionesYDeDondeSalio() {
        Instant hoy = AHORA.withHour(20).withMinute(15).toInstant();
        assertEquals("5 acciones  ·  grabada hoy a las 20:15",
                TextosGrabacion.detalle(G, null, hoy, AHORA));
        assertEquals("5 acciones  ·  cargada de rutina.json hoy a las 20:15",
                TextosGrabacion.detalle(G, "rutina.json", hoy, AHORA));
    }
}
