package autoclicker.ui.componentes;

import autoclicker.ui.tema.Tema;

import javax.accessibility.AccessibleContext;
import javax.accessibility.AccessibleRole;
import javax.swing.JComponent;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.IntConsumer;

/**
 * Navegación de la ventana: una lista vertical de secciones con icono,
 * agrupadas con un título pequeño, y un punto que avisa de lo que está en
 * marcha. Se maneja con el mouse o con las flechas del teclado.
 */
// Hereda Serializable de Swing, pero nunca se serializa: el aviso "serial" no aplica.
@SuppressWarnings("serial")
public final class BarraLateral extends JComponent {

    /** Los dibujos de los iconos. */
    public enum Icono { CURSOR, TECLADO, MOUSE, GRABAR_TECLADO, GRABAR_TODO, RUTINA, ANTI_AFK, OPCIONES }

    /** Qué está haciendo la sección: nada, trabajando (punto verde) o grabando (punto rojo). */
    public enum Actividad { LIBRE, ACTIVA, GRABANDO }

    /**
     * Una sección de la lista.
     * @param grupo título pequeño que se pone encima si cambia respecto a la anterior (null = ninguno)
     * @param abajo si va pegada al fondo de la barra (Opciones)
     */
    public record Item(String titulo, Icono icono, String grupo, boolean abajo) {
        public Item {
            Objects.requireNonNull(titulo);
            Objects.requireNonNull(icono);
        }
    }

    static final int ALTO_ITEM = 38;
    static final int ALTO_GRUPO = 30;
    private static final int MARGEN = 13;
    static final int ANCHO = 196;
    /** Plegada: solo el icono. */
    static final int ANCHO_PLEGADA = 44;

    private final List<Item> items;
    private final List<Actividad> actividades = new ArrayList<>();
    private int seleccionado;
    private int bajoElMouse = -1;
    private IntConsumer alElegir = i -> { };

    /** 0 = desplegada, 1 = plegada; los valores intermedios son la animación. */
    private double pliegue;
    private boolean plegada;
    private Animacion animPliegue;
    /** Dónde se dibuja el resaltado (se desliza hasta la sección elegida). */
    private double ySeleccion = -1;
    private Animacion animSeleccion;

    public BarraLateral(List<Item> items) {
        if (items.isEmpty()) throw new IllegalArgumentException("Hace falta al menos una sección.");
        this.items = List.copyOf(items);
        for (int i = 0; i < items.size(); i++) actividades.add(Actividad.LIBRE);
        setFocusable(true);
        setOpaque(false);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

        MouseAdapter mouse = new MouseAdapter() {
            @Override public void mousePressed(MouseEvent e) {
                int i = itemEn(e.getY());
                if (i >= 0) {
                    requestFocusInWindow();
                    elegir(i);
                }
            }
            @Override public void mouseMoved(MouseEvent e) {
                int i = itemEn(e.getY());
                if (i != bajoElMouse) {
                    bajoElMouse = i;
                    setToolTipText(i >= 0 ? items.get(i).titulo() + atajoDe(i) : null);
                    repaint();
                }
            }
            @Override public void mouseExited(MouseEvent e) {
                bajoElMouse = -1;
                repaint();
            }
        };
        addMouseListener(mouse);
        addMouseMotionListener(mouse);
        addKeyListener(new KeyAdapter() {
            @Override public void keyPressed(KeyEvent e) {
                switch (e.getKeyCode()) {
                    case KeyEvent.VK_UP -> elegir(Math.floorMod(seleccionado - 1, items.size()));
                    case KeyEvent.VK_DOWN -> elegir(Math.floorMod(seleccionado + 1, items.size()));
                    case KeyEvent.VK_HOME -> elegir(0);
                    case KeyEvent.VK_END -> elegir(items.size() - 1);
                    default -> { return; }
                }
                e.consume();
            }
        });
        addFocusListener(new FocusAdapter() {
            @Override public void focusGained(FocusEvent e) { repaint(); }
            @Override public void focusLost(FocusEvent e) { repaint(); }
        });
    }

    private static String atajoDe(int i) {
        return (i < 9) ? "  (Ctrl+" + (i + 1) + ")" : "";
    }

