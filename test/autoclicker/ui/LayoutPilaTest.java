package autoclicker.ui;

import org.junit.jupiter.api.Test;

import javax.swing.JPanel;
import java.awt.Dimension;

import static org.junit.jupiter.api.Assertions.assertEquals;

class LayoutPilaTest {

    private static JPanel bloque(int anchoPreferido, int altoPreferido) {
        JPanel p = new JPanel();
        p.setPreferredSize(new Dimension(anchoPreferido, altoPreferido));
        p.setMinimumSize(new Dimension(10, 10));
        return p;
    }

    @Test
    void siElContenedorEsMasAngostoQueSuPreferidoNoAplastaNada() {
        // Lo que pasaba con GridBagLayout al aparecer la barra de desplazamiento
        JPanel pila = new JPanel(new LayoutPila());
        JPanel a = bloque(656, 100);
        JPanel b = bloque(300, 169);
        pila.add(a, new LayoutPila.Lugar(0, 0));
        pila.add(b, new LayoutPila.Lugar(12, 0));

        pila.setSize(642, 281);
        pila.doLayout();

        assertEquals(100, a.getHeight());
        assertEquals(169, b.getHeight());
        assertEquals(112, b.getY());
        assertEquals(642, a.getWidth());
        assertEquals(642, b.getWidth());
    }

    @Test
    void elAltoMinimoEsElPreferidoParaQueQuienLaContieneLaDesplace() {
        JPanel pila = new JPanel(new LayoutPila());
        pila.add(bloque(100, 100), new LayoutPila.Lugar(0, 0));
        pila.add(bloque(100, 50), new LayoutPila.Lugar(12, 0));
        assertEquals(162, pila.getMinimumSize().height);
        assertEquals(162, pila.getPreferredSize().height);
    }

    @Test
    void elAltoQueSobraVaAQuienTienePeso() {
        JPanel pila = new JPanel(new LayoutPila());
        JPanel fijo = bloque(100, 40);
        JPanel flexible = bloque(100, 0);
        JPanel abajo = bloque(100, 30);
        pila.add(fijo, new LayoutPila.Lugar(0, 0));
        pila.add(flexible, new LayoutPila.Lugar(0, 1));
        pila.add(abajo, new LayoutPila.Lugar(0, 0));

        pila.setSize(100, 200);
        pila.doLayout();

        assertEquals(40, fijo.getHeight());
        assertEquals(130, flexible.getHeight());
        assertEquals(170, abajo.getY());
    }
}
