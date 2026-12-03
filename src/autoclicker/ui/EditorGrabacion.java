package autoclicker.ui;

import autoclicker.modelo.EdicionGrabacion;
import autoclicker.modelo.EdicionGrabacion.Fila;
import autoclicker.modelo.EventoMacro;
import autoclicker.modelo.Grabacion;
import autoclicker.ui.componentes.BotonModerno;
import autoclicker.ui.componentes.CampoNumerico;
import autoclicker.ui.componentes.Etiqueta;
import autoclicker.ui.componentes.PanelFondo;
import autoclicker.ui.tema.Tema;

import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
import javax.swing.DefaultListModel;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.KeyStroke;
import javax.swing.ListSelectionModel;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.Window;
import java.awt.event.KeyEvent;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.Optional;

/**
 * Editor de una grabación: ver cada acción con su momento, quitar trozos,
 * quedarse con un trozo, acortar las pausas largas y quitar los movimientos
 * del mouse. Los cambios se pueden deshacer y solo se aplican al guardar.
 */
// Hereda Serializable de Swing, pero nunca se serializa: el aviso "serial" no aplica.
@SuppressWarnings("serial")
final class EditorGrabacion extends JDialog {

    private Grabacion actual;
    private final Deque<Grabacion> historial = new ArrayDeque<>();
    private boolean guardado;

    private final DefaultListModel<Fila> modelo = new DefaultListModel<>();
    private final JList<Fila> lista = new JList<>(modelo);
    private final Etiqueta resumen = new Etiqueta("", Etiqueta.Rol.SUAVE, Tema.fuente(Font.PLAIN, 13f));
    private final BotonModerno quitarBtn = boton("Quitar selección");
    private final BotonModerno quedarseBtn = boton("Quedarse con la selección");
    private final BotonModerno deshacerBtn = boton("Deshacer");
    private final BotonModerno acortarBtn = boton("Acortar pausas");
    private final BotonModerno sinMovimientosBtn = boton("Quitar movimientos del mouse");
    private final CampoNumerico maximoPausa = new CampoNumerico(2, 0, 600, 1, "s");

    private EditorGrabacion(Window duenio, String titulo, Grabacion grabacion) {
        super(duenio, "Editar grabación · " + titulo, ModalityType.APPLICATION_MODAL);
        this.actual = grabacion;

        lista.setSelectionMode(ListSelectionModel.SINGLE_INTERVAL_SELECTION);
        lista.setCellRenderer(new Renglon());
        lista.addListSelectionListener(e -> actualizarBotones());
        JScrollPane desplazable = new JScrollPane(lista);
        desplazable.setPreferredSize(new Dimension(560, 360));
        desplazable.setBorder(BorderFactory.createLineBorder(Tema.paleta().borde()));

        quitarBtn.addActionListener(e -> conSeleccion((d, h) -> cambiar(EdicionGrabacion.quitar(actual, d, h))));
        quedarseBtn.addActionListener(e -> conSeleccion((d, h) -> cambiar(EdicionGrabacion.quedarse(actual, d, h))));
        deshacerBtn.addActionListener(e -> deshacer());
        acortarBtn.addActionListener(e -> cambiar(EdicionGrabacion.acortarPausas(actual, maximoPausa.getValor() * 1_000L)));
        sinMovimientosBtn.addActionListener(e -> cambiar(EdicionGrabacion.sinMovimientos(actual)));

        JPanel seleccion = new JPanel(new GridLayout(1, 3, 8, 0));
        seleccion.setOpaque(false);
        seleccion.add(quitarBtn);
        seleccion.add(quedarseBtn);
        seleccion.add(deshacerBtn);

        JPanel pausas = new JPanel(new BorderLayout(8, 0));
        pausas.setOpaque(false);
        pausas.add(new Etiqueta("Pausas de más de", Etiqueta.Rol.SUAVE, Tema.fuente(Font.PLAIN, 13f)), BorderLayout.WEST);
        pausas.add(maximoPausa, BorderLayout.CENTER);
        pausas.add(acortarBtn, BorderLayout.EAST);
        JPanel todo = new JPanel(new GridLayout(1, 2, 8, 0));
        todo.setOpaque(false);
        todo.add(pausas);
        todo.add(sinMovimientosBtn);

        BotonModerno guardar = new BotonModerno("Usar la grabación editada", BotonModerno.Variante.PRIMARIO);
        BotonModerno cancelar = new BotonModerno("Cancelar", BotonModerno.Variante.SECUNDARIO);
        guardar.addActionListener(e -> {
            guardado = true;
            dispose();
        });
        cancelar.addActionListener(e -> dispose());
        JPanel pie = new JPanel(new GridLayout(1, 2, 10, 0));
        pie.setOpaque(false);
        pie.add(cancelar);
        pie.add(guardar);

        JPanel controles = new JPanel(new GridLayout(0, 1, 0, 8));
        controles.setOpaque(false);
        controles.add(seleccion);
        controles.add(todo);

        JPanel centro = new JPanel(new BorderLayout(0, 10));
        centro.setOpaque(false);
        centro.add(resumen, BorderLayout.NORTH);
        centro.add(desplazable, BorderLayout.CENTER);
        centro.add(controles, BorderLayout.SOUTH);

        PanelFondo raiz = new PanelFondo(new BorderLayout(0, 16));
        raiz.setBorder(new EmptyBorder(18, 20, 18, 20));
        raiz.add(centro, BorderLayout.CENTER);
        raiz.add(pie, BorderLayout.SOUTH);
        setContentPane(raiz);

        getRootPane().registerKeyboardAction(e -> dispose(),
                KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), JComponent.WHEN_IN_FOCUSED_WINDOW);
        getRootPane().registerKeyboardAction(e -> quitarBtn.doClick(),
                KeyStroke.getKeyStroke(KeyEvent.VK_DELETE, 0), JComponent.WHEN_IN_FOCUSED_WINDOW);
        getRootPane().registerKeyboardAction(e -> deshacer(),
                KeyStroke.getKeyStroke(KeyEvent.VK_Z, java.awt.event.InputEvent.CTRL_DOWN_MASK),
                JComponent.WHEN_IN_FOCUSED_WINDOW);

