package autoclicker.ui;

import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.Insets;
import java.awt.LayoutManager2;
import java.util.IdentityHashMap;
import java.util.Map;

/**
 * Apila los componentes en vertical, cada uno a todo el ancho y con su alto
 * preferido; el alto que sobre se reparte entre los que tengan peso.
 *
 * Reemplaza a GridBagLayout en las pilas de tarjetas: cuando el contenedor es
 * un poco más angosto que su ancho preferido (por ejemplo, al aparecer la
 * barra de desplazamiento), GridBagLayout pasa a usar el tamaño MÍNIMO de
 * cada componente y las tarjetas se ven aplastadas. Aquí el alto nunca
 * depende del ancho disponible.
 */
final class LayoutPila implements LayoutManager2 {

    /** Cómo va un componente en la pila. */
    record Lugar(int espacioArriba, double peso) { }

    private final Map<Component, Lugar> lugares = new IdentityHashMap<>();

    @Override
    public void addLayoutComponent(Component componente, Object restriccion) {
        lugares.put(componente, (restriccion instanceof Lugar lugar) ? lugar : new Lugar(0, 0));
    }

    @Override
    public void addLayoutComponent(String nombre, Component componente) {
        addLayoutComponent(componente, null);
    }

    @Override
    public void removeLayoutComponent(Component componente) {
        lugares.remove(componente);
    }

    private Lugar lugar(Component c) {
        return lugares.getOrDefault(c, new Lugar(0, 0));
    }

    private Dimension medir(Container padre, boolean minimo) {
        int ancho = 0;
        int alto = 0;
        for (Component c : padre.getComponents()) {
            if (!c.isVisible()) continue;
            Dimension d = minimo ? c.getMinimumSize() : c.getPreferredSize();
            ancho = Math.max(ancho, d.width);
            // El alto mínimo de la pila es el preferido: así nunca se aplasta,
            // y si no cabe, quien la contiene la desplaza.
            alto += lugar(c).espacioArriba() + c.getPreferredSize().height;
        }
        Insets m = padre.getInsets();
        return new Dimension(ancho + m.left + m.right, alto + m.top + m.bottom);
    }

    @Override
    public Dimension preferredLayoutSize(Container padre) {
        return medir(padre, false);
    }

    @Override
    public Dimension minimumLayoutSize(Container padre) {
        return medir(padre, true);
    }

    @Override
    public Dimension maximumLayoutSize(Container padre) {
        return new Dimension(Integer.MAX_VALUE, Integer.MAX_VALUE);
    }

    @Override
    public void layoutContainer(Container padre) {
        Insets m = padre.getInsets();
        int ancho = padre.getWidth() - m.left - m.right;
        // Primero cada hijo toma el ancho que le va a tocar: así los que se ajustan
        // al ancho (notas en varias líneas, columnas que se apilan) piden su alto real
        for (Component c : padre.getComponents()) {
            if (c.isVisible() && c.getWidth() != ancho) prepararAncho(c, ancho);
        }
        int sobra = padre.getHeight() - preferredLayoutSize(padre).height;
        double pesoTotal = 0;
        for (Component c : padre.getComponents()) {
            if (c.isVisible()) pesoTotal += lugar(c).peso();
        }
        int y = m.top;
        for (Component c : padre.getComponents()) {
            if (!c.isVisible()) continue;
            Lugar lugar = lugar(c);
            int alto = c.getPreferredSize().height;
            if (sobra > 0 && pesoTotal > 0 && lugar.peso() > 0) {
                alto += (int) Math.round(sobra * lugar.peso() / pesoTotal);
            }
            y += lugar.espacioArriba();
            c.setBounds(m.left, y, ancho, alto);
            y += alto;
        }
    }

    /** Da al componente su ancho y acomoda lo de adentro, dos veces para que los altos se asienten. */
    static void prepararAncho(Component c, int ancho) {
        for (int vuelta = 0; vuelta < 2; vuelta++) {
            c.setSize(ancho, Math.max(1, c.getPreferredSize().height));
            acomodar(c);
        }
    }

    private static void acomodar(Component c) {
        if (!(c instanceof Container k)) return;
        k.doLayout();
        for (Component hijo : k.getComponents()) acomodar(hijo);
    }

    @Override public float getLayoutAlignmentX(Container padre) { return 0.5f; }
    @Override public float getLayoutAlignmentY(Container padre) { return 0f; }
    @Override public void invalidateLayout(Container padre) { }
}
