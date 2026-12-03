package autoclicker.ui;

import autoclicker.persistencia.PerfilRepository;
import autoclicker.persistencia.PreferenciasRepository;
import autoclicker.persistencia.RutinaRepository;
import autoclicker.persistencia.UltimaGrabacionRepository;
import autoclicker.servicio.AtajoService;
import autoclicker.servicio.ClickerService;
import autoclicker.servicio.RutinaService;
import autoclicker.servicio.TecleadorService;
import autoclicker.RegistroErrores;
import autoclicker.ui.componentes.Animacion;
import autoclicker.ui.componentes.BarraLateral;
import autoclicker.ui.componentes.BotonIcono;
import autoclicker.ui.componentes.PanelFundido;
import autoclicker.ui.componentes.Etiqueta;
import autoclicker.ui.componentes.Logo;
import autoclicker.ui.componentes.PanelFondo;
import autoclicker.ui.tema.Tema;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.ArrayList;
import java.util.List;

/**
 * Ventana principal: a la izquierda la barra con las secciones (cada modo y
 * Opciones), y a la derecha el título y el contenido de la elegida.
 */
// Hereda Serializable de Swing, pero nunca se serializa: el aviso "serial" no aplica.
@SuppressWarnings("serial")
public final class VentanaPrincipal extends JFrame {

    /** Lo más angosta: la barra plegada y el contenido en una columna. */
    private static final int ANCHO_MINIMO = 640;
    /** Por debajo de este ancho la barra se pliega sola. */
    private static final int ANCHO_PARA_PLEGAR = 900;
    private static final String CLAVE_PLEGADA = "barra.plegada";
    private static final String TARJETA_OPCIONES = "opciones";
    /** Lo más baja que se puede dejar la ventana: caben el encabezado, el pie y un poco de las opciones. */
    private static final int ALTO_MINIMO = 440;
    private static final String CLAVE_PARADA = "atajo.emergencia";

    private final List<ModoPanel> modos;
    private final AtajoService atajos;
    private final PreferenciasRepository preferencias;

    private final BarraLateral barra;
    private final Etiqueta tituloSeccion = new Etiqueta("", Etiqueta.Rol.TEXTO, Tema.fuente(Font.BOLD, 20f));
    private final Etiqueta descripcionSeccion = new Etiqueta("", Etiqueta.Rol.SUAVE, Tema.fuente(Font.PLAIN, 13f));
    /** Notificaciones del sistema y Discord al terminar. */
    private final Avisos avisos;
    /** Iniciar o detener a una hora, y suspender o apagar después. */
    private final Programador programador;
    /** Qué estaba en marcha la última vez, para notar lo que acaba de terminar. */
    private boolean[] ocupadosAntes;
    /** Título y contenido de la sección; aparecen con un fundido al cambiar. */
    private final PanelFundido principal = new PanelFundido(new BorderLayout(0, 18));
    private final BotonIcono plegarBtn = new BotonIcono("Mostrar u ocultar la barra (Ctrl+B)");
    private final JPanel marca = new JPanel(new BorderLayout(10, 0));
    private final JPanel textosMarca = new JPanel(new GridLayout(2, 1, 0, 0));
    /** Si la barra se plegó sola por ser angosta la ventana (y no porque la plegó el usuario). */
    private boolean plegadaPorAncho;
    /** Aparece al minimizar con algo en marcha (si está activado en Opciones). */
    private MiniPanel miniPanel;
    private final CardLayout tarjetas = new CardLayout();
    private final JPanel contenido = new JPanel(tarjetas);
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
        java.util.function.IntConsumer variacion = v -> {
            clicker.setVariacion(v);
            tecleador.setVariacion(v);
            rutinas.setVariacion(v);
            antiAfk.setVariacion(v);
        };
        variacion.accept(preferencias.cargarVariacion());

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

        List<BarraLateral.Item> items = new ArrayList<>();
        for (ModoPanel modo : modos) items.add(Secciones.itemDe(modo.titulo()));
        items.add(Secciones.OPCIONES);
        barra = new BarraLateral(items);
        barra.setAlElegir(this::mostrarSeccion);

