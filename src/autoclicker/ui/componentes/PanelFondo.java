package autoclicker.ui.componentes;

import autoclicker.ui.tema.Tema;

import javax.swing.*;
import java.awt.*;

/**
 * Panel que usa el color de fondo del tema activo.
 */
// Hereda Serializable de Swing, pero nunca se serializa: el aviso "serial" no aplica.
@SuppressWarnings("serial")
public final class PanelFondo extends JPanel {

    public PanelFondo(LayoutManager layout) {
        super(layout);
        setOpaque(true);
    }

    @Override
    public Color getBackground() {
        return Tema.paleta().fondo();
    }
}
