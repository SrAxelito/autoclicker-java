package autoclicker.ui.componentes;

import javax.swing.JPanel;
import java.awt.AlphaComposite;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.LayoutManager;

/**
 * Panel cuyo contenido puede aparecer con un fundido y subiendo unos píxeles
 * (al cambiar de sección). Fuera de la animación se dibuja como un panel normal.
 */
// Hereda Serializable de Swing, pero nunca se serializa: el aviso "serial" no aplica.
@SuppressWarnings("serial")
public final class PanelFundido extends JPanel {

    private static final int DESPLAZAMIENTO = 10;

    /** 1 = todavía oculto, 0 = ya se ve; los valores intermedios son el fundido. */
    private double velo;
    private Animacion animacion;

    public PanelFundido(LayoutManager layout) {
        super(layout);
        setOpaque(false);
    }

    /** El contenido aparece de a poco. */
    public void aparecer() {
        if (!isShowing() || !Animacion.activas()) return;
        if (animacion != null) animacion.cancelar();
        animacion = Animacion.correr(Animacion.NORMAL, t -> {
            velo = 1 - t;
            repaint();
        }, null);
    }

    @Override
    public void paint(Graphics g) {
        if (velo <= 0) {
            super.paint(g);
            return;
        }
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, (float) (1 - velo)));
        g2.translate(0, Math.round(DESPLAZAMIENTO * velo));
        super.paint(g2);
        g2.dispose();
    }

    /** Para que nada quede "fantasma" del fotograma anterior detrás del fundido. */
    @Override
    public boolean isOpaque() {
        return false;
    }
}