        contenido.setOpaque(false);
        for (ModoPanel modo : modos) {
            contenido.add(modo.vista(), modo.titulo());
            modo.setAlCambiarOcupado(this::actualizarBloqueo);
        }
        GestorPerfiles perfiles = new GestorPerfiles(this, preferencias, PerfilRepository.predeterminado(), () -> {
            pararTodo();
            guardarParametros();
        });
        avisos = new Avisos(preferencias, () -> bandeja);
        programador = new Programador(preferencias, modos, this::pararTodo, avisos, this);
        ocupadosAntes = new boolean[modos.size()];
        AjustesSistema sistema = new AjustesSistema(preferencias, avisos);
        contenido.add(new PanelOpciones(preferencias, paradaEmergencia.selector(), afk, perfiles, variacion,
                avisos.controles(this), programador.controles(), sistema.controles()), TARJETA_OPCIONES);

        construirInterfaz();
        atajosDeTeclado();
        mostrarSeccion(0);
        if (preferencias.cargarBooleano(CLAVE_PLEGADA, false)) plegarBarra(true, false);
        addComponentListener(new java.awt.event.ComponentAdapter() {
            @Override public void componentResized(java.awt.event.ComponentEvent e) { plegarSegunAncho(); }
        });
        // Los puntos de "en marcha" laten (solo mientras hay algo en marcha)
        Timer latido = new Timer(40, e -> {
            if (modos.stream().anyMatch(ModoPanel::estaOcupado)) {
                double fase = (System.nanoTime() / 1e9 % 1.6) / 1.6;
                barra.setPulso(0.5 - 0.5 * Math.cos(fase * 2 * Math.PI));
            }
        });
        latido.start();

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
            bandeja.setAlDetenerTodo(this::pararTodo);
        }
        // Unos segundos después de abrir, para no demorar el arranque
        Timer actualizaciones = new Timer(5_000, e -> sistema.revisarAlAbrir());
        actualizaciones.setRepeats(false);
        actualizaciones.start();
        Timer horario = new Timer(15_000, e -> programador.revisar(java.time.LocalDateTime.now()));
        horario.setInitialDelay(2_000);
        horario.start();
        new Timer(500, e -> actualizarMiniPanel()).start();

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
        setMinimumSize(new Dimension(Math.min(ANCHO_MINIMO, pantalla.width), Math.min(alto, ALTO_MINIMO)));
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

    /** Muestra la sección {@code indice} de la barra (los modos y, al final, Opciones). */
    private void mostrarSeccion(int indice) {
        if (atajos.estaCapturando()) atajos.cancelarCaptura();
        BarraLateral.Item item = barra.items().get(indice);
        tituloSeccion.setText(item.titulo());
        descripcionSeccion.setText(Secciones.descripcion(item.titulo()));
        if (indice < modos.size()) {
            visible = modos.get(indice);
            tarjetas.show(contenido, visible.titulo());
        } else {
            visible = null;
            tarjetas.show(contenido, TARJETA_OPCIONES);
        }
        boolean cambia = barra.seleccionado() != indice || principal.getComponentCount() == 0;
        if (barra.seleccionado() != indice) barra.elegir(indice);
        actualizarAtajos();
        if (cambia) principal.aparecer();
    }

    /** Ctrl+1…9 cambia de sección; Ctrl+, abre Opciones. */
    private void atajosDeTeclado() {
        JRootPane r = getRootPane();
        int total = barra.items().size();
        for (int i = 0; i < Math.min(9, total); i++) {
            int indice = i;
            String nombre = "seccion" + i;
            r.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
                    .put(KeyStroke.getKeyStroke(KeyEvent.VK_1 + i, InputEvent.CTRL_DOWN_MASK), nombre);
            r.getActionMap().put(nombre, accion(() -> mostrarSeccion(indice)));
        }
        r.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
                .put(KeyStroke.getKeyStroke(KeyEvent.VK_COMMA, InputEvent.CTRL_DOWN_MASK), "opciones");
        r.getActionMap().put("opciones", accion(() -> mostrarSeccion(total - 1)));
        r.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
                .put(KeyStroke.getKeyStroke(KeyEvent.VK_B, InputEvent.CTRL_DOWN_MASK), "barra");
        r.getActionMap().put("barra", accion(this::alternarBarra));
    }

    private static Action accion(Runnable r) {
        return new AbstractAction() {
            @Override public void actionPerformed(java.awt.event.ActionEvent e) { r.run(); }
        };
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

    /** Marca en la barra lo que está en marcha y actualiza atajos, bandeja y mini panel. */
    private void actualizarBloqueo() {
        // Varias cosas a la vez: las pestañas siguen activas aunque una esté trabajando
        boolean algunoTerminoSolo = false;
        boolean algunoTermino = false;
        for (int i = 0; i < modos.size(); i++) {
            ModoPanel m = modos.get(i);
            boolean ocupado = m.estaOcupado();
            barra.setActividad(i, !ocupado ? BarraLateral.Actividad.LIBRE
                    : m.estaGrabando() ? BarraLateral.Actividad.GRABANDO : BarraLateral.Actividad.ACTIVA);
            if (ocupadosAntes != null && ocupadosAntes[i] && !ocupado) {
                algunoTermino = true;
                // Solo se avisa lo que terminó solo (repeticiones o límite de tiempo), no lo que detuvo el usuario
                if (m.textoEstado().startsWith("Terminado")) {
                    algunoTerminoSolo = true;
                    avisos.enviar(m.titulo(), m.textoEstado());
                }
            }
            if (ocupadosAntes != null) ocupadosAntes[i] = ocupado;
        }
        if (algunoTermino && algunoTerminoSolo && modos.stream().noneMatch(ModoPanel::estaOcupado)) {
            programador.alTerminarTodoSolo();
        }
        actualizarAtajos();
        actualizarMiniPanel();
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

    /**
     * El mini panel aparece si hay algo en marcha y la ventana está minimizada
     * o en la bandeja (y no se desactivó en Opciones).
     */
    private void actualizarMiniPanel() {
        List<ModoPanel> enMarcha = modos.stream().filter(ModoPanel::estaOcupado).toList();
        boolean minimizada = !isVisible() || (getExtendedState() & Frame.ICONIFIED) != 0;
        boolean mostrar = !enMarcha.isEmpty() && minimizada && preferencias.cargarMiniPanel();
        if (!mostrar) {
            if (miniPanel != null) miniPanel.setVisible(false);
            return;
        }
        if (miniPanel == null) miniPanel = new MiniPanel(preferencias, this::pararTodo, this::traerAlFrente);
        boolean grabando = enMarcha.stream().anyMatch(ModoPanel::estaGrabando);
        String titulo = (enMarcha.size() == 1) ? enMarcha.get(0).titulo()
                : String.join(" + ", enMarcha.stream().map(ModoPanel::titulo).toList());
        miniPanel.mostrar(titulo, enMarcha.get(0).textoEstado(),
                grabando ? BarraLateral.Actividad.GRABANDO : BarraLateral.Actividad.ACTIVA);
        if (!miniPanel.isVisible()) miniPanel.setVisible(true);
    }

    /** Muestra la ventana al frente (también si estaba en la bandeja). La usa una segunda instancia. */
    public void traerAlFrente() {
        setVisible(true);
        setExtendedState(getExtendedState() & ~Frame.ICONIFIED);
        if (miniPanel != null) miniPanel.setVisible(false);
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
        // Izquierda: logo, nombre y la barra de secciones
        Etiqueta nombre = new Etiqueta("AutoClicker", Etiqueta.Rol.TEXTO, Tema.fuente(Font.BOLD, 17f));
        Etiqueta version = new Etiqueta(textoVersion(), Etiqueta.Rol.SUAVE, Tema.fuente(Font.PLAIN, 11f));
        textosMarca.setOpaque(false);
        textosMarca.add(nombre);
        textosMarca.add(version);
        marca.setOpaque(false);
        marca.setBorder(new EmptyBorder(0, 2, 20, 0));
        plegarBtn.addActionListener(e -> alternarBarra());
        armarMarca(false);

        JPanel lateral = new PanelLateral();
        lateral.setLayout(new BorderLayout());
        lateral.setBorder(new EmptyBorder(22, 14, 18, 14));
        lateral.add(marca, BorderLayout.NORTH);
        lateral.add(barra, BorderLayout.CENTER);

        // Derecha: título de la sección y su contenido
        JPanel cabecera = new JPanel(new GridLayout(2, 1, 0, 2));
        cabecera.setOpaque(false);
        cabecera.add(tituloSeccion);
        cabecera.add(descripcionSeccion);

        principal.setLayout(new BorderLayout(0, 18));
        principal.setBorder(new EmptyBorder(24, 24, 22, 24));
        principal.add(cabecera, BorderLayout.NORTH);
        principal.add(contenido, BorderLayout.CENTER);

        PanelFondo raiz = new PanelFondo(new BorderLayout());
        raiz.setFocusable(true); // recibe el foco al abrir, así ningún campo aparece seleccionado
        raiz.add(lateral, BorderLayout.WEST);
        raiz.add(principal, BorderLayout.CENTER);

        setContentPane(raiz);
    }

    /** Desplegada: logo, nombre y el botón; plegada: solo el botón, donde estaba el logo. */
    private void armarMarca(boolean plegada) {
        marca.removeAll();
        if (plegada) {
            JPanel centro = new JPanel(new FlowLayout(FlowLayout.LEFT, 7, 3));
            centro.setOpaque(false);
            centro.add(plegarBtn);
            // Mismo alto que con el logo y el nombre, para que las secciones no salten al plegar
            int alto = Math.max(textosMarca.getPreferredSize().height, logo.getPreferredSize().height);
            centro.setPreferredSize(new Dimension(30, alto));
            marca.add(centro, BorderLayout.CENTER);
        } else {
            marca.add(logo, BorderLayout.WEST);
            marca.add(textosMarca, BorderLayout.CENTER);
            JPanel esquina = new JPanel(new BorderLayout());
            esquina.setOpaque(false);
            esquina.add(plegarBtn, BorderLayout.NORTH);
            marca.add(esquina, BorderLayout.EAST);
        }
        marca.revalidate();
        marca.repaint();
    }

    /** El usuario pliega o despliega la barra (botón o Ctrl+B): se recuerda. */
    private void alternarBarra() {
        plegadaPorAncho = false;
        plegarBarra(!barra.estaPlegada(), true);
        preferencias.guardarBooleano(CLAVE_PLEGADA, barra.estaPlegada());
    }

    private void plegarBarra(boolean plegar, boolean animar) {
        if (plegar) armarMarca(true);
        barra.setPlegada(plegar, animar);
        // Al desplegar, el nombre vuelve cuando ya hay espacio para él
        if (!plegar) {
            Timer volver = new Timer(animar && Animacion.activas() ? Animacion.LENTA : 0, e -> {
                if (!barra.estaPlegada()) armarMarca(false);
            });
            volver.setRepeats(false);
            volver.start();
        }
    }

    /** Con la ventana angosta la barra se pliega sola, y se despliega al volver a ensancharla. */
    private void plegarSegunAncho() {
        int ancho = getContentPane().getWidth();
        if (ancho <= 0) return;
        if (ancho < ANCHO_PARA_PLEGAR && !barra.estaPlegada()) {
            plegadaPorAncho = true;
            plegarBarra(true, true);
        } else if (ancho >= ANCHO_PARA_PLEGAR + 40 && plegadaPorAncho && barra.estaPlegada()) {
            plegadaPorAncho = false;
            plegarBarra(false, true);
        }
    }

    private static String textoVersion() {
        String v = RegistroErrores.version();
        return v.equals("desarrollo") ? "versión de desarrollo" : "versión " + v;
    }

    /** Fondo de la barra lateral: un poco distinto del contenido, con una línea a la derecha. */
    private static final class PanelLateral extends JPanel {
        PanelLateral() {
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics g) {
            g.setColor(Tema.mezclar(Tema.paleta().fondo(), Tema.paleta().tarjeta(), 0.55f));
            g.fillRect(0, 0, getWidth(), getHeight());
            g.setColor(Tema.paleta().borde());
            g.fillRect(getWidth() - 1, 0, 1, getHeight());
        }
    }

    /** El logo es una imagen, así que se vuelve a dibujar con el acento del tema nuevo. */
    private void actualizarColoresDelTema() {
        logo.setIcon(new ImageIcon(Logo.crear(36)));
        setIconImages(Logo.iconosVentana());
        if (bandeja != null) bandeja.actualizarImagen();
        repaint();
    }
}