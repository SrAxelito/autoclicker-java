package autoclicker.ui;

import autoclicker.persistencia.PerfilRepository;
import autoclicker.persistencia.PreferenciasRepository;
import autoclicker.persistencia.RutinaRepository;
import autoclicker.persistencia.UltimaGrabacionRepository;
import autoclicker.servicio.AtajoService;
import autoclicker.servicio.ClickerService;
import autoclicker.servicio.RutinaService;
import autoclicker.servicio.TecleadorService;
import autoclicker.ui.componentes.BotonEngranaje;
import autoclicker.ui.componentes.ControlSegmentado;
import autoclicker.ui.componentes.Etiqueta;
import autoclicker.ui.componentes.Logo;
import autoclicker.ui.componentes.PanelFondo;
import autoclicker.ui.tema.Tema;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.ArrayList;
import java.util.List;

/**
 * Ventana principal: encabezado, pestañas para cambiar de modo y el
 * contenido del modo elegido.
 */
// Hereda Serializable de Swing, pero nunca se serializa: el aviso "serial" no aplica.
@SuppressWarnings("serial")
public final class VentanaPrincipal extends JFrame {

    private static final int ANCHO_MINIMO = 550;
    /** Lo más baja que se puede dejar la ventana: caben el encabezado, el pie y un poco de las opciones. */
    private static final int ALTO_MINIMO = 440;
    private static final String CLAVE_PARADA = "atajo.emergencia";

    private final List<ModoPanel> modos;
    private final AtajoService atajos;
    private final PreferenciasRepository preferencias;

    private final ControlSegmentado<ModoPanel> pestanas;
    private final CardLayout tarjetas = new CardLayout();
    private final JPanel contenido = new JPanel(tarjetas);
    private final BotonEngranaje opcionesBtn = new BotonEngranaje();
    private final JLabel logo = new JLabel();
    /** La pestaña que se está viendo. */
    private ModoPanel visible;
    /** Pausas del modo AFK (pausar al volver, solo con el juego al frente). */
    private final AjustesAfk afk;
    /** Atajo que detiene todo, esté visible la pestaña que esté. */
    private final AtajoConfigurable paradaEmergencia;
    /** null si el sistema no tiene bandeja. */
    private IconoBandeja bandeja;

    /**
     * @param grabaciones una pestaña de grabación por cada elemento, en ese orden,
     *                    después de la pestaña del autoteclado
     * @param rutinas  el que corre las rutinas hechas a mano
     * @param antiAfk  el que corre el gesto anti-AFK (aparte, para que ambos puedan ir a la vez)
     */
    public VentanaPrincipal(AtajoService atajos, PreferenciasRepository preferencias,
                            ClickerService clicker, TecleadorService tecleador, List<ModoGrabacion> grabaciones,
                            RutinaService rutinas, RutinaService antiAfk) {
        super("AutoClicker");
        this.atajos = atajos;
        this.preferencias = preferencias;

        // Antes que las pestañas, para que ninguna pueda tomar su misma tecla
        this.paradaEmergencia = new AtajoConfigurable(CLAVE_PARADA, AtajoService.CTRL_ALT_S,
                this::pararTodo, atajos, preferencias, true);

        this.afk = new AjustesAfk(atajos, preferencias);
        clicker.setCondiciones(afk.condiciones());
        tecleador.setCondiciones(afk.condiciones());
        rutinas.setCondiciones(afk.condiciones());
        antiAfk.setCondiciones(afk.condiciones());

        List<ModoPanel> pestanasDeModos = new ArrayList<>();
        pestanasDeModos.add(new PanelAutoclicker(clicker, atajos, preferencias));
        pestanasDeModos.add(new PanelAutoteclado(tecleador, atajos, preferencias));
        UltimaGrabacionRepository memoria = UltimaGrabacionRepository.predeterminado();
        for (ModoGrabacion grabacion : grabaciones) {
            pestanasDeModos.add(new PanelMacro(grabacion, atajos, preferencias, memoria));
        }
        pestanasDeModos.add(new PanelRutinas(rutinas, RutinaRepository.predeterminado(), atajos, preferencias));
        pestanasDeModos.add(new PanelAntiAfk(antiAfk, atajos, preferencias));
        this.modos = List.copyOf(pestanasDeModos);

        String[] titulos = modos.stream().map(ModoPanel::titulo).toArray(String[]::new);
        pestanas = new ControlSegmentado<>(modos.toArray(new ModoPanel[0]), titulos);
        pestanas.setAnchosProporcionales(true);
        pestanas.alCambiar(this::mostrarModo);

        contenido.setOpaque(false);
        for (ModoPanel modo : modos) {
            contenido.add(modo.vista(), modo.titulo());
            modo.setAlCambiarOcupado(this::actualizarBloqueo);
        }

        construirInterfaz();
        mostrarModo(modos.get(0));
        opcionesBtn.addActionListener(e -> abrirOpciones());

        actualizarColoresDelTema();
        Tema.alCambiar(this::actualizarColoresDelTema);

        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setAlwaysOnTop(true);
        setResizable(true);
        ajustarALaPantalla();
        setLocationRelativeTo(null);
        bandeja = IconoBandeja.instalar(this, preferencias);
        if (bandeja != null) {
            // El texto de la bandeja sigue al estado (que cambia con cada clic) una vez por segundo
            new Timer(1000, e -> actualizarBandeja()).start();
        }

        addWindowListener(new WindowAdapter() {
            @Override public void windowOpened(WindowEvent e) {
                getContentPane().requestFocusInWindow();
                avisarSiFallaLaEscucha();
            }
            @Override public void windowClosing(WindowEvent e) {
                modos.forEach(ModoPanel::detenerTodo);
                guardarParametros();
                atajos.cerrar();
            }
        });
    }

