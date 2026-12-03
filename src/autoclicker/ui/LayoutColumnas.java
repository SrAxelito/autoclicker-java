package autoclicker.ui;

import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.Insets;
import java.awt.LayoutManager;

/**
 * Dos (o más) columnas del mismo ancho si caben; si el contenedor es más
 * angosto que lo que piden lado a lado, se apilan una debajo de otra.
 */
final class LayoutColumnas implements LayoutManager {

    private final int espacio;
    /** Cómo quedó la última vez, para pedir otra pasada de diseño si cambia. */
    private final java.util.Map<Container, Boolean> ultimo = new java.util.WeakHashMap<>();

    LayoutColumnas(int espacio) {
        this.espacio = espacio;
    }

    /** Si con este ancho van lado a lado. Visible al paquete para probarlo. */
    boolean ladoALado(Container padre, int ancho) {
        if (ancho <= 0) return true;
        int necesario = 0;
        Component[] hijos = padre.getComponents();
        for (Component c : hijos) necesario = Math.max(necesario, c.getMinimumSize().width);
        Insets m = padre.getInsets();
        return ancho - m.left - m.right >= necesario * hijos.length + espacio * (hijos.length - 1);
    }

    @Override public void addLayoutComponent(String nombre, Component c) { }
    @Override public void removeLayoutComponent(Component c) { }

    @Override
    public Dimension preferredLayoutSize(Container padre) {
        return medir(padre, false);
    }

    @Override
    public Dimension minimumLayoutSize(Container padre) {
        return medir(padre, true);
    }

    private Dimension medir(Container padre, boolean minimo) {
        Component[] hijos = padre.getComponents();
        Insets m = padre.getInsets();
        boolean juntos = ladoALado(padre, padre.getWidth());
        int ancho = 0;
        int alto = 0;
        for (Component c : hijos) {
            Dimension d = minimo ? c.getMinimumSize() : c.getPreferredSize();
            if (juntos) {
                ancho += d.width;
                alto = Math.max(alto, c.getPreferredSize().height);
            } else {
                ancho = Math.max(ancho, d.width);
                alto += c.getPreferredSize().height;
            }
        }
        int huecos = espacio * Math.max(0, hijos.length - 1);
        if (juntos) ancho += huecos; else alto += huecos;
        if (minimo) {
            // Apilados entran en el ancho de la más ancha
            int masAncha = 0;
            for (Component c : hijos) masAncha = Math.max(masAncha, c.getMinimumSize().width);
            ancho = masAncha;
        }
        return new Dimension(ancho + m.left + m.right, alto + m.top + m.bottom);
    }

    @Override
    public void layoutContainer(Container padre) {
        Component[] hijos = padre.getComponents();
        if (hijos.length == 0) return;
        Insets m = padre.getInsets();
        int ancho = padre.getWidth() - m.left - m.right;
        boolean juntos = ladoALado(padre, padre.getWidth());
        Boolean antes = ultimo.put(padre, juntos);
        // Al pasar de columnas a apiladas cambia el alto: quien la contiene debe volver a medir
        if (antes != null && antes != juntos && padre instanceof javax.swing.JComponent jc) jc.revalidate();
        if (juntos) {
            int col = (ancho - espacio * (hijos.length - 1)) / hijos.length;
            int alto = 0;
            for (Component c : hijos) alto = Math.max(alto, c.getPreferredSize().height);
            int x = m.left;
            for (Component c : hijos) {
                c.setBounds(x, m.top, col, alto);
                x += col + espacio;
            }
        } else {
            int y = m.top;
            for (Component c : hijos) {
                int alto = c.getPreferredSize().height;
                c.setBounds(m.left, y, ancho, alto);
                y += alto + espacio;
            }
        }
    }
}
