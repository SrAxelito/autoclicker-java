package autoclicker.ui;

import autoclicker.modelo.Posicion;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SelectorPosicionTest {

    private static final List<Posicion> TRES = List.of(new Posicion(150, 300), new Posicion(400, 220), new Posicion(-5, 8));

    @Test
    void describeLosPuntosEnUso() {
        assertEquals("Clic donde esté el cursor", SelectorPosicion.describir(List.of(), true));
        assertEquals("Clic en X: 150, Y: 300", SelectorPosicion.describir(TRES.subList(0, 1), true));
        assertEquals("3 puntos en rotación: 1 (150, 300) → 2 (400, 220) → 3 (-5, 8)",
                SelectorPosicion.describir(TRES, true));
    }

    @Test
    void conElCursorRecuerdaLosPuntosGuardados() {
        assertEquals("Clic donde esté el cursor · último punto: X: 150, Y: 300",
                SelectorPosicion.describir(TRES.subList(0, 1), false));
        assertEquals("Clic donde esté el cursor · 3 puntos guardados", SelectorPosicion.describir(TRES, false));
    }
}
