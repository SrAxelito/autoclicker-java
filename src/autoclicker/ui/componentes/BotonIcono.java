package autoclicker.ui.componentes;

import autoclicker.ui.tema.Tema;

import javax.swing.JButton;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.geom.RoundRectangle2D;

/** Botón cuadrado pequeño con el icono de "mostrar u ocultar la barra lateral". */
// Hereda Serializable de Swing, pero nunca se serializa: el aviso "serial" no aplica.
@SuppressWarnings("serial")
public final class BotonIcono extends JButton {

    public BotonIcono(String descripcion) {
        setToolTipText(descripcion);
        getAccessibleContext().setAccessibleName(descripcion);
        setContentAreaFilled(false);
        setBorderPainted(false);
        setFocusPainted(false);
        setOpaque(false);
        setRolloverEnabled(true);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
    }

    @Override
    public Dimension getPreferredSize() {
        return new Dimension(30, 30);
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        Tema.suavizar(g2);
        if (getModel().isRollover() || isFocusOwner()) {
            g2.setColor(Tema.mezclar(Tema.paleta().fondo(), Tema.paleta().borde(), 0.8f));
            g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), 9, 9));
        }
        Color c = getModel().isRollover() ? Tema.paleta().texto() : Tema.paleta().textoSuave();
        g2.setColor(c);
        g2.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        int x = (getWidth() - 16) / 2;
        int y = (getHeight() - 14) / 2;
        g2.draw(new RoundRectangle2D.Float(x, y, 16, 14, 4, 4));
        g2.drawLine(x + 6, y + 1, x + 6, y + 13);
        g2.dispose();
    }
}
