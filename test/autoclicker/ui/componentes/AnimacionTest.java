package autoclicker.ui.componentes;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AnimacionTest {

    @Test
    void laCurvaVaDeCeroAUnoYFrenaAlFinal() {
        assertEquals(0, Animacion.suave(0), 1e-9);
        assertEquals(1, Animacion.suave(1), 1e-9);
        assertTrue(Animacion.suave(0.5) > 0.5, "más de la mitad del camino a mitad de tiempo");
        assertTrue(Animacion.suave(1) - Animacion.suave(0.9) < Animacion.suave(0.1) - Animacion.suave(0));
        assertEquals(1, Animacion.suave(3), 1e-9);
    }

    @Test
    void desactivadasSaltanDirectoAlFinal() {
        Animacion.setActivas(false);
        try {
            List<Double> pasos = new ArrayList<>();
            boolean[] termino = {false};
            Animacion.correr(Animacion.NORMAL, pasos::add, () -> termino[0] = true);
            assertEquals(List.of(1.0), pasos);
            assertTrue(termino[0]);
        } finally {
            Animacion.setActivas(true);
        }
    }

    @Test
    void laBarraPlegadaPideSoloElAnchoDelIcono() {
        Animacion.setActivas(false);
        try {
            BarraLateral b = new BarraLateral(List.of(new BarraLateral.Item("A", BarraLateral.Icono.CURSOR, null, false)));
            assertEquals(BarraLateral.ANCHO, b.getPreferredSize().width);
            b.setPlegada(true, true);
            assertTrue(b.estaPlegada());
            assertEquals(BarraLateral.ANCHO_PLEGADA, b.getPreferredSize().width);
            b.setPlegada(false, false);
            assertEquals(BarraLateral.ANCHO, b.getPreferredSize().width);
        } finally {
            Animacion.setActivas(true);
        }
    }
}
