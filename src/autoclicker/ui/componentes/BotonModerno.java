package autoclicker.ui.componentes;

import autoclicker.ui.tema.Tema;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.geom.RoundRectangle2D;

/**
 * Botón plano con esquinas redondeadas y efecto al pasar el mouse.
 */
// Hereda Serializable de Swing, pero nunca se serializa: el aviso "serial" no aplica.
@SuppressWarnings("serial")
public final class BotonModerno extends JButton {

    public enum Variante { PRIMARIO, SECUNDARIO, PELIGRO }

    private final Variante variante;
    private String textoCorto;
    /** Si dibuja una flecha hacia abajo tras el texto (el botón abre un menú). */
    private boolean flechaMenu;

    public BotonModerno(String texto, Variante variante) {
        super(texto);
        this.variante = variante;
        setFont(Tema.fuente(Font.BOLD, 14f));
        setBorder(new EmptyBorder(13, 22, 13, 22));
        setContentAreaFilled(false);
        setBorderPainted(false);
        setFocusPainted(false);
        setOpaque(false);
        setRolloverEnabled(true);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        // El color de "mouse encima" entra y sale con un fundido corto
        getModel().addChangeListener(e -> {
            boolean ahora = getModel().isRollover() && isEnabled();
            if (ahora == rolloverAntes) return;
            rolloverAntes = ahora;
            double desde = brillo;
            double hasta = ahora ? 1 : 0;
            if (fundido != null) fundido.cancelar();
            fundido = Animacion.correr(Animacion.RAPIDA, t -> {
                brillo = Animacion.entre(desde, hasta, t);
                repaint();
            }, null);
        });
    }

    /** 0 = normal, 1 = con el mouse encima (valores intermedios durante el fundido). */
    private double brillo;
    private boolean rolloverAntes;
    private Animacion fundido;

    /** Texto completo y una versión corta que se usa si el completo no cabe. */
    public void setTextos(String completo, String corto) {
        this.textoCorto = corto;
        setText(completo);
        repaint();
    }

    /** Marca el botón como uno que abre un menú: dibuja una flecha pequeña tras el texto. */
    public void setFlechaMenu(boolean flecha) {
        this.flechaMenu = flecha;
        revalidate();
        repaint();
    }

    private static final int ANCHO_FLECHA = 14;

    private String textoVisible(FontMetrics fm) {
        String texto = getText();
        if (textoCorto != null && fm.stringWidth(texto) > getWidth() - 24) return textoCorto;
        return texto;
    }

    @Override
    public Dimension getPreferredSize() {
        Dimension d = super.getPreferredSize();
        if (textoCorto != null) {
            FontMetrics fm = getFontMetrics(getFont());
            Insets in = getInsets();
            d.width = fm.stringWidth(textoCorto) + in.left + in.right;
        }
        if (flechaMenu) d.width += ANCHO_FLECHA;
        return d;
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        Tema.suavizar(g2);

        Color fondo;
        Color texto;
        if (!isEnabled()) {
            fondo = Tema.paleta().deshabilitado();
            texto = Tema.paleta().textoDeshabilitado();
        } else if (variante == Variante.PRIMARIO) {
            fondo = Tema.paleta().acento();
            texto = Tema.paleta().textoSobreAcento();
        } else if (variante == Variante.PELIGRO) {
            fondo = Tema.paleta().peligroFondo();
            texto = Tema.paleta().peligro();
        } else {
            fondo = Tema.paleta().campo();
            texto = Tema.paleta().texto();
        }

        if (isEnabled()) {
            ButtonModel m = getModel();
            if (m.isPressed()) {
                fondo = Tema.mezclar(fondo, Color.BLACK, 0.12f);
            } else if (brillo > 0) {
                Color normal = fondo;
                Color encima = switch (variante) {
                    case PRIMARIO -> Tema.paleta().acentoClaro()
                            ? Tema.mezclar(fondo, Color.BLACK, 0.10f) : Tema.mezclar(fondo, Color.WHITE, 0.14f);
                    case PELIGRO -> Tema.mezclar(fondo, Tema.paleta().peligro(), 0.10f);
                    case SECUNDARIO -> Tema.mezclar(fondo, Tema.paleta().borde(), 0.40f);
                };
                fondo = Tema.mezclar(normal, encima, (float) brillo);
            }
        }

        float w = getWidth();
        float h = getHeight();
        g2.setColor(fondo);
        g2.fill(new RoundRectangle2D.Float(0, 0, w, h, Tema.RADIO, Tema.RADIO));

        if (variante == Variante.SECUNDARIO && isEnabled()) {
            g2.setColor(Tema.paleta().borde());
            g2.setStroke(new BasicStroke(1f));
            g2.draw(new RoundRectangle2D.Float(0.5f, 0.5f, w - 1f, h - 1f, Tema.RADIO, Tema.RADIO));
        }

        if (isFocusOwner() && isEnabled()) {
            Color bordeFoco = switch (variante) {
                case PRIMARIO -> Tema.mezclar(fondo, Tema.paleta().textoSobreAcento(), 0.55f);
                case PELIGRO -> Tema.mezclar(Tema.paleta().peligro(), Tema.paleta().peligroFondo(), 0.5f);
                case SECUNDARIO -> Tema.paleta().acento();
            };
            g2.setColor(bordeFoco);
            g2.setStroke(new BasicStroke(2f));
            g2.draw(new RoundRectangle2D.Float(3, 3, w - 6, h - 6, Tema.RADIO - 4, Tema.RADIO - 4));
        }

        g2.setFont(getFont());
        g2.setColor(texto);
        FontMetrics fm = g2.getFontMetrics();
        String visible = textoVisible(fm);
        int extra = flechaMenu ? ANCHO_FLECHA : 0;
        int x = (getWidth() - fm.stringWidth(visible) - extra) / 2;
        int y = (getHeight() - fm.getHeight()) / 2 + fm.getAscent();
        g2.drawString(visible, x, y);
        if (flechaMenu) {
            int fx = x + fm.stringWidth(visible) + 7;
            int fy = getHeight() / 2 - 2;
            g2.setStroke(new BasicStroke(1.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.drawPolyline(new int[]{fx, fx + 4, fx + 8}, new int[]{fy, fy + 4, fy}, 3);
        }
        g2.dispose();
    }
}
