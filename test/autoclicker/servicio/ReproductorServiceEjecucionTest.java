package autoclicker.servicio;

import autoclicker.modelo.EventoMacro.MovimientoMouse;
import autoclicker.modelo.EventoMacro.PresionBoton;
import autoclicker.modelo.EventoMacro.PresionTecla;
import autoclicker.modelo.EventoMacro.RuedaMouse;
import autoclicker.modelo.EventoMacro.SueltaBoton;
import autoclicker.modelo.EventoMacro.SueltaTecla;
import autoclicker.modelo.Grabacion;
import autoclicker.modelo.Velocidad;
import org.junit.jupiter.api.Test;

import java.awt.event.InputEvent;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Reproduce grabaciones de verdad con controles falsos. */
class ReproductorServiceEjecucionTest {

    private static final int IZQUIERDO = InputEvent.getMaskForButton(1);
    private static final int A = 65;

    private final ControlesFalsos controles = new ControlesFalsos();
    private final Fin fin = new Fin();

    private ReproductorService servicio() {
        ReproductorService s = new ReproductorService(controles);
        s.setListener(fin);
        return s;
    }

    private static final Grabacion COMPLETA = new Grabacion(List.of(
            new MovimientoMouse(0, 10, 20),
            new PresionBoton(20, 1, 10, 20),
            new SueltaBoton(40, 1, 10, 20),
            new RuedaMouse(50, -3),
            new PresionTecla(60, A),
            new SueltaTecla(80, A)), 100);

    @Test
    void reproduceLasAccionesEnOrdenLasVecesPedidas() throws Exception {
        servicio().iniciar(COMPLETA, 2);

        assertEquals("Terminado — 2 repeticiones", fin.esperar());
        List<String> una = List.of("mover 10,20", "mover 10,20", "presionar " + IZQUIERDO, "mover 10,20",
                "soltar " + IZQUIERDO, "rueda -3", "tecla+ " + A, "tecla- " + A);
        assertEquals(una, controles.acciones().subList(0, una.size()));
        assertEquals(una, controles.acciones().subList(una.size(), 2 * una.size()));
        assertFalse(controles.hayAlgoPresionado());
    }

    @Test
    void aVelocidadX4TardaUnaCuartaParte() throws Exception {
        Grabacion larga = new Grabacion(List.of(new MovimientoMouse(0, 1, 1), new MovimientoMouse(400, 2, 2)), 400);

        long inicio = System.nanoTime();
        servicio().iniciar(larga, 1, Velocidad.MUY_RAPIDA);
        fin.esperar();
        long ms = (System.nanoTime() - inicio) / 1_000_000;

        assertTrue(ms >= 100, "no puede ir más rápido de lo pedido: " + ms + " ms");
        assertTrue(ms < 350, "a ×4 debería tardar ~100 ms, tardó " + ms + " ms");
    }

    @Test
    void siSeDetieneConUnaTeclaYUnBotonPresionadosLosSuelta() throws Exception {
        Grabacion sostenida = new Grabacion(List.of(
                new PresionTecla(0, A),
                new PresionBoton(10, 1, 5, 5),
                new SueltaBoton(5_000, 1, 5, 5),
                new SueltaTecla(5_000, A)), 5_000);
        ReproductorService s = servicio();
        s.iniciar(sostenida, 1);
        Thread.sleep(150);
        assertTrue(controles.hayAlgoPresionado());

        s.detener();
        assertTrue(fin.esperar().startsWith("Detenido"));
        assertFalse(controles.hayAlgoPresionado());
    }

    @Test
    void elProgresoAvanzaConLasRepeticiones() throws Exception {
        Grabacion g = new Grabacion(List.of(new MovimientoMouse(0, 1, 1)), 300);
        ReproductorService s = servicio();
        s.iniciar(g, 2);
        Thread.sleep(100);
        double alPrincipio = s.progreso();
        long restante = s.milisegundosRestantes();
        Thread.sleep(300);
        double despues = s.progreso();

        assertTrue(alPrincipio > 0 && alPrincipio < 0.5, "progreso " + alPrincipio);
        assertTrue(restante > 300 && restante <= 600, "restante " + restante);
        assertTrue(despues > alPrincipio, alPrincipio + " → " + despues);
        assertEquals(2, s.repeticionActual());
        fin.esperar();
        assertEquals(-1, s.progreso());
    }
}