    /**
     * Da a la ventana el tamaño que pide su contenido, sin pasarse del espacio
     * libre de la pantalla (el que deja la barra de tareas). Si la pantalla es
     * más baja que el contenido, las opciones de cada pestaña se desplazan.
     */
    private void ajustarALaPantalla() {
        pack();
        Rectangle pantalla = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        int ancho = Math.min(Math.max(getWidth(), ANCHO_MINIMO), pantalla.width);
        int alto = Math.min(getHeight(), pantalla.height);
        setSize(ancho, alto);
        setMinimumSize(new Dimension(ancho, Math.min(alto, ALTO_MINIMO)));
    }

    /** Guardar es un extra: si falla, la ventana se cierra igual. */
    private void guardarParametros() {
        for (ModoPanel modo : modos) {
            try {
                modo.guardarParametros();
            } catch (RuntimeException ignored) {
                // La próxima vez esa pestaña abrirá con lo último que sí se guardó.
            }
        }
    }

    // ---- Modos ----

    private void mostrarModo(ModoPanel modo) {
        if (atajos.estaCapturando()) atajos.cancelarCaptura();
        tarjetas.show(contenido, modo.titulo());
        visible = modo;
        actualizarAtajos();
    }

    /**
     * Responden los atajos de la pestaña visible y los de las que están en
     * marcha (para poder detenerlas desde otra pestaña). Si comparten tecla
     * (F6 en Autoclicker y Autoteclado), gana la que está en marcha.
     */
    private void actualizarAtajos() {
        List<String> claves = new ArrayList<>();
        for (ModoPanel m : modos) {
            if (m.estaOcupado()) claves.addAll(m.clavesAtajo());
        }
        if (visible != null) claves.addAll(visible.clavesAtajo());
        atajos.activarSolo(claves);
    }

    /** Si la escucha global no arrancó, explica por qué y qué hacer (un solo aviso al abrir). */
    private void avisarSiFallaLaEscucha() {
        atajos.fallo().ifPresent(fallo -> SwingUtilities.invokeLater(() -> {
            String html = "<html><body style='width: 340px'><b>" + escaparHtml(fallo.resumen()) + "</b><br><br>"
                    + escaparHtml(fallo.ayuda()).replace("\n", "<br>") + "</body></html>";
            JOptionPane.showMessageDialog(this, html,
                    "Atajos globales no disponibles", JOptionPane.WARNING_MESSAGE);
        }));
    }

