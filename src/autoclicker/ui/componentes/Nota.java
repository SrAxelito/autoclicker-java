package autoclicker.ui.componentes;

import autoclicker.ui.tema.Tema;

import javax.swing.JTextArea;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;

/**
 * Texto de ayuda que pasa a la línea siguiente cuando no cabe, en vez de
 * cortarse con "…". Su alto preferido depende del ancho que le toque.
 */
// Hereda Serializable de Swing, pero nunca se serializa: el aviso "serial" no aplica.
@SuppressWarnings("serial")
public final class Nota extends JTextArea {

    /** Ancho que pide como mínimo: lo demás lo decide quien la contiene. */
    private static final int ANCHO_PEDIDO = 120;

    public Nota(String texto) {
        this(texto, Tema.fuente(Font.PLAIN, 12f));
    }

    public Nota(String texto, Font fuente) {
        super();
        // El texto se pone después de fijar el cursor, para que no desplace la página al crearla
        if (getCaret() instanceof javax.swing.text.DefaultCaret c) c.setUpdatePolicy(javax.swing.text.DefaultCaret.NEVER_UPDATE);
        setText(texto);
        setFont(fuente);
        setLineWrap(true);
        setWrapStyleWord(true);
        setEditable(false);
        setFocusable(false);
        setOpaque(false);
        setBorder(null);
        setHighlighter(null);
        // Que el cursor invisible del texto nunca haga desplazar la página hasta la nota
        if (getCaret() instanceof javax.swing.text.DefaultCaret c) c.setUpdatePolicy(javax.swing.text.DefaultCaret.NEVER_UPDATE);
        getAccessibleContext().setAccessibleName(texto);
    }

    @Override
    public Color getForeground() {
        return Tema.paleta() == null ? super.getForeground() : Tema.paleta().textoSuave();
    }

    /**
     * Sin esto pediría el ancho de su línea más larga y obligaría a la
     * ventana a ser así de ancha. Con un ancho ya asignado, el alto es el de
     * las líneas que ocupa a ese ancho.
     */
    @Override
    public Dimension getPreferredSize() {
        Dimension d = super.getPreferredSize();
        int ancho = getWidth();
        if (ancho > 0) {
            int altoLinea = getFontMetrics(getFont()).getHeight();
            int lineas = contarLineas(ancho);
            d.height = Math.max(altoLinea, lineas * altoLinea);
        }
        d.width = Math.min(d.width, ANCHO_PEDIDO);
        return d;
    }

    @Override
    public Dimension getMinimumSize() {
        return new Dimension(ANCHO_PEDIDO, super.getMinimumSize().height);
    }

    /** Cuántas líneas ocupa el texto a este ancho, cortando por palabras. */
    int contarLineas(int ancho) {
        java.awt.FontMetrics fm = getFontMetrics(getFont());
        int lineas = 0;
        for (String parrafo : getText().split("\n", -1)) {
            lineas++;
            int usado = 0;
            for (String palabra : parrafo.split(" ")) {
                int w = fm.stringWidth(usado == 0 ? palabra : " " + palabra);
                if (usado > 0 && usado + w > ancho) {
                    lineas++;
                    usado = fm.stringWidth(palabra);
                } else {
                    usado += w;
                }
            }
        }
        return lineas;
    }

    @Override
    public void setBounds(int x, int y, int ancho, int alto) {
        boolean cambiaAncho = ancho != getWidth();
        super.setBounds(x, y, ancho, alto);
        // Con otro ancho puede necesitar otro alto: se pide otra pasada de diseño
        if (cambiaAncho && getParent() != null && getPreferredSize().height != alto) revalidate();
    }
}
