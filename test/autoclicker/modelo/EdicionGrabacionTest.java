package autoclicker.modelo;

import autoclicker.modelo.EventoMacro.MovimientoMouse;
import autoclicker.modelo.EventoMacro.PresionBoton;
import autoclicker.modelo.EventoMacro.PresionTecla;
import autoclicker.modelo.EventoMacro.SueltaBoton;
import autoclicker.modelo.EventoMacro.SueltaTecla;
import org.junit.jupiter.api.Test;

import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EdicionGrabacionTest {

    private static final int IZQ = InputEvent.BUTTON1_DOWN_MASK;

    /** Mover, mover, clic (presionar y soltar), pausa larga, tecla A. */
    private static Grabacion ejemplo() {
        return new Grabacion(List.of(
                new MovimientoMouse(0, 10, 10),
                new MovimientoMouse(20, 30, 30),
                new PresionBoton(100, IZQ, 30, 30),
                new SueltaBoton(150, IZQ, 30, 30),
                new PresionTecla(5_150, KeyEvent.VK_A),
                new SueltaTecla(5_200, KeyEvent.VK_A)), 5_300);
    }

    @Test
    void losMovimientosSeguidosSonUnaSolaFila() {
        List<EdicionGrabacion.Fila> filas = EdicionGrabacion.filas(ejemplo());
        assertEquals(5, filas.size());
        assertEquals(0, filas.get(0).desde());
        assertEquals(2, filas.get(0).hasta());
        assertTrue(filas.get(0).texto().contains("2 puntos"));
        assertEquals("Presionar clic izquierdo en X: 30, Y: 30", filas.get(1).texto());
    }

    @Test
    void quitarCierraElHuecoYNoDejaTeclasPegadas() {
        // Quitar solo "presionar A" dejaría la suelta sola: se descarta
        Grabacion g = EdicionGrabacion.quitar(ejemplo(), 4, 5);
        assertTrue(g.eventos().stream().noneMatch(e -> e instanceof SueltaTecla), "suelta huérfana quitada");
        assertEquals(5_250, g.duracionMs(), "se adelanta lo que había entre la presión y la suelta");
    }

    @Test
    void quitarElClicAdelantaLoQueSigue() {
        Grabacion g = EdicionGrabacion.quitar(ejemplo(), 2, 4);
        assertEquals(4, g.eventos().size());
        assertEquals(100, g.eventos().get(2).tiempoMs(), "la tecla A pasa a donde estaba el clic");
        assertEquals(5_300 - 5_050, g.duracionMs());
    }

    @Test
    void quedarseConUnTrozoEmpiezaEnCero() {
        Grabacion g = EdicionGrabacion.quedarse(ejemplo(), 2, 4);
        assertEquals(List.of(new PresionBoton(0, IZQ, 30, 30), new SueltaBoton(50, IZQ, 30, 30)), g.eventos());
        assertEquals(50, g.duracionMs());
    }

    @Test
    void quedarseConUnaPresionSinSueltaAgregaLaSuelta() {
        Grabacion g = EdicionGrabacion.quedarse(ejemplo(), 2, 3);
        assertEquals(2, g.eventos().size());
        assertTrue(g.eventos().get(1) instanceof SueltaBoton);
    }

    @Test
    void acortarPausasDejaCadaPausaEnElMaximo() {
        Grabacion g = EdicionGrabacion.acortarPausas(ejemplo(), 1_000);
        assertEquals(1_150, g.eventos().get(4).tiempoMs(), "la pausa de 5 s pasa a 1 s");
        assertEquals(1_200, g.eventos().get(5).tiempoMs());
        assertEquals(1_300, g.duracionMs());
        assertEquals(100, g.eventos().get(2).tiempoMs(), "las pausas cortas no cambian");
    }

    @Test
    void sinMovimientosConservaLosClics() {
        Grabacion g = EdicionGrabacion.sinMovimientos(ejemplo());
        assertEquals(4, g.eventos().size());
        assertTrue(g.eventos().stream().noneMatch(e -> e instanceof MovimientoMouse));
    }

    @Test
    void quitaLaTeclaDelAtajoAlFinal() {
        Grabacion conAtajo = new Grabacion(List.of(
                new PresionTecla(0, KeyEvent.VK_W),
                new SueltaTecla(1_000, KeyEvent.VK_W),
                new PresionTecla(2_000, KeyEvent.VK_F9)), 2_050);
        Grabacion g = EdicionGrabacion.sinTeclasAlFinal(conAtajo, Set.of(KeyEvent.VK_F9), 1_500);
        assertEquals(2, g.eventos().size());
        assertEquals(1_000, g.duracionMs(), "termina donde termina lo grabado de verdad");
        assertSame(conAtajo, EdicionGrabacion.sinTeclasAlFinal(conAtajo, Set.of(KeyEvent.VK_F10), 1_500));
    }

    @Test
    void rechazaSeleccionesFueraDeLaGrabacion() {
        assertThrows(IllegalArgumentException.class, () -> EdicionGrabacion.quitar(ejemplo(), 3, 3));
        assertThrows(IllegalArgumentException.class, () -> EdicionGrabacion.quedarse(ejemplo(), 0, 7));
    }
}
