package autoclicker.servicio;

import autoclicker.modelo.BotonMouse;
import autoclicker.modelo.ConfiguracionClics;
import autoclicker.modelo.Posicion;
import org.junit.jupiter.api.Test;

import java.awt.event.InputEvent;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Ejecuta sesiones de verdad del autoclicker con controles falsos. */
class ClickerServiceEjecucionTest {

    private static final int IZQUIERDO = InputEvent.getMaskForButton(1);

    private final ControlesFalsos controles = new ControlesFalsos();
    private final Fin fin = new Fin();

    private ClickerService servicio(UbicacionCursor ubicacion) {
        ClickerService s = new ClickerService(controles, monitor -> ubicacion);
        s.setListener(fin);
        return s;
    }

    private static ConfiguracionClics config(int clics, boolean doble) {
        return new ConfiguracionClics(20, clics, 0, BotonMouse.IZQUIERDO, doble);
    }

    @Test
    void haceLosClicsPedidosYTerminaSinDejarElBotonPresionado() throws Exception {
        ClickerService s = servicio(() -> true);
        assertTrue(s.iniciar(config(5, false)));

        assertEquals("Terminado — 5 clics", fin.esperar());
        assertEquals(5, controles.contar("presionar " + IZQUIERDO));
        assertEquals(5, controles.contar("soltar " + IZQUIERDO));
        assertFalse(controles.hayAlgoPresionado());
        assertEquals(5, s.clicsHechos());
        assertFalse(s.estaCorriendo());
    }

    @Test
    void conDobleClicCadaClicSonDosPulsaciones() throws Exception {
        servicio(() -> true).iniciar(config(3, true));

        assertEquals("Terminado — 3 clics", fin.esperar());
        assertEquals(6, controles.contar("presionar"));
        assertFalse(controles.hayAlgoPresionado());
    }

    @Test
    void alDetenerAMitadNingunBotonQuedaPresionado() throws Exception {
        ClickerService s = servicio(() -> true);
        s.iniciar(config(0, false));   // hasta detener
        Thread.sleep(150);
        s.detener();

        assertTrue(fin.esperar().startsWith("Detenido — "));
        assertTrue(controles.contar("presionar") > 0);
        assertFalse(controles.hayAlgoPresionado());
    }

    @Test
    void conPuntoFijoLlevaElCursorAlPuntoAntesDeCadaClic() throws Exception {
        servicio(() -> true).iniciar(config(3, false).conPosicion(new Posicion(-1280, 300)));
        fin.esperar();

        List<String> acciones = controles.acciones();
        for (int i = 0; i < acciones.size(); i++) {
            if (acciones.get(i).startsWith("presionar")) {
                assertEquals("mover -1280,300", acciones.get(i - 1), "antes del clic " + i);
            }
        }
        assertEquals(3, controles.contar("mover -1280,300"));
    }

    @Test
    void mantenerDejaElBotonPresionadoHastaDetenerYLuegoLoSuelta() throws Exception {
        ClickerService s = servicio(() -> true);
        s.iniciar(config(0, false).conMantener(true));
        Thread.sleep(200);

        assertEquals(1, controles.contar("presionar"), "se presiona una sola vez");
        assertEquals(Set.of(IZQUIERDO), controles.botonesPresionados());

        s.detener();
        assertEquals("Detenido — botón soltado", fin.esperar());
        assertFalse(controles.hayAlgoPresionado());
    }

    @Test
    void fueraDelMonitorNoHaceClicsYAlVolverSigue() throws Exception {
        AtomicBoolean dentro = new AtomicBoolean(false);
        ClickerService s = servicio(dentro::get);
        s.iniciar(config(3, false).conMonitor(0));

        Thread.sleep(200);
        assertEquals(0, controles.contar("presionar"), "fuera del monitor no hace clic");
        assertTrue(s.estaPausado());

        dentro.set(true);   // vuelve: reanuda tras 500 ms
        assertEquals("Terminado — 3 clics", fin.esperar());
        assertTrue(fin.mensajes().stream().anyMatch(m -> m.contains("fuera del Monitor 1")));
    }

    @Test
    void mantenerFueraDelMonitorSueltaElBotonYAlVolverLoPresionaDeNuevo() throws Exception {
        AtomicBoolean dentro = new AtomicBoolean(true);
        ClickerService s = servicio(dentro::get);
        s.iniciar(config(0, false).conMantener(true).conMonitor(0));
        Thread.sleep(150);
        assertEquals(1, controles.contar("presionar"));

        dentro.set(false);
        Thread.sleep(200);
        assertFalse(controles.hayAlgoPresionado(), "fuera del monitor se suelta");

        dentro.set(true);
        // Reanuda tras 500 ms dentro; se espera con margen por si el equipo va lento
        for (int i = 0; i < 40 && controles.contar("presionar") < 2; i++) Thread.sleep(50);
        assertEquals(2, controles.contar("presionar"), "al volver se presiona otra vez");

        s.detener();
        fin.esperar();
        assertFalse(controles.hayAlgoPresionado());
    }

    @Test
    void conVariosPuntosLosClicsRotanEntreEllos() throws Exception {
        servicio(() -> true).iniciar(config(5, false).conPuntos(List.of(
                new Posicion(10, 10), new Posicion(20, 20), new Posicion(30, 30))));
        fin.esperar();

        List<String> movimientos = controles.acciones().stream().filter(a -> a.startsWith("mover")).toList();
        assertEquals(List.of("mover 10,10", "mover 20,20", "mover 30,30", "mover 10,10", "mover 20,20"), movimientos);
    }

    @Test
    void conDobleClicLosDosClicsVanAlMismoPunto() throws Exception {
        servicio(() -> true).iniciar(config(2, true).conPuntos(List.of(new Posicion(1, 1), new Posicion(2, 2))));
        fin.esperar();

        assertEquals(List.of(
                "mover 1,1", "presionar " + IZQUIERDO, "soltar " + IZQUIERDO, "presionar " + IZQUIERDO, "soltar " + IZQUIERDO,
                "mover 2,2", "presionar " + IZQUIERDO, "soltar " + IZQUIERDO, "presionar " + IZQUIERDO, "soltar " + IZQUIERDO),
                controles.acciones());
    }
}
