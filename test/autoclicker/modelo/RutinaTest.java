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
    void esperarColorComparaCadaCanalConTolerancia() {
        Paso.EsperarColor c = new Paso.EsperarColor(1, 2, 0x804020, 10, false, 0);
        assertTrue(c.coincide(0x804020));
        assertTrue(c.coincide(0x8A4A16), "cada canal a 10 o menos");
        assertFalse(c.coincide(0x8B4020), "rojo a 11");
        assertFalse(c.coincide(-1), "sin poder leer no coincide");
        assertTrue(c.listo(0x804020));
        Paso.EsperarColor cambio = new Paso.EsperarColor(1, 2, 0x804020, 10, true, 5_000);
        assertFalse(cambio.listo(0x804020));
        assertTrue(cambio.listo(0xFFFFFF));
        assertFalse(cambio.listo(-1), "sin poder leer no cuenta como cambio");
        assertEquals("Esperar color #804020 en X: 1, Y: 2", c.descripcion());
        assertEquals("Esperar a que cambie #804020 en X: 1, Y: 2 (máx. 5 s)", cambio.descripcion());
        assertThrows(IllegalArgumentException.class, () -> new Paso.EsperarColor(0, 0, 0x1000000, 0, false, 0));
        assertThrows(IllegalArgumentException.class, () -> new Paso.EsperarColor(0, 0, 0, 256, false, 0));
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