    private static String escaparHtml(String texto) {
        return texto.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    /** Mientras un modo está trabajando no se puede cambiar de pestaña ni abrir opciones. */
    private void actualizarBloqueo() {
        // Varias cosas a la vez: las pestañas siguen activas aunque una esté trabajando
        boolean ocupado = modos.stream().anyMatch(ModoPanel::estaOcupado);
        opcionesBtn.setEnabled(!ocupado);
        actualizarAtajos();
        actualizarBandeja();
    }

    /** El icono de la bandeja muestra si hay algo en marcha y qué dice su estado. */
    private void actualizarBandeja() {
        if (bandeja == null) return;
        List<ModoPanel> enMarcha = modos.stream().filter(ModoPanel::estaOcupado).toList();
        if (enMarcha.isEmpty()) {
            bandeja.actualizarEstado(IconoBandeja.Actividad.LIBRE, null);
            return;
        }
        boolean grabando = enMarcha.stream().anyMatch(ModoPanel::estaGrabando);
        String detalle = (enMarcha.size() == 1)
                ? enMarcha.get(0).titulo() + ": " + enMarcha.get(0).textoEstado()
                : enMarcha.size() + " en marcha: " + String.join(", ", enMarcha.stream().map(ModoPanel::titulo).toList());
        bandeja.actualizarEstado(grabando ? IconoBandeja.Actividad.GRABANDO : IconoBandeja.Actividad.ACTIVO, detalle);
    }

    private void abrirOpciones() {
        if (atajos.estaCapturando()) atajos.cancelarCaptura();
        GestorPerfiles perfiles = new GestorPerfiles(this, preferencias, PerfilRepository.predeterminado(), () -> {
            pararTodo();
            guardarParametros();
        });
        new DialogoOpciones(this, preferencias, paradaEmergencia.selector(), afk, perfiles).setVisible(true);
    }

    /** Muestra la ventana al frente (también si estaba en la bandeja). La usa una segunda instancia. */
    public void traerAlFrente() {
        setVisible(true);
        setExtendedState(getExtendedState() & ~Frame.ICONIFIED);
        toFront();
        requestFocus();
    }

    /** Parada de emergencia: detiene lo que esté en marcha en cualquier pestaña. */
    private void pararTodo() {
        if (atajos.estaCapturando()) atajos.cancelarCaptura();
        modos.forEach(ModoPanel::detenerTodo);
    }

    // ---- Construcción de la interfaz ----

    private void construirInterfaz() {
        // Arriba va lo que no cambia de alto; el modo elegido se queda con el resto,
        // así que es el único que cede cuando la ventana se achica.
        JPanel arriba = new JPanel(new LayoutPila());
        arriba.setOpaque(false);
        Diseno.Pila pila = new Diseno.Pila(arriba);
        pila.agregar(encabezado(), 0);
        pila.agregar(pestanas, 18);

        PanelFondo raiz = new PanelFondo(new BorderLayout(0, 18));
        raiz.setBorder(new EmptyBorder(22, 22, 22, 22));
        raiz.setFocusable(true); // recibe el foco al abrir, así ningún campo aparece seleccionado
        raiz.add(arriba, BorderLayout.NORTH);
        raiz.add(contenido, BorderLayout.CENTER);

        setContentPane(raiz);
    }

    private JComponent encabezado() {
        Etiqueta titulo = new Etiqueta("AutoClicker", Etiqueta.Rol.TEXTO, Tema.fuente(Font.BOLD, 22f));
        Etiqueta subtitulo = new Etiqueta("Automatiza clics, movimientos y teclas",
                Etiqueta.Rol.SUAVE, Tema.fuente(Font.PLAIN, 13f));

        JPanel textos = new JPanel(new GridLayout(2, 1, 0, 2));
        textos.setOpaque(false);
        textos.add(titulo);
        textos.add(subtitulo);

        JPanel esquina = new JPanel(new BorderLayout());
        esquina.setOpaque(false);
        esquina.add(opcionesBtn, BorderLayout.NORTH);

        JPanel panel = new JPanel(new BorderLayout(14, 0));
        panel.setOpaque(false);
        panel.add(logo, BorderLayout.WEST);
        panel.add(textos, BorderLayout.CENTER);
        panel.add(esquina, BorderLayout.EAST);
        return panel;
    }

    /** El logo es una imagen, así que se vuelve a dibujar con el acento del tema nuevo. */
    private void actualizarColoresDelTema() {
        logo.setIcon(new ImageIcon(Logo.crear(44)));
        setIconImages(Logo.iconosVentana());
        if (bandeja != null) bandeja.actualizarImagen();
        repaint();
    }
}