package autoclicker.ui.componentes;

import autoclicker.ui.componentes.BarraLateral.Icono;
import autoclicker.ui.componentes.BarraLateral.Item;
import org.junit.jupiter.api.Test;

import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BarraLateralTest {

    private static BarraLateral barra() {
        BarraLateral b = new BarraLateral(List.of(
                new Item("A", Icono.CURSOR, "Grupo 1", false),
                new Item("B", Icono.TECLADO, "Grupo 1", false),
                new Item("C", Icono.RUTINA, "Grupo 2", false),
                new Item("Opciones", Icono.OPCIONES, null, true)));
        b.setSize(200, 600);
        return b;
    }

    @Test
    void losGruposDejanEspacioParaSuTituloYOpcionesVaAlFondo() {
        List<Rectangle> r = barra().posiciones(600);
        assertEquals(BarraLateral.ALTO_GRUPO, r.get(0).y);
        assertEquals(r.get(0).y + BarraLateral.ALTO_ITEM + 2, r.get(1).y, "mismo grupo: sin título en medio");
        assertEquals(r.get(1).y + BarraLateral.ALTO_ITEM + 2 + BarraLateral.ALTO_GRUPO, r.get(2).y);
        assertEquals(600 - BarraLateral.ALTO_ITEM, r.get(3).y);
    }

    @Test
    void unClicEnUnaSeccionLaElige() {
        BarraLateral b = barra();
        List<Integer> elegidos = new ArrayList<>();
        b.setAlElegir(elegidos::add);
        assertEquals(2, b.itemEn(b.posiciones(600).get(2).y + 5));
        assertEquals(-1, b.itemEn(5), "el título del grupo no es una sección");
        b.elegir(2);
        b.elegir(2);
        assertEquals(List.of(2), elegidos, "elegir la misma no avisa otra vez");
    }

    @Test
    void lasFlechasRecorrenLasSeccionesDandoLaVuelta() {
        BarraLateral b = barra();
        teclear(b, KeyEvent.VK_UP);
        assertEquals(3, b.seleccionado());
        teclear(b, KeyEvent.VK_DOWN);
        assertEquals(0, b.seleccionado());
        teclear(b, KeyEvent.VK_END);
        assertEquals(3, b.seleccionado());
        teclear(b, KeyEvent.VK_HOME);
        assertEquals(0, b.seleccionado());
    }

    @Test
    void marcaLoQueEstaEnMarchaYSeDibujaSinErrores() {
        BarraLateral b = barra();
        b.setActividad(1, BarraLateral.Actividad.GRABANDO);
        assertEquals(BarraLateral.Actividad.GRABANDO, b.actividad(1));
        BufferedImage img = new BufferedImage(200, 600, BufferedImage.TYPE_INT_ARGB);
        b.paint(img.getGraphics());
        assertTrue(b.getPreferredSize().height >= 4 * BarraLateral.ALTO_ITEM);
    }

    @Test
    void necesitaSecciones() {
        assertThrows(IllegalArgumentException.class, () -> new BarraLateral(List.of()));
    }

    private static void teclear(BarraLateral b, int tecla) {
        for (var l : b.getKeyListeners()) {
            l.keyPressed(new KeyEvent(b, KeyEvent.KEY_PRESSED, 0, 0, tecla, KeyEvent.CHAR_UNDEFINED));
        }
    }
}
