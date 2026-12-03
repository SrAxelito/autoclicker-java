package autoclicker.servicio;

import autoclicker.modelo.Atajo;
import autoclicker.modelo.BotonMouse;
import autoclicker.modelo.Paso;
import autoclicker.modelo.Posicion;
import autoclicker.modelo.Rutina;
import com.github.kwhat.jnativehook.keyboard.NativeKeyEvent;
import org.junit.jupiter.api.Test;

import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Ejecuta rutinas de verdad con controles falsos. */
class RutinaServiceTest {

    private static final Atajo E = new Atajo(Atajo.Tipo.TECLA, NativeKeyEvent.VC_E, 0, "E");
    private static final Atajo W = new Atajo(Atajo.Tipo.TECLA, NativeKeyEvent.VC_W, 0, "W");
    private static final int IZQ = InputEvent.BUTTON1_DOWN_MASK;

    private final ControlesFalsos controles = new ControlesFalsos();
    private final Fin fin = new Fin();

    private RutinaService servicio() {
        RutinaService s = new RutinaService(controles);
        s.setListener(fin);
        return s;
    }

    @Test
    void haceLosPasosEnOrdenLasVecesPedidas() throws Exception {
        Rutina r = new Rutina("r", List.of(
                new Paso.Clic(BotonMouse.IZQUIERDO, new Posicion(10, 20), false),
                new Paso.Tecla(E),
                new Paso.Esperar(10)), 2);
        assertTrue(servicio().iniciar(r, 0));

        assertEquals("Terminado — 2 vueltas", fin.esperar());
        List<String> una = List.of("mover 10,20", "presionar " + IZQ, "soltar " + IZQ,
                "tecla+ " + KeyEvent.VK_E, "tecla- " + KeyEvent.VK_E);
        assertEquals(java.util.stream.Stream.concat(una.stream(), una.stream()).toList(), controles.acciones());
        assertFalse(controles.hayAlgoPresionado());
    }

    @Test
    void elDobleClicHaceDosClics() throws Exception {
        servicio().iniciar(new Rutina("r", List.of(new Paso.Clic(BotonMouse.IZQUIERDO, null, true)), 1), 0);
        fin.esperar();
        assertEquals(2, controles.contar("presionar"));
        assertEquals(0, controles.contar("mover"));
    }

    @Test
    void moverRelativoParteDeDondeEstaElMouse() throws Exception {
        servicio().iniciar(new Rutina("r", List.of(
                new Paso.MoverMouse(500, 400, false),
                new Paso.MoverMouse(40, -10, true),
                new Paso.MoverMouse(-40, 10, true)), 1), 0);
        fin.esperar();
        assertEquals(List.of("mover 500,400", "mover 540,390", "mover 500,400"), controles.acciones());
    }

    @Test
    void mantenerTeclaLaSueltaAlFinal() throws Exception {
        long antes = System.nanoTime();
        servicio().iniciar(new Rutina("r", List.of(new Paso.MantenerTecla(W, 150)), 1), 0);
        fin.esperar();
        assertTrue(System.nanoTime() - antes >= 140_000_000L);
        assertEquals(List.of("tecla+ " + KeyEvent.VK_W, "tecla- " + KeyEvent.VK_W), controles.acciones());
    }

    @Test
    void alDetenerMientrasMantieneNoQuedaNadaPresionado() throws Exception {
        RutinaService s = servicio();
        s.iniciar(new Rutina("r", List.of(new Paso.MantenerTecla(W, 10_000),
                new Paso.MantenerClic(BotonMouse.IZQUIERDO, 10_000)), 0), 0);
        Thread.sleep(150);
        assertTrue(s.estaCorriendo());
        assertEquals(0, s.pasoActual());
        s.detener();

        assertEquals("Detenido — 0 vueltas", fin.esperar());
        assertFalse(controles.hayAlgoPresionado());
        assertFalse(s.estaCorriendo());
    }

