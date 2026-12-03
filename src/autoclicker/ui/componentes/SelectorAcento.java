package autoclicker.ui.componentes;

import autoclicker.ui.tema.Acento;
import autoclicker.ui.tema.Tema;

import javax.swing.JComponent;
import java.awt.BasicStroke;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Ellipse2D;
import java.util.function.Consumer;

/**
 * Fila de círculos de color para elegir el acento. Muestra el tono del tema
 * actual; se maneja con el mouse o con las flechas.
 */
// Hereda Serializable de Swing, pero nunca se serializa: el aviso "serial" no aplica.
@SuppressWarnings("serial")
public final class SelectorAcento extends JComponent {

    private static final int DIAMETRO = 26;
    private static final int ESPACIO = 12;
    private static final int MARGEN = 4;

    private final Acento[] acentos = Acento.values();
    private int elegido;
    private int sobre = -1;
    private Consumer<Acento> alCambiar = a -> { };

    public SelectorAcento(Acento inicial) {
        elegido = inicial.ordinal();
        setFocusable(true);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        getAccessibleContext().setAccessibleName("Color de acento");
        MouseAdapter mouse = new MouseAdapter() {
            @Override public void mousePressed(MouseEvent e) {
                int i = indiceEn(e.getX());
                if (i >= 0) {
                    requestFocusInWindow();
                    elegir(i);
                }
            }
            @Override public void mouseMoved(MouseEvent e) {
                int i = indiceEn(e.getX());
                if (i != sobre) {
                    sobre = i;
                    setToolTipText(i >= 0 ? acentos[i].toString() : null);
                    repaint();
                }
            }
            @Override public void mouseExited(MouseEvent e) {
                sobre = -1;
                repaint();
            }
        };
        addMouseListener(mouse);
        addMouseMotionListener(mouse);
        addKeyListener(new KeyAdapter() {
            @Override public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_RIGHT) elegir(Math.min(acentos.length - 1, elegido + 1));
                else if (e.getKeyCode() == KeyEvent.VK_LEFT) elegir(Math.max(0, elegido - 1));
            }
        });
        addFocusListener(new FocusAdapter() {
            @Override public void focusGained(FocusEvent e) { repaint(); }
            @Override public void focusLost(FocusEvent e) { repaint(); }
        });
    }

    public void setAlCambiar(Consumer<Acento> accion) {
        this.alCambiar = (accion != null) ? accion : a -> { };
    }

    public Acento getSeleccion() {
        return acentos[elegido];
    }

    private void elegir(int i) {
        if (i == elegido) return;
        elegido = i;
        getAccessibleContext().setAccessibleDescription(acentos[i].toString());
        repaint();
        alCambiar.accept(acentos[i]);
    }

    int indiceEn(int x) {
        int i = (x - MARGEN) / (DIAMETRO + ESPACIO);
        int dentro = (x - MARGEN) % (DIAMETRO + ESPACIO);
        return (x >= MARGEN && i < acentos.length && dentro <= DIAMETRO) ? i : -1;
    }

    @Override
    public Dimension getPreferredSize() {
        return new Dimension(MARGEN * 2 + acentos.length * DIAMETRO + (acentos.length - 1) * ESPACIO,
                DIAMETRO + MARGEN * 2);
    }

    @Override
    public Dimension getMinimumSize() {
        return getPreferredSize();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        Tema.suavizar(g2);
        boolean oscuro = Tema.actual().esOscuro();
        int y = (getHeight() - DIAMETRO) / 2;
        for (int i = 0; i < acentos.length; i++) {
            int x = MARGEN + i * (DIAMETRO + ESPACIO);
            g2.setColor(acentos[i].color(oscuro));
            g2.fill(new Ellipse2D.Float(x, y, DIAMETRO, DIAMETRO));
            if (i == elegido || i == sobre) {
                g2.setColor(i == elegido ? Tema.paleta().texto() : Tema.paleta().textoSuave());
                g2.setStroke(new BasicStroke(i == elegido ? 2f : 1.2f));
                g2.draw(new Ellipse2D.Float(x - 3.5f, y - 3.5f, DIAMETRO + 7, DIAMETRO + 7));
            }
            if (i == elegido) {
                // Marca de "elegido" en el color que se lee sobre ese acento
                g2.setColor(acentos[i].textoEncima(oscuro));
                g2.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                int cx = x + DIAMETRO / 2;
                int cy = y + DIAMETRO / 2;
                g2.drawPolyline(new int[]{cx - 5, cx - 1, cx + 5}, new int[]{cy, cy + 4, cy - 4}, 3);
            }
        }
        if (isFocusOwner()) {
            int x = MARGEN + elegido * (DIAMETRO + ESPACIO);
            g2.setColor(Tema.paleta().acento());
            g2.setStroke(new BasicStroke(1f));
            g2.drawLine(x, y + DIAMETRO + 3, x + DIAMETRO, y + DIAMETRO + 3);
        }
        g2.dispose();
    }

    @Override
    public javax.accessibility.AccessibleContext getAccessibleContext() {
        if (accessibleContext == null) {
            accessibleContext = new AccessibleJComponent() {
                @Override public javax.accessibility.AccessibleRole getAccessibleRole() {
                    return javax.accessibility.AccessibleRole.RADIO_BUTTON;
                }
            };
        }
        return accessibleContext;
    }
}