    public void setAlElegir(IntConsumer accion) {
        this.alElegir = (accion != null) ? accion : i -> { };
    }

    /** Cambia la sección marcada y avisa (si es otra). */
    public void elegir(int indice) {
        if (indice < 0 || indice >= items.size()) return;
        boolean cambia = indice != seleccionado;
        if (cambia && getHeight() > 0) deslizarResaltado(indice);
        seleccionado = indice;
        repaint();
        getAccessibleContext().setAccessibleDescription(items.get(indice).titulo());
        if (cambia) alElegir.accept(indice);
    }

    private void deslizarResaltado(int hacia) {
        List<Rectangle> r = posiciones(getHeight());
        double desde = (ySeleccion >= 0) ? ySeleccion : r.get(seleccionado).y;
        double hasta = r.get(hacia).y;
        if (animSeleccion != null) animSeleccion.cancelar();
        animSeleccion = Animacion.correr(Animacion.NORMAL, t -> {
            ySeleccion = Animacion.entre(desde, hasta, t);
            repaint();
        }, () -> {
            ySeleccion = -1;
            repaint();
        });
    }

    // ---- Plegar ----

    public boolean estaPlegada() {
        return plegada;
    }

    /** Pliega (solo iconos) o despliega la barra; con animación, el ancho cambia de a poco. */
    public void setPlegada(boolean si, boolean animar) {
        if (si == plegada && (animPliegue == null || !animPliegue.enCurso())) return;
        plegada = si;
        double desde = pliegue;
        double hasta = si ? 1 : 0;
        if (animPliegue != null) animPliegue.cancelar();
        if (!animar) {
            pliegue = hasta;
            alCambiarAncho();
            return;
        }
        animPliegue = Animacion.correr(Animacion.LENTA, t -> {
            pliegue = Animacion.entre(desde, hasta, t);
            alCambiarAncho();
        }, null);
    }

    private void alCambiarAncho() {
        revalidate();
        repaint();
    }

    /** Avance del pliegue (0 desplegada, 1 plegada). */
    public double pliegue() {
        return pliegue;
    }

    public int seleccionado() {
        return seleccionado;
    }

    public List<Item> items() {
        return items;
    }

    public void setActividad(int indice, Actividad actividad) {
        if (actividades.get(indice) != actividad) {
            actividades.set(indice, actividad);
            repaint();
        }
    }

    public Actividad actividad(int indice) {
        return actividades.get(indice);
    }

    // ---- Posiciones ----

    /** Dónde va cada sección (las de "abajo", pegadas al fondo). Visible al paquete para probarlo. */
    List<Rectangle> posiciones(int alto) {
        List<Rectangle> r = new ArrayList<>();
        int y = 0;
        String grupoAnterior = null;
        for (Item it : items) {
            if (it.abajo()) {
                r.add(null);
                continue;
            }
            if (it.grupo() != null && !it.grupo().equals(grupoAnterior)) y += ALTO_GRUPO;
            grupoAnterior = it.grupo();
            r.add(new Rectangle(0, y, getWidth(), ALTO_ITEM));
            y += ALTO_ITEM + 2;
        }
        int abajo = alto;
        for (int i = items.size() - 1; i >= 0; i--) {
            if (!items.get(i).abajo()) continue;
            abajo -= ALTO_ITEM;
            r.set(i, new Rectangle(0, abajo, getWidth(), ALTO_ITEM));
            abajo -= 2;
        }
        return r;
    }

    int itemEn(int y) {
        List<Rectangle> r = posiciones(getHeight());
        for (int i = 0; i < r.size(); i++) {
            if (r.get(i).y <= y && y < r.get(i).y + r.get(i).height) return i;
        }
        return -1;
    }

    @Override
    public Dimension getMinimumSize() {
        return getPreferredSize();
    }

    @Override
    public Dimension getPreferredSize() {
        int alto = 0;
        String grupoAnterior = null;
        for (Item it : items) {
            if (!it.abajo() && it.grupo() != null && !it.grupo().equals(grupoAnterior)) alto += ALTO_GRUPO;
            if (!it.abajo()) grupoAnterior = it.grupo();
            alto += ALTO_ITEM + 2;
        }
        int ancho = (int) Math.round(Animacion.entre(ANCHO, ANCHO_PLEGADA, pliegue));
        return new Dimension(ancho, alto + 24);
    }

