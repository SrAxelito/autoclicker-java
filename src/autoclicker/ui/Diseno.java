package autoclicker.ui;

import autoclicker.ui.componentes.Nota;
import autoclicker.ui.componentes.PanelTarjeta;

import javax.swing.*;
import java.awt.*;

/**
 * Piezas de maquetación que comparten las ventanas y los paneles.
 */
final class Diseno {

    private Diseno() { }

    static PanelTarjeta tarjeta(String titulo, JComponent control, String nota) {
        PanelTarjeta tarjeta = new PanelTarjeta(titulo);
        tarjeta.getContenido().add(control, BorderLayout.NORTH);
        if (nota != null) {
            tarjeta.getContenido().add(new Nota(nota), BorderLayout.CENTER);
        }
        return tarjeta;
    }

    static JComponent dosColumnas(JComponent izquierda, JComponent derecha) {
        // Lado a lado si caben; si la ventana es angosta, una debajo de otra
        JPanel panel = new JPanel(new LayoutColumnas(12));
        panel.setOpaque(false);
        panel.add(izquierda);
        panel.add(derecha);
        return panel;
    }

    /**
     * Apila componentes verticalmente ocupando todo el ancho. Pone en el panel
     * un {@link LayoutPila}, que nunca aplasta las tarjetas.
     */
    static final class Pila {
        private final JPanel panel;

        Pila(JPanel panel) {
            this.panel = panel;
            if (!(panel.getLayout() instanceof LayoutPila)) panel.setLayout(new LayoutPila());
        }

        void agregar(JComponent componente, int espacioArriba) {
            panel.add(componente, new LayoutPila.Lugar(espacioArriba, 0));
        }

        void agregar(JComponent componente, int espacioArriba, double pesoVertical) {
            panel.add(componente, new LayoutPila.Lugar(espacioArriba, pesoVertical));
        }

        /** Espacio flexible: empuja lo que venga después hacia abajo. */
        void agregarRelleno() {
            JPanel relleno = new JPanel();
            relleno.setOpaque(false);
            relleno.setPreferredSize(new Dimension(0, 0));
            panel.add(relleno, new LayoutPila.Lugar(0, 1));
        }
    }
}