        mostrar();
        pack();
        setLocationRelativeTo(duenio);
    }

    /** Abre el editor y devuelve la grabación editada, o vacío si se canceló o no cambió. */
    static Optional<Grabacion> editar(Component duenio, String titulo, Grabacion grabacion) {
        Window ventana = (duenio instanceof Window w) ? w : javax.swing.SwingUtilities.getWindowAncestor(duenio);
        EditorGrabacion editor = new EditorGrabacion(ventana, titulo, grabacion);
        editor.setVisible(true);
        return (editor.guardado && editor.actual != grabacion && !editor.actual.estaVacia())
                ? Optional.of(editor.actual) : Optional.empty();
    }

    private interface Rango {
        void con(int desde, int hasta);
    }

    /** Lo hace con los eventos de las filas elegidas. */
    private void conSeleccion(Rango accion) {
        int primera = lista.getMinSelectionIndex();
        int ultima = lista.getMaxSelectionIndex();
        if (primera < 0) return;
        accion.con(modelo.get(primera).desde(), modelo.get(ultima).hasta());
    }

    private void cambiar(Grabacion nueva) {
        if (nueva.equals(actual)) return;
        historial.push(actual);
        actual = nueva;
        mostrar();
    }

    private void deshacer() {
        if (historial.isEmpty()) return;
        actual = historial.pop();
        mostrar();
    }

    private void mostrar() {
        modelo.clear();
        List<Fila> filas = EdicionGrabacion.filas(actual);
        filas.forEach(modelo::addElement);
        resumen.setText(actual.cantidadAcciones() + " acciones · dura " + EdicionGrabacion.tiempo(actual.duracionMs())
                + "   ·   Elige filas (clic y Mayús+clic) para quitarlas o quedarte solo con ellas");
        actualizarBotones();
    }

    private void actualizarBotones() {
        boolean hay = lista.getMinSelectionIndex() >= 0;
        quitarBtn.setEnabled(hay && !todoSeleccionado());
        quedarseBtn.setEnabled(hay);
        deshacerBtn.setEnabled(!historial.isEmpty());
        sinMovimientosBtn.setEnabled(actual.eventos().stream().anyMatch(e -> e instanceof EventoMacro.MovimientoMouse));
    }

    private boolean todoSeleccionado() {
        return lista.getMinSelectionIndex() == 0 && lista.getMaxSelectionIndex() == modelo.size() - 1;
    }

    private static BotonModerno boton(String texto) {
        BotonModerno b = new BotonModerno(texto, BotonModerno.Variante.SECUNDARIO);
        b.setFont(Tema.fuente(Font.BOLD, 13f));
        b.setBorder(BorderFactory.createEmptyBorder(9, 12, 9, 12));
        return b;
    }

    /** "0,52 s    Presionar clic izquierdo en X: 10, Y: 20". */
    private static final class Renglon extends DefaultListCellRenderer {
        @Override
        public Component getListCellRendererComponent(JList<?> l, Object valor, int i, boolean sel, boolean foco) {
            JLabel c = (JLabel) super.getListCellRendererComponent(l, valor, i, sel, false);
            Fila f = (Fila) valor;
            c.setText("<html><span style='color:" + gris() + "'>" + EdicionGrabacion.tiempo(f.tiempoMs())
                    + "</span>&nbsp;&nbsp;&nbsp;" + f.texto() + "</html>");
            c.setFont(Tema.fuente(Font.PLAIN, 13f));
            c.setBorder(new EmptyBorder(4, 8, 4, 8));
            return c;
        }

        private static String gris() {
            java.awt.Color g = Tema.paleta().textoSuave();
            return String.format("#%02x%02x%02x", g.getRed(), g.getGreen(), g.getBlue());
        }
    }
}
