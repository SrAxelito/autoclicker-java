package autoclicker.modelo;

import com.github.kwhat.jnativehook.keyboard.NativeKeyEvent;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RutinaTest {

    private static final Atajo W = new Atajo(Atajo.Tipo.TECLA, NativeKeyEvent.VC_W, 0, "W");

    @Test
    void cadaPasoSeDescribeEnPalabras() {
        assertEquals("Clic izquierdo donde esté el cursor", new Paso.Clic(BotonMouse.IZQUIERDO, null, false).descripcion());
        assertEquals("Doble clic derecho en X: 5, Y: 7",
                new Paso.Clic(BotonMouse.DERECHO, new Posicion(5, 7), true).descripcion());
        assertEquals("Pulsar W", new Paso.Tecla(W).descripcion());
        assertEquals("Mantener W 2 s", new Paso.MantenerTecla(W, 2_000).descripcion());
        assertEquals("Esperar 1,5 s", new Paso.Esperar(1_500).descripcion());
        assertEquals("Esperar 2 min 30 s", new Paso.Esperar(150_000).descripcion());
        assertEquals("Mover el mouse +40, -3", new Paso.MoverMouse(40, -3, true).descripcion());
        assertEquals("Mover el mouse a X: 10, Y: 20", new Paso.MoverMouse(10, 20, false).descripcion());
    }

    @Test
    void rechazaPasosSinSentido() {
        assertThrows(IllegalArgumentException.class, () -> new Paso.Esperar(-1));
        assertThrows(IllegalArgumentException.class, () -> new Paso.MantenerTecla(W, 0));
        assertThrows(IllegalArgumentException.class, () -> new Paso.Tecla(null));
        assertThrows(IllegalArgumentException.class,
                () -> new Paso.Tecla(new Atajo(Atajo.Tipo.MOUSE, 1, 0, "Clic")));
    }

    @Test
    void cerosRepeticionesEsInfinita() {
        assertTrue(new Rutina("a", List.of(), 0).esInfinita());
        assertFalse(new Rutina("a", List.of(), 3).esInfinita());
    }

    @Test
    void laDuracionSumaEsperasYPasosMantenidos() {
        Rutina r = new Rutina("a", List.of(new Paso.Esperar(1_000), new Paso.MantenerTecla(W, 500),
                new Paso.Tecla(W)), 1);
        assertTrue(r.duracionAproximadaMs() >= 1_500);
    }

    @Test
    void tieneUnLimiteDePasosYNecesitaNombre() {
        List<Paso> muchos = new ArrayList<>();
        for (int i = 0; i <= Rutina.MAXIMO_PASOS; i++) muchos.add(new Paso.Esperar(1));
        assertThrows(IllegalArgumentException.class, () -> new Rutina("a", muchos, 0));
        assertThrows(IllegalArgumentException.class, () -> new Rutina(" ", List.of(), 0));
        assertThrows(IllegalArgumentException.class, () -> new Rutina("a", List.of(), -1));
    }

    @Test
    void lasCopiasCambianSoloLoPedido() {
        Rutina r = new Rutina("a", List.of(new Paso.Tecla(W)), 2);
        assertEquals(5, r.conRepeticiones(5).repeticiones());
        assertEquals(r.pasos(), r.conNombre("b").pasos());
        assertEquals(List.of(), r.conPasos(List.of()).pasos());
    }
}