    // ---- Dibujo ----

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        Tema.suavizar(g2);
        List<Rectangle> r = posiciones(getHeight());
        Font fuente = Tema.fuente(Font.PLAIN, 14f);
        Font fuenteElegida = Tema.fuente(Font.BOLD, 14f);
        Font fuenteGrupo = Tema.fuente(Font.BOLD, 10.5f);
        String grupoAnterior = null;

        float textoVisible = (float) Math.max(0, 1 - pliegue * 1.8);
        // Resaltado de la sección elegida (se desliza al cambiar)
        Rectangle elegida = r.get(seleccionado);
        double yRes = (ySeleccion >= 0 && !items.get(seleccionado).abajo()) ? ySeleccion : elegida.y;
        g2.setColor(Tema.mezclar(Tema.paleta().fondo(), Tema.paleta().acento(), 0.16f));
        g2.fill(new RoundRectangle2D.Double(0, yRes, getWidth(), elegida.height, Tema.RADIO_CAMPO, Tema.RADIO_CAMPO));
        if (isFocusOwner()) {
            g2.setColor(Tema.paleta().acento());
            g2.setStroke(new BasicStroke(1.5f));
            g2.draw(new RoundRectangle2D.Double(0.75, yRes + 0.75, getWidth() - 1.5, elegida.height - 1.5,
                    Tema.RADIO_CAMPO, Tema.RADIO_CAMPO));
        }

        for (int i = 0; i < items.size(); i++) {
            Item it = items.get(i);
            Rectangle area = r.get(i);
            if (!it.abajo() && it.grupo() != null && !it.grupo().equals(grupoAnterior)) {
                if (textoVisible > 0) {
                    g2.setFont(fuenteGrupo);
                    g2.setColor(conAlfa(Tema.paleta().textoSuave(), textoVisible));
                    g2.drawString(espaciado(it.grupo()), MARGEN, area.y - 10);
                }
                if (pliegue > 0 && grupoAnterior != null) {
                    // Plegada: una línea corta separa los grupos
                    g2.setColor(conAlfa(Tema.paleta().borde(), (float) pliegue));
                    g2.fillRect(MARGEN, area.y - ALTO_GRUPO / 2, 18, 1);
                }
            }
            if (!it.abajo()) grupoAnterior = it.grupo();

            boolean elegido = i == seleccionado;
            if (!elegido && i == bajoElMouse) {
                g2.setColor(Tema.mezclar(Tema.paleta().fondo(), Tema.paleta().borde(), 0.6f));
                g2.fill(new RoundRectangle2D.Float(0, area.y, getWidth(), area.height, Tema.RADIO_CAMPO, Tema.RADIO_CAMPO));
            }

            Color color = elegido ? Tema.paleta().acento() : Tema.paleta().textoSuave();
            dibujarIcono(g2, it.icono(), MARGEN, area.y + (area.height - 18) / 2, color);

            if (textoVisible > 0) {
                g2.setFont(elegido ? fuenteElegida : fuente);
                Color texto = elegido ? Tema.paleta().texto()
                        : Tema.mezclar(Tema.paleta().texto(), Tema.paleta().textoSuave(), 0.35f);
                g2.setColor(conAlfa(texto, textoVisible));
                FontMetrics fm = g2.getFontMetrics();
                g2.drawString(it.titulo(), MARGEN + 30, area.y + (area.height - fm.getHeight()) / 2 + fm.getAscent());
            }

            Actividad a = actividades.get(i);
            if (a != Actividad.LIBRE) {
                Color punto = (a == Actividad.GRABANDO) ? Tema.paleta().peligro() : Tema.paleta().exito();
                // Desplegada: a la derecha; plegada: en la esquina de abajo del icono (arriba va el de grabar)
                float cx = (float) Animacion.entre(getWidth() - 16, MARGEN + 17, pliegue);
                float cy = (float) Animacion.entre(area.y + area.height / 2f, area.y + area.height - 9, pliegue);
                float halo = 7 + (float) (pulso * 3);
                g2.setColor(conAlfa(punto, 0.28f * (float) (1 - pulso * 0.6)));
                g2.fill(new Ellipse2D.Float(cx - halo, cy - halo, halo * 2, halo * 2));
                g2.setColor(punto);
                g2.fill(new Ellipse2D.Float(cx - 4, cy - 4, 8, 8));
            }
        }
        g2.dispose();
    }

    /** Fase del latido de los puntos de "en marcha" (0..1); la mueve VentanaPrincipal. */
    private double pulso;

    public void setPulso(double fase) {
        this.pulso = fase;
        if (actividades.stream().anyMatch(x -> x != Actividad.LIBRE)) repaint();
    }

    private static Color conAlfa(Color c, float alfa) {
        int a = Math.round(Math.max(0, Math.min(1, alfa)) * 255);
        return new Color(c.getRed(), c.getGreen(), c.getBlue(), a);
    }

    private static String espaciado(String texto) {
        return texto.toUpperCase(java.util.Locale.ROOT);
    }

    /** Iconos de 18×18 dibujados con trazos, para que se vean bien en cualquier escala y tema. */
    static void dibujarIcono(Graphics2D g, Icono icono, int x, int y, Color color) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.translate(x, y);
        g2.setColor(color);
        g2.setStroke(new BasicStroke(1.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        switch (icono) {
            case CURSOR -> {
                Path2D p = new Path2D.Float();
                p.moveTo(4, 2); p.lineTo(4, 15); p.lineTo(7.5, 11.5); p.lineTo(10, 16.5);
                p.lineTo(12, 15.5); p.lineTo(9.5, 10.5); p.lineTo(14, 10.5); p.closePath();
                g2.draw(p);
            }
            case TECLADO -> teclado(g2);
            case MOUSE -> {
                g2.draw(new RoundRectangle2D.Float(4.5f, 1.5f, 9, 15, 9, 9));
                g2.drawLine(9, 2, 9, 7);
                g2.drawLine(5, 7, 13, 7);
                grabar(g2);
            }
            case GRABAR_TECLADO -> {
                teclado(g2);
                grabar(g2);
            }
            case GRABAR_TODO -> {
                g2.draw(new RoundRectangle2D.Float(1.5f, 4, 7, 11, 7, 7));
                g2.draw(new RoundRectangle2D.Float(10.5f, 7, 6, 8, 2, 2));
                grabar(g2);
            }
            case RUTINA -> {
                for (int i = 0; i < 3; i++) {
                    int fy = 4 + i * 5;
                    g2.fill(new Ellipse2D.Float(2, fy - 1.5f, 3, 3));
                    g2.drawLine(8, fy, 16, fy);
                }
            }
            case ANTI_AFK -> {
                g2.draw(new Ellipse2D.Float(2, 2, 14, 14));
                g2.drawLine(9, 5, 9, 9);
                g2.drawLine(9, 9, 12, 11);
            }
            case OPCIONES -> {
                for (int i = 0; i < 8; i++) {
                    double a = Math.PI / 4 * i;
                    g2.drawLine((int) Math.round(9 + Math.cos(a) * 5.5), (int) Math.round(9 + Math.sin(a) * 5.5),
                            (int) Math.round(9 + Math.cos(a) * 8), (int) Math.round(9 + Math.sin(a) * 8));
                }
                g2.draw(new Ellipse2D.Float(4, 4, 10, 10));
                g2.draw(new Ellipse2D.Float(7, 7, 4, 4));
            }
        }
        g2.dispose();
    }

    private static void teclado(Graphics2D g2) {
        g2.draw(new RoundRectangle2D.Float(1.5f, 4.5f, 15, 10, 3, 3));
        for (int i = 0; i < 4; i++) g2.fillRect(4 + i * 3, 7, 1, 1);
        g2.drawLine(6, 11, 12, 11);
    }

    private static void grabar(Graphics2D g2) {
        g2.setColor(Tema.paleta().peligro());
        g2.fill(new Ellipse2D.Float(13, 0, 5, 5));
    }

    // ---- Accesibilidad ----

    @Override
    public AccessibleContext getAccessibleContext() {
        if (accessibleContext == null) {
            accessibleContext = new AccessibleJComponent() {
                @Override public AccessibleRole getAccessibleRole() { return AccessibleRole.PAGE_TAB_LIST; }
            };
            accessibleContext.setAccessibleName("Secciones");
        }
        return accessibleContext;
    }
}
