package autoclicker.ui;

import autoclicker.persistencia.PreferenciasRepository;
import autoclicker.ui.componentes.Animacion;
import autoclicker.ui.componentes.BarraLateral;
import autoclicker.ui.componentes.BotonModerno;
import autoclicker.ui.componentes.Etiqueta;
import autoclicker.ui.tema.Tema;

import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.JWindow;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GraphicsEnvironment;
import java.awt.GridLayout;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;

/**
 * Recuadro pequeño, siempre encima de todo, que aparece al minimizar con algo
 * en marcha: dice qué está haciendo y deja detenerlo o volver a la ventana sin
 * buscarla. Se puede arrastrar; recuerda dónde se dejó.
 */
// Hereda Serializable de Swing, pero nunca se serializa: el aviso "serial" no aplica.
@SuppressWarnings("serial")
final class MiniPanel extends JWindow {

    private static final int ANCHO = 420;
    private static final String CLAVE_X = "miniPanel.x";
    private static final String CLAVE_Y = "miniPanel.y";

    private final PreferenciasRepository preferencias;
    private final Etiqueta titulo = new Etiqueta("", Etiqueta.Rol.TEXTO, Tema.fuente(Font.BOLD, 12f));
    private final Etiqueta detalle = new Etiqueta("", Etiqueta.Rol.SUAVE, Tema.fuente(Font.PLAIN, 12f));
    private final Punto punto = new Punto();

    MiniPanel(PreferenciasRepository preferencias, Runnable detener, Runnable abrir) {
        this.preferencias = preferencias;
        setAlwaysOnTop(true);
        setFocusableWindowState(false); // no le quita el foco al juego
        // Esquinas redondeadas solo si el sistema deja ventanas con transparencia
        if (getGraphicsConfiguration().getDevice().isWindowTranslucencySupported(
                java.awt.GraphicsDevice.WindowTranslucency.PERPIXEL_TRANSLUCENT)) {
            setBackground(new Color(0, 0, 0, 0));
        }

        BotonModerno detenerBtn = new BotonModerno("Detener", BotonModerno.Variante.PELIGRO);
        BotonModerno abrirBtn = new BotonModerno("Abrir", BotonModerno.Variante.SECUNDARIO);
        for (BotonModerno b : new BotonModerno[]{detenerBtn, abrirBtn}) {
            b.setFont(Tema.fuente(Font.BOLD, 12f));
            b.setBorder(BorderFactory.createEmptyBorder(6, 12, 6, 12));
            b.setFocusable(false);
        }
        detenerBtn.addActionListener(e -> detener.run());
        abrirBtn.addActionListener(e -> abrir.run());

        JPanel textos = new JPanel(new GridLayout(2, 1));
        textos.setOpaque(false);
        textos.add(titulo);
        textos.add(detalle);

        JPanel botones = new JPanel(new GridLayout(1, 2, 6, 0));
        botones.setOpaque(false);
        botones.add(detenerBtn);
        botones.add(abrirBtn);

        JPanel fondo = new Fondo();
        fondo.setLayout(new BorderLayout(10, 0));
        fondo.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 10));
        fondo.add(punto, BorderLayout.WEST);
        fondo.add(textos, BorderLayout.CENTER);
        fondo.add(botones, BorderLayout.EAST);
        setContentPane(fondo);

        MouseAdapter arrastrar = new MouseAdapter() {
            private Point inicio;
            @Override public void mousePressed(MouseEvent e) { inicio = e.getPoint(); }
            @Override public void mouseDragged(MouseEvent e) {
                if (inicio == null) return;
                Point p = getLocation();
                setLocation(p.x + e.getX() - inicio.x, p.y + e.getY() - inicio.y);
            }
            @Override public void mouseReleased(MouseEvent e) {
                inicio = null;
                preferencias.guardarNumero(CLAVE_X, getX());
                preferencias.guardarNumero(CLAVE_Y, getY());
            }
        };
        fondo.addMouseListener(arrastrar);
        fondo.addMouseMotionListener(arrastrar);

        pack();
        setSize(ANCHO, getHeight());
        colocar();
    }

    /** Lo pone donde se dejó; si ya no cabe (otra pantalla), abajo a la derecha. */
    private void colocar() {
        Rectangle pantalla = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        int x = (int) preferencias.cargarNumero(CLAVE_X, Integer.MIN_VALUE);
        int y = (int) preferencias.cargarNumero(CLAVE_Y, Integer.MIN_VALUE);
        Rectangle guardado = new Rectangle(x, y, getWidth(), getHeight());
        if (!estaEnAlgunaPantalla(guardado)) {
            x = pantalla.x + pantalla.width - getWidth() - 16;
            y = pantalla.y + pantalla.height - getHeight() - 16;
        }
        setLocation(x, y);
    }

    private static boolean estaEnAlgunaPantalla(Rectangle r) {
        for (var d : GraphicsEnvironment.getLocalGraphicsEnvironment().getScreenDevices()) {
            if (d.getDefaultConfiguration().getBounds().contains(r.x + 20, r.y + 10)) return true;
        }
        return false;
    }

    /** Aparece con un fundido (si el sistema deja ventanas translúcidas). */
    @Override
    public void setVisible(boolean visible) {
        boolean fundir = visible && !isVisible() && Animacion.activas()
                && getGraphicsConfiguration().getDevice().isWindowTranslucencySupported(
                        java.awt.GraphicsDevice.WindowTranslucency.TRANSLUCENT);
        if (fundir) setOpacity(0f);
        super.setVisible(visible);
        if (fundir) Animacion.correr(Animacion.LENTA, t -> setOpacity((float) t), null);
    }

    /** Actualiza lo que muestra. */
    void mostrar(String texto, String detalleTexto, BarraLateral.Actividad actividad) {
        titulo.setText(texto);
        detalle.setText(detalleTexto);
        punto.actividad = actividad;
        repaint();
    }

    private static final class Fondo extends JPanel {
        Fondo() {
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            Tema.suavizar(g2);
            g2.setColor(Tema.paleta().tarjeta());
            g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), 16, 16));
            g2.setColor(Tema.paleta().borde());
            g2.draw(new RoundRectangle2D.Float(0.5f, 0.5f, getWidth() - 1f, getHeight() - 1f, 16, 16));
            g2.dispose();
        }
    }

    private static final class Punto extends JComponent {
        BarraLateral.Actividad actividad = BarraLateral.Actividad.ACTIVA;

        @Override public Dimension getPreferredSize() { return new Dimension(14, 14); }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            Tema.suavizar(g2);
            Color c = (actividad == BarraLateral.Actividad.GRABANDO) ? Tema.paleta().peligro() : Tema.paleta().exito();
            float cy = getHeight() / 2f;
            g2.setColor(Tema.mezclar(Tema.paleta().tarjeta(), c, 0.3f));
            g2.fill(new Ellipse2D.Float(0, cy - 7, 14, 14));
            g2.setColor(c);
            g2.fill(new Ellipse2D.Float(3, cy - 4, 8, 8));
            g2.dispose();
        }
    }
}