    @Test
    void laEsperaRestanteBajaConElTiempo() throws Exception {
        RutinaService s = servicio();
        s.iniciar(new Rutina("r", List.of(new Paso.Esperar(5_000)), 0), 0);
        Thread.sleep(200);
        long restante = s.milisegundosDeEsperaRestantes();
        assertTrue(restante > 3_000 && restante <= 5_000, "restante: " + restante);
        s.detener();
        fin.esperar();
        assertEquals(-1, s.milisegundosDeEsperaRestantes());
    }

    @Test
    void enPausaSueltaLoMantenidoYNoAvanza() throws Exception {
        AtomicBoolean bloquea = new AtomicBoolean(false);
        RutinaService s = servicio();
        s.setCondiciones(List.of(new CondicionPausa() {
            @Override public boolean bloquea(long ahoraNs) { return bloquea.get(); }
            @Override public String motivo() { return "En pausa: prueba"; }
        }));
        s.iniciar(new Rutina("r", List.of(new Paso.MantenerTecla(W, 10_000), new Paso.Tecla(E)), 1), 0);
        Thread.sleep(150);
        assertEquals(1, controles.contar("tecla+ " + KeyEvent.VK_W));

        bloquea.set(true);
        Thread.sleep(300);
        assertTrue(s.estaPausado());
        assertFalse(controles.hayAlgoPresionado(), "suelta W mientras está en pausa");
        assertEquals(0, controles.contar("tecla+ " + KeyEvent.VK_E));
        assertTrue(fin.mensajes().contains("En pausa: prueba"));

        bloquea.set(false);
        Thread.sleep(800);
        assertEquals(2, controles.contar("tecla+ " + KeyEvent.VK_W), "la vuelve a presionar al seguir");
        s.detener();
        fin.esperar();
        assertFalse(controles.hayAlgoPresionado());
    }

    @Test
    void noArrancaDosVeces() throws Exception {
        RutinaService s = servicio();
        assertTrue(s.iniciar(new Rutina("r", List.of(new Paso.Esperar(5_000)), 0), 0));
        assertFalse(s.iniciar(new Rutina("r", List.of(new Paso.Esperar(5_000)), 0), 0));
        s.detener();
        fin.esperar();
    }

    @Test
    void esperarColorSigueCuandoApareceElColor() throws Exception {
        java.util.concurrent.atomic.AtomicInteger lecturas = new java.util.concurrent.atomic.AtomicInteger();
        controles.color = () -> lecturas.incrementAndGet() < 4 ? 0x000000 : 0xFF0000;
        servicio().iniciar(new Rutina("r", List.of(
                new Paso.EsperarColor(5, 5, 0xFF0000, 0, false, 0),
                new Paso.Tecla(E)), 1), 0);
        assertEquals("Terminado — 1 vuelta", fin.esperar());
        assertTrue(lecturas.get() >= 4);
        assertEquals(1, controles.contar("tecla+ " + KeyEvent.VK_E));
    }

    @Test
    void esperarColorSigueIgualAlPasarElMaximo() throws Exception {
        controles.color = () -> 0x000000;
        long antes = System.nanoTime();
        servicio().iniciar(new Rutina("r", List.of(
                new Paso.EsperarColor(5, 5, 0xFF0000, 0, false, 200),
                new Paso.Tecla(E)), 1), 0);
        fin.esperar();
        assertTrue(System.nanoTime() - antes >= 180_000_000L);
        assertEquals(1, controles.contar("tecla+ " + KeyEvent.VK_E));
    }

    @Test
    void conVariacionLasEsperasCambianPeroQuedanEnElRango() throws Exception {
        RutinaService s = servicio();
        s.setVariacion(25);
        long antes = System.nanoTime();
        s.iniciar(new Rutina("r", List.of(new Paso.Esperar(200)), 1), 0);
        fin.esperar();
        long ms = (System.nanoTime() - antes) / 1_000_000;
        assertTrue(ms >= 145 && ms < 600, "duró " + ms + " ms");
    }
}
