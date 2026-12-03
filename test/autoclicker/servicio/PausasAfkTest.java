package autoclicker.servicio;

import autoclicker.modelo.BotonMouse;
import autoclicker.modelo.ConfiguracionClics;
import com.github.kwhat.jnativehook.keyboard.NativeKeyEvent;
import com.github.kwhat.jnativehook.mouse.NativeMouseEvent;
import org.junit.jupiter.api.Test;

import java.awt.event.KeyEvent;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Pausas del modo AFK: al volver el usuario y solo con el juego al frente. */
class PausasAfkTest {

    private static final long S = 1_000_000_000L;
    private static final long MS = 1_000_000L;

    private static CondicionPausa condicion(AtomicBoolean bloquea, String motivo) {
        return new CondicionPausa() {
            @Override public boolean bloquea(long ahoraNs) { return bloquea.get(); }
            @Override public String motivo() { return motivo; }
        };
    }

    // ---- FiltroMonitor con condiciones ----

    @Test
    void unaCondicionPausaAunqueSeUsenTodosLosMonitores() {
        AtomicBoolean bloquea = new AtomicBoolean(true);
        FiltroMonitor filtro = new FiltroMonitor(-1, () -> true, 500 * MS,
                List.of(condicion(bloquea, "En pausa: prueba")));
        long t = 10 * S;

        FiltroMonitor.Decision d = filtro.evaluar(t);
        assertFalse(d.puedeActuar());
        assertEquals(FiltroMonitor.CambioEstado.PAUSADO, d.cambio());
        assertEquals("En pausa: prueba", filtro.mensajePausa());

        bloquea.set(false);
        assertFalse(filtro.evaluar(t + 100 * MS).puedeActuar(), "espera 500 ms antes de seguir");
        assertEquals(FiltroMonitor.CambioEstado.REANUDADO, filtro.evaluar(t + 600 * MS).cambio());
    }

    @Test
    void siCambiaElMotivoDuranteLaPausaVuelveAAvisar() {
        AtomicBoolean primera = new AtomicBoolean(true);
        AtomicBoolean segunda = new AtomicBoolean(true);
        FiltroMonitor filtro = new FiltroMonitor(-1, () -> true, 500 * MS,
                List.of(condicion(primera, "A"), condicion(segunda, "B")));

        assertEquals(FiltroMonitor.CambioEstado.PAUSADO, filtro.evaluar(S).cambio());
        assertEquals("A", filtro.mensajePausa());
        primera.set(false);
        assertEquals(FiltroMonitor.CambioEstado.PAUSADO, filtro.evaluar(2 * S).cambio());
        assertEquals("B", filtro.mensajePausa());
    }

    // ---- Pausa al volver ----

    private static NativeKeyEvent tecla(int codigoNativo) {
        return new NativeKeyEvent(NativeKeyEvent.NATIVE_KEY_PRESSED, 0, 0, codigoNativo, NativeKeyEvent.CHAR_UNDEFINED);
    }

    private static NativeMouseEvent boton() {
        return new NativeMouseEvent(NativeMouseEvent.NATIVE_MOUSE_PRESSED, 0, 1, 1, 1, 1);
    }

    @Test
    void desactivadoNuncaPausa() {
        VigilanteUsuario v = new VigilanteUsuario(new ActividadPropia());
        v.teclaPresionada(tecla(NativeKeyEvent.VC_W), 10 * S);
        assertFalse(v.bloquea(10 * S));
    }

    @Test
    void alUsarElTecladoPausaHastaNSegundosDespues() {
        VigilanteUsuario v = new VigilanteUsuario(new ActividadPropia());
        v.configurar(true, 5);

        assertFalse(v.bloquea(10 * S));
        v.teclaPresionada(tecla(NativeKeyEvent.VC_W), 10 * S);
        assertTrue(v.bloquea(10 * S));
        assertTrue(v.bloquea(14 * S));
        assertFalse(v.bloquea(15 * S));
        assertTrue(v.motivo().contains("5 s"));
    }

    @Test
    void loQueHaceElPropioProgramaNoCuentaComoUsuario() {
        ActividadPropia propia = new ActividadPropia();
        VigilanteUsuario v = new VigilanteUsuario(propia);
        v.configurar(true, 5);

        propia.tecla(KeyEvent.VK_W, 10 * S);
        v.teclaPresionada(tecla(NativeKeyEvent.VC_W), 10 * S + 20 * MS);
        propia.boton(20 * S);
        v.botonPresionado(boton(), 20 * S + 5 * MS);
        propia.movimiento(30 * S);
        v.mouseMovido(100, 100, 30 * S + 5 * MS);
        assertFalse(v.bloquea(31 * S), "todo fue del programa");

        // Otra tecla en ese mismo momento sí es del usuario
        propia.tecla(KeyEvent.VK_W, 40 * S);
        v.teclaPresionada(tecla(NativeKeyEvent.VC_A), 40 * S + 10 * MS);
        assertTrue(v.bloquea(41 * S));
    }

    @Test
    void unMovimientoDelMouseLejosDeLasAccionesPropiasEsDelUsuario() {
        VigilanteUsuario v = new VigilanteUsuario(new ActividadPropia());
        v.configurar(true, 3);
        v.mouseMovido(5, 5, 50 * S);
        assertTrue(v.bloquea(52 * S));
        assertFalse(v.bloquea(53 * S));
    }

    // ---- Solo con el juego al frente ----

    @Test
    void pausaSiLaVentanaDelJuegoNoEstaAlFrente() {
        AtomicReference<String> alFrente = new AtomicReference<>("Minecraft 1.21 - Un jugador");
        VentanaJuego juego = new VentanaJuego(alFrente::get);

        assertFalse(juego.bloquea(0), "sin juego elegido no pausa");
        juego.setBuscado("minecraft");
        assertFalse(juego.bloquea(0), "sin distinguir mayúsculas");
        alFrente.set("Discord");
        assertTrue(juego.bloquea(0));
        assertEquals("En pausa: \"minecraft\" no está al frente", juego.motivo());
        alFrente.set(null);
        assertFalse(juego.bloquea(0), "si no se puede saber, no pausa");
        juego.setBuscado("  ");
        assertEquals(null, juego.buscado());
    }

    // ---- Con una sesión de verdad ----

    @Test
    void elAutoclickerNoHaceClicsMientrasHayUnaPausa() throws Exception {
        ControlesFalsos controles = new ControlesFalsos();
        Fin fin = new Fin();
        AtomicBoolean usando = new AtomicBoolean(true);
        ClickerService s = new ClickerService(controles, m -> () -> true);
        s.setListener(fin);
        s.setCondiciones(List.of(condicion(usando, "En pausa: estás usando el mouse o el teclado")));
        s.iniciar(new ConfiguracionClics(20, 3, 0, BotonMouse.IZQUIERDO, false));

        Thread.sleep(200);
        assertEquals(0, controles.contar("presionar"));
        assertTrue(s.estaPausado());

        usando.set(false);
        assertEquals("Terminado — 3 clics", fin.esperar());
        assertTrue(fin.mensajes().contains("En pausa: estás usando el mouse o el teclado"));
    }
}
