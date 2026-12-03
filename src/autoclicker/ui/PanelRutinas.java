package autoclicker.ui;

import autoclicker.modelo.Atajo;
import autoclicker.modelo.BotonMouse;
import autoclicker.modelo.Paso;
import autoclicker.modelo.Posicion;
import autoclicker.modelo.Rutina;
import autoclicker.persistencia.PreferenciasRepository;
import autoclicker.persistencia.RutinaRepository;
import autoclicker.servicio.AtajoService;
import autoclicker.servicio.ConversorTeclas;
import autoclicker.servicio.EstadoListener;
import autoclicker.servicio.RutinaService;
import autoclicker.ui.componentes.BotonModerno;
import autoclicker.ui.componentes.CampoIntervalo;
import autoclicker.ui.componentes.CampoNumerico;
import autoclicker.ui.componentes.ControlSegmentado;
import autoclicker.ui.componentes.Etiqueta;
import autoclicker.ui.componentes.IndicadorEstado;
import autoclicker.ui.tema.Tema;

import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
import javax.swing.DefaultListModel;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.JScrollPane;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.MouseInfo;
import java.awt.PointerInfo;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Pestaña "Rutinas": secuencias de pasos hechas a mano (clic, pulsar o
 * mantener una tecla, esperar, mover el mouse), que se guardan con nombre y
 * se repiten. Cada cambio se guarda solo.
 */
// Hereda Serializable de Swing, pero nunca se serializa: el aviso "serial" no aplica.
@SuppressWarnings("serial")
final class PanelRutinas extends PanelModo implements EstadoListener {

    private static final String CLAVE_ATAJO = "rutinas.atajo";
    private static final String CLAVE_ULTIMA = "rutinas.ultima";
    private static final int SEGUNDOS_PARA_ELEGIR = 3;

    private final RutinaService servicio;
    private final RutinaRepository repositorio;
    private final AtajoService atajos;
    private final PreferenciasRepository preferencias;
    private final AtajoConfigurable atajo;

    private Rutina rutina;
    private final DefaultListModel<Paso> modeloPasos = new DefaultListModel<>();
    private final JList<Paso> listaPasos = new JList<>(modeloPasos);

    private final BotonModerno elegirBtn = new BotonModerno("", BotonModerno.Variante.SECUNDARIO);
    private final BotonModerno nuevaBtn = new BotonModerno("Nueva", BotonModerno.Variante.SECUNDARIO);
    private final BotonModerno borrarBtn = new BotonModerno("Borrar", BotonModerno.Variante.SECUNDARIO);
    private final List<BotonModerno> botonesPasos = new ArrayList<>();
    private final BotonModerno subirBtn = new BotonModerno("Subir", BotonModerno.Variante.SECUNDARIO);
    private final BotonModerno bajarBtn = new BotonModerno("Bajar", BotonModerno.Variante.SECUNDARIO);
    private final BotonModerno quitarBtn = new BotonModerno("Quitar", BotonModerno.Variante.SECUNDARIO);
    private final CampoNumerico repeticionesCampo = new CampoNumerico(0, 0, 1_000_000, 1, "veces");
    private final CampoNumerico esperaCampo = new CampoNumerico(3, 0, 60, 1, "s");
    private final Etiqueta resumen = new Etiqueta("", Etiqueta.Rol.SUAVE, Tema.fuente(Font.PLAIN, 12f));

    private final BotonModerno iniciarBtn = new BotonModerno("Iniciar", BotonModerno.Variante.PRIMARIO);
    private final BotonModerno detenerBtn = new BotonModerno("Detener", BotonModerno.Variante.PELIGRO);
    private final Timer relojProgreso = new Timer(200, e -> mostrarProgreso());
    /** Si se está tomando un punto con la cuenta regresiva, para no hacer otra cosa a la vez. */
    private boolean eligiendoPunto;

    PanelRutinas(RutinaService servicio, RutinaRepository repositorio, AtajoService atajos,
                 PreferenciasRepository preferencias) {
        this.servicio = servicio;
        this.repositorio = repositorio;
        this.atajos = atajos;
        this.preferencias = preferencias;
        this.atajo = new AtajoConfigurable(CLAVE_ATAJO, AtajoService.F6, this::alternar, atajos, preferencias);
        atajo.setAlCambiar(this::mostrarAtajo);

        PlantillasRutinas.crearSiNoHay(repositorio);
        String ultima = preferencias.cargarTexto(CLAVE_ULTIMA).orElse(null);
        List<Rutina> todas = repositorio.listar();
        rutina = todas.stream().filter(r -> r.nombre().equals(ultima)).findFirst()
                .orElse(todas.isEmpty() ? new Rutina("Mi rutina", List.of(), 0) : todas.get(0));

        listaPasos.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        listaPasos.setCellRenderer(new Renglon());
        listaPasos.setOpaque(false);
        listaPasos.addListSelectionListener(e -> actualizarControles());
        JScrollPane desplazable = new JScrollPane(listaPasos);
        desplazable.setPreferredSize(new Dimension(200, 170));
        desplazable.setBorder(BorderFactory.createEmptyBorder());
        desplazable.setOpaque(false);
        desplazable.getViewport().setOpaque(false);

        // Botones para agregar pasos
        agregarBoton("+ Clic", this::agregarClic);
        agregarBoton("+ Tecla", () -> capturarTecla(t -> agregar(new Paso.Tecla(t))));
        agregarBoton("+ Esperar", () -> pedirTiempo("Esperar", 1_000).ifPresent(ms -> agregar(new Paso.Esperar(ms))));
        agregarBoton("+ Mantener tecla", () -> capturarTecla(t -> pedirTiempo("Mantener " + t.nombre(), 2_000)
                .ifPresent(ms -> agregar(new Paso.MantenerTecla(t, ms)))));
        agregarBoton("+ Mantener clic", this::agregarMantenerClic);
        agregarBoton("+ Mover mouse", this::agregarMovimiento);
        agregarBoton("+ Esperar color", this::agregarEsperarColor);
        JPanel rejilla = new JPanel(new GridLayout(2, 3, 8, 8));
        rejilla.setOpaque(false);
        botonesPasos.subList(0, 6).forEach(rejilla::add);
        JPanel agregar = new JPanel(new BorderLayout(0, 8));
        agregar.setOpaque(false);
        agregar.add(rejilla, BorderLayout.CENTER);
        agregar.add(botonesPasos.get(6), BorderLayout.SOUTH);

        JPanel ordenar = new JPanel(new GridLayout(1, 3, 8, 0));
        ordenar.setOpaque(false);
        ordenar.add(subirBtn);
        ordenar.add(bajarBtn);
        ordenar.add(quitarBtn);
        subirBtn.addActionListener(e -> mover(-1));
        bajarBtn.addActionListener(e -> mover(1));
        quitarBtn.addActionListener(e -> quitar());

        JPanel pasos = new JPanel(new BorderLayout(0, 8));
        pasos.setOpaque(false);
        JPanel arriba = new JPanel(new BorderLayout(0, 4));
        arriba.setOpaque(false);
        arriba.add(desplazable, BorderLayout.CENTER);
        arriba.add(resumen, BorderLayout.SOUTH);
        pasos.add(arriba, BorderLayout.NORTH);
        pasos.add(ordenar, BorderLayout.CENTER);
        pasos.add(agregar, BorderLayout.SOUTH);

        JPanel filaRutina = new JPanel(new BorderLayout(8, 0));
        filaRutina.setOpaque(false);
        JPanel gestion = new JPanel(new GridLayout(1, 2, 8, 0));
        gestion.setOpaque(false);
        gestion.add(nuevaBtn);
        gestion.add(borrarBtn);
        filaRutina.add(elegirBtn, BorderLayout.CENTER);
        filaRutina.add(gestion, BorderLayout.EAST);
        elegirBtn.setFlechaMenu(true);
        elegirBtn.setToolTipText("Elegir otra rutina");
        elegirBtn.addActionListener(e -> mostrarListaDeRutinas());
        nuevaBtn.addActionListener(e -> nueva());
        borrarBtn.addActionListener(e -> borrar());

        repeticionesCampo.setAlCambiar(() -> guardar(rutina.conRepeticiones(repeticionesCampo.getValor())));

        Diseno.Pila opciones = pilaDeOpciones();
        opciones.agregar(Diseno.tarjeta("Rutina", filaRutina, "Se guarda sola con cada cambio"), 0);
        opciones.agregar(Diseno.tarjeta("Pasos", pasos, null), 12);
        opciones.agregar(Diseno.dosColumnas(
                Diseno.tarjeta("Repeticiones", repeticionesCampo, "0 = repetir hasta detener"),
                Diseno.tarjeta("Espera inicial", esperaCampo, null)), 12);
        opciones.agregar(Diseno.tarjeta("Atajo para iniciar / detener", atajo.selector(), null), 12);

        Diseno.Pila pie = pilaDelPie();
        pie.agregar(estado, 28);
        pie.agregar(Diseno.dosColumnas(iniciarBtn, detenerBtn), 12);
        iniciarBtn.addActionListener(e -> iniciar());
        detenerBtn.addActionListener(e -> servicio.detener());
        servicio.setListener(this);

        mostrarRutina();
        mostrarAtajo();
        estado.setEstado("Elige o arma una rutina", IndicadorEstado.Tono.INACTIVO);
    }

    // ---- ModoPanel ----

    @Override public String titulo() { return "Rutinas"; }
    @Override public List<String> clavesAtajo() { return List.of(atajo.clave()); }
    @Override public boolean estaOcupado() { return servicio.estaCorriendo(); }
    @Override public void detenerTodo() { servicio.detener(); }

    @Override
    public boolean sePuedeProgramar() {
        return true;
    }

    @Override
    public void iniciarProgramado() {
        if (!estaOcupado()) iniciar();
    }

    @Override
    public void guardarParametros() {
        preferencias.guardarTexto(CLAVE_ULTIMA, rutina.nombre());
    }

    // ---- Rutina actual ----

    private void mostrarRutina() {
        modeloPasos.clear();
        rutina.pasos().forEach(modeloPasos::addElement);
        elegirBtn.setText(rutina.nombre());
        repeticionesCampo.setValor(rutina.repeticiones());
        actualizarControles();
    }

    private void guardar(Rutina nueva) {
        rutina = nueva;
        try {
            repositorio.guardar(nueva);
            preferencias.guardarTexto(CLAVE_ULTIMA, nueva.nombre());
        } catch (IOException e) {
            estado.setEstado("No se pudo guardar la rutina: " + e.getMessage(), IndicadorEstado.Tono.INACTIVO);
        }
        actualizarControles();
    }

    private List<Paso> pasosActuales() {
        List<Paso> pasos = new ArrayList<>();
        for (int i = 0; i < modeloPasos.size(); i++) pasos.add(modeloPasos.get(i));
        return pasos;
    }

    private void agregar(Paso paso) {
        if (modeloPasos.size() >= Rutina.MAXIMO_PASOS) return;
        int donde = (listaPasos.getSelectedIndex() >= 0) ? listaPasos.getSelectedIndex() + 1 : modeloPasos.size();
        modeloPasos.add(donde, paso);
        listaPasos.setSelectedIndex(donde);
        guardar(rutina.conPasos(pasosActuales()));
    }

    private void mover(int sentido) {
        int i = listaPasos.getSelectedIndex();
        int j = i + sentido;
        if (i < 0 || j < 0 || j >= modeloPasos.size()) return;
        Paso p = modeloPasos.remove(i);
        modeloPasos.add(j, p);
        listaPasos.setSelectedIndex(j);
        guardar(rutina.conPasos(pasosActuales()));
    }

    private void quitar() {
        int i = listaPasos.getSelectedIndex();
        if (i < 0) return;
        modeloPasos.remove(i);
        if (!modeloPasos.isEmpty()) listaPasos.setSelectedIndex(Math.min(i, modeloPasos.size() - 1));
        guardar(rutina.conPasos(pasosActuales()));
    }

    private void mostrarListaDeRutinas() {
        JPopupMenu menu = new JPopupMenu();
        for (Rutina r : repositorio.listar()) {
            JMenuItem opcion = new JMenuItem(r.nombre() + "  (" + r.pasos().size() + " pasos)");
            opcion.addActionListener(e -> {
                rutina = r;
                preferencias.guardarTexto(CLAVE_ULTIMA, r.nombre());
                mostrarRutina();
            });
            menu.add(opcion);
        }
        if (menu.getComponentCount() == 0) menu.add(new JMenuItem("(No hay rutinas guardadas)"));
        menu.show(elegirBtn, 0, elegirBtn.getHeight());
    }

    private void nueva() {
        String nombre = JOptionPane.showInputDialog(this, "Nombre de la rutina nueva:", "Nueva rutina",
                JOptionPane.PLAIN_MESSAGE);
        if (nombre == null || nombre.isBlank()) return;
        if (repositorio.cargar(nombre.trim()).isPresent()) {
            JOptionPane.showMessageDialog(this, "Ya hay una rutina con ese nombre.", "Nueva rutina",
                    JOptionPane.WARNING_MESSAGE);
            return;
        }
        guardar(new Rutina(nombre.trim(), List.of(), 0));
        mostrarRutina();
    }

    private void borrar() {
        int r = JOptionPane.showConfirmDialog(this, "¿Borrar la rutina \"" + rutina.nombre() + "\"?",
                "Borrar rutina", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (r != JOptionPane.YES_OPTION) return;
        try {
            repositorio.borrar(rutina.nombre());
        } catch (IOException e) {
            estado.setEstado("No se pudo borrar: " + e.getMessage(), IndicadorEstado.Tono.INACTIVO);
            return;
        }
        List<Rutina> quedan = repositorio.listar();
        rutina = quedan.isEmpty() ? new Rutina("Mi rutina", List.of(), 0) : quedan.get(0);
        mostrarRutina();
    }

    // ---- Agregar pasos ----

    private void agregarBoton(String texto, Runnable accion) {
        BotonModerno b = new BotonModerno(texto, BotonModerno.Variante.SECUNDARIO);
        b.addActionListener(e -> accion.run());
        botonesPasos.add(b);
    }

    private void capturarTecla(Consumer<Atajo> alCapturar) {
        if (atajos.estaCapturando()) atajos.cancelarCaptura();
        estado.setEstado("Pulsa la tecla del paso (Esc para cancelar)…", IndicadorEstado.Tono.GRABANDO);
        atajos.capturarSoloTeclas(tecla -> {
            estado.setEstado("Elige o arma una rutina", IndicadorEstado.Tono.INACTIVO);
            if (tecla == null) return;
            if (!ConversorTeclas.esConvertible(tecla.codigo())) {
                estado.setEstado("Esa tecla no se puede pulsar desde el programa", IndicadorEstado.Tono.INACTIVO);
                return;
            }
            alCapturar.accept(tecla);
        });
    }

    /** Pide un tiempo con un campo de ms / s / min. */
    private java.util.Optional<Long> pedirTiempo(String titulo, long inicial) {
        CampoIntervalo campo = new CampoIntervalo(inicial, 1);
        campo.setMilisegundos(inicial, null);
        int r = JOptionPane.showConfirmDialog(this, conEtiqueta("Duración:", campo), titulo,
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        return (r == JOptionPane.OK_OPTION) ? java.util.Optional.of(campo.getMilisegundos()) : java.util.Optional.empty();
    }

    private void agregarClic() {
        ControlSegmentado<BotonMouse> boton = new ControlSegmentado<>(BotonMouse.values());
        ControlSegmentado<Boolean> doble = new ControlSegmentado<>(new Boolean[]{false, true}, new String[]{"Simple", "Doble"});
        ControlSegmentado<Boolean> enPunto = new ControlSegmentado<>(new Boolean[]{false, true},
                new String[]{"Donde esté el cursor", "En un punto"});
        JPanel panel = new JPanel(new GridLayout(0, 1, 0, 8));
        panel.add(boton);
        panel.add(doble);
        panel.add(enPunto);
        int r = JOptionPane.showConfirmDialog(this, panel, "Paso: clic", JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE);
        if (r != JOptionPane.OK_OPTION) return;
        BotonMouse b = boton.getSeleccion();
        boolean d = Boolean.TRUE.equals(doble.getSeleccion());
        if (Boolean.TRUE.equals(enPunto.getSeleccion())) {
            tomarPunto(p -> agregar(new Paso.Clic(b, p, d)));
        } else {
            agregar(new Paso.Clic(b, null, d));
        }
    }

    private void agregarMantenerClic() {
        ControlSegmentado<BotonMouse> boton = new ControlSegmentado<>(BotonMouse.values());
        int r = JOptionPane.showConfirmDialog(this, conEtiqueta("Botón:", boton), "Paso: mantener clic",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (r != JOptionPane.OK_OPTION) return;
        BotonMouse b = boton.getSeleccion();
        pedirTiempo("Mantener clic", 2_000)
                .ifPresent(ms -> agregar(new Paso.MantenerClic(b, ms)));
    }

    private void agregarMovimiento() {
        ControlSegmentado<Integer> tipo = new ControlSegmentado<>(new Integer[]{0, 1, 2, 3, 4},
                new String[]{"Derecha", "Izquierda", "Arriba", "Abajo", "A un punto"});
        CampoNumerico pixeles = new CampoNumerico(40, 1, 5_000, 10, "px");
        JPanel panel = new JPanel(new GridLayout(0, 1, 0, 8));
        panel.add(tipo);
        panel.add(conEtiqueta("Cuánto (si no es a un punto):", pixeles));
        int r = JOptionPane.showConfirmDialog(this, panel, "Paso: mover el mouse", JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE);
        if (r != JOptionPane.OK_OPTION) return;
        int n = pixeles.getValor();
        switch (tipo.getSeleccion()) {
            case 0 -> agregar(new Paso.MoverMouse(n, 0, true));
            case 1 -> agregar(new Paso.MoverMouse(-n, 0, true));
            case 2 -> agregar(new Paso.MoverMouse(0, -n, true));
            case 3 -> agregar(new Paso.MoverMouse(0, n, true));
            default -> tomarPunto(p -> agregar(new Paso.MoverMouse(p.x(), p.y(), false)));
        }
    }

    /**
     * Esperar color: se toma un punto con la cuenta regresiva, se lee su color
     * en ese momento y se elige si esperar a que aparezca o a que cambie.
     */
    private void agregarEsperarColor() {
        tomarPunto(p -> {
            int rgb = leerColor(p);
            if (rgb < 0) {
                estado.setEstado("No se pudo leer el color de la pantalla", IndicadorEstado.Tono.INACTIVO);
                return;
            }
            JLabel muestra = new JLabel(String.format(java.util.Locale.ROOT, "  #%06X en X: %d, Y: %d", rgb, p.x(), p.y()));
            muestra.setIcon(new MuestraColor(rgb));
            ControlSegmentado<Boolean> cambie = new ControlSegmentado<>(new Boolean[]{false, true},
                    new String[]{"Que aparezca este color", "Que cambie"});
            CampoNumerico tolerancia = new CampoNumerico(20, 0, Paso.EsperarColor.TOLERANCIA_MAXIMA, 5, "");
            CampoNumerico maximo = new CampoNumerico(30, 0, 3_600, 5, "s");
            JPanel panel = new JPanel(new GridLayout(0, 1, 0, 8));
            panel.add(muestra);
            panel.add(cambie);
            panel.add(conEtiqueta("Tolerancia (0 = exacto; sube si la luz del juego cambia):", tolerancia));
            panel.add(conEtiqueta("Máximo a esperar (0 = sin límite; después sigue igual):", maximo));
            int r = JOptionPane.showConfirmDialog(this, panel, "Paso: esperar color", JOptionPane.OK_CANCEL_OPTION,
                    JOptionPane.PLAIN_MESSAGE);
            if (r != JOptionPane.OK_OPTION) return;
            agregar(new Paso.EsperarColor(p.x(), p.y(), rgb, tolerancia.getValor(),
                    Boolean.TRUE.equals(cambie.getSeleccion()), maximo.getValor() * 1_000L));
        });
    }

    private static int leerColor(Posicion p) {
        try {
            return new java.awt.Robot().getPixelColor(p.x(), p.y()).getRGB() & 0xFFFFFF;
        } catch (java.awt.AWTException | RuntimeException e) {
            return -1;
        }
    }

    /** Cuadrito con el color elegido, para el diálogo. */
    private record MuestraColor(int rgb) implements javax.swing.Icon {
        @Override public int getIconWidth() { return 18; }
        @Override public int getIconHeight() { return 18; }
        @Override public void paintIcon(Component c, java.awt.Graphics g, int x, int y) {
            g.setColor(new java.awt.Color(rgb));
            g.fillRect(x, y, 18, 18);
            g.setColor(java.awt.Color.GRAY);
            g.drawRect(x, y, 17, 17);
        }
    }

    /** Cuenta regresiva de 3 s y toma la posición del mouse (igual que los puntos fijos). */
    private void tomarPunto(Consumer<Posicion> alTomar) {
        eligiendoPunto = true;
        actualizarControles();
        int[] segundos = {SEGUNDOS_PARA_ELEGIR};
        estado.setEstado("Lleva el mouse al punto… " + segundos[0], IndicadorEstado.Tono.GRABANDO);
        Timer cuenta = new Timer(1000, null);
        cuenta.addActionListener(e -> {
            segundos[0]--;
            if (segundos[0] > 0) {
                estado.setEstado("Lleva el mouse al punto… " + segundos[0], IndicadorEstado.Tono.GRABANDO);
                return;
            }
            cuenta.stop();
            eligiendoPunto = false;
            estado.setEstado("Elige o arma una rutina", IndicadorEstado.Tono.INACTIVO);
            try {
                PointerInfo info = MouseInfo.getPointerInfo();
                if (info != null) alTomar.accept(new Posicion(info.getLocation().x, info.getLocation().y));
            } catch (RuntimeException ignorada) {
                // sin pantalla: no se agrega
            }
            actualizarControles();
        });
        cuenta.start();
    }

    private static JComponent conEtiqueta(String texto, JComponent campo) {
        JPanel p = new JPanel(new BorderLayout(0, 6));
        p.add(new JLabel(texto), BorderLayout.NORTH);
        p.add(campo, BorderLayout.CENTER);
        return p;
    }

    // ---- Ejecutar ----

    private void iniciar() {
        if (atajos.estaCapturando()) atajos.cancelarCaptura();
        if (rutina.pasos().isEmpty()) {
            estado.setEstado("Agrega al menos un paso", IndicadorEstado.Tono.INACTIVO);
            return;
        }
        if (!servicio.iniciar(rutina, esperaCampo.getValor())) return;
        relojProgreso.start();
        actualizarControles();
    }

    private void alternar() {
        if (servicio.estaCorriendo()) servicio.detener();
        else iniciar();
    }

    private void mostrarProgreso() {
        int paso = servicio.pasoActual();
        if (!servicio.estaCorriendo() || paso < 0) return;
        listaPasos.setSelectedIndex(paso);
        int total = rutina.pasos().size();
        if (!rutina.esInfinita()) {
            estado.setProgreso((servicio.vueltasHechas() + (double) paso / total) / rutina.repeticiones());
        }
    }

    private void mostrarAtajo() {
        if (atajos.estaDisponible()) {
            iniciarBtn.setTextos("Iniciar  ·  " + atajo.nombre(), "Iniciar");
            detenerBtn.setTextos("Detener  ·  " + atajo.nombre(), "Detener");
        }
    }

    @Override
    public void alCambiarEstado(String mensaje) {
        SwingUtilities.invokeLater(() -> estado.setEstado(mensaje, IndicadorEstado.Tono.ACTIVO));
    }

    @Override
    public void alTerminar(String mensajeFinal) {
        SwingUtilities.invokeLater(() -> {
            if (servicio.estaCorriendo()) return;
            relojProgreso.stop();
            estado.setEstado(mensajeFinal, IndicadorEstado.Tono.INACTIVO);
            actualizarControles();
        });
    }

    private void actualizarControles() {
        boolean libre = !servicio.estaCorriendo() && !eligiendoPunto;
        boolean haySeleccion = listaPasos.getSelectedIndex() >= 0;
        iniciarBtn.setEnabled(libre && !rutina.pasos().isEmpty());
        detenerBtn.setEnabled(servicio.estaCorriendo());
        elegirBtn.setEnabled(libre);
        nuevaBtn.setEnabled(libre);
        borrarBtn.setEnabled(libre);
        botonesPasos.forEach(b -> b.setEnabled(libre && modeloPasos.size() < Rutina.MAXIMO_PASOS));
        subirBtn.setEnabled(libre && haySeleccion && listaPasos.getSelectedIndex() > 0);
        bajarBtn.setEnabled(libre && haySeleccion && listaPasos.getSelectedIndex() < modeloPasos.size() - 1);
        quitarBtn.setEnabled(libre && haySeleccion);
        listaPasos.setEnabled(libre);
        repeticionesCampo.setEnabled(libre);
        esperaCampo.setEnabled(libre);
        atajo.setEnabled(libre);
        long ms = rutina.duracionAproximadaMs();
        resumen.setText(rutina.pasos().size() + " pasos · una vuelta dura unos " + ProgresoSesion.tiempo(ms));
        avisarCambioDeOcupado();
    }

    /** Cómo se ve cada paso en la lista: "3.  Pulsar E", con los colores del tema. */
    private static final class Renglon extends DefaultListCellRenderer {
        @Override
        public Component getListCellRendererComponent(JList<?> lista, Object valor, int indice,
                                                      boolean seleccionado, boolean foco) {
            JLabel l = (JLabel) super.getListCellRendererComponent(lista, valor, indice, seleccionado, false);
            l.setText((indice + 1) + ".  " + ((Paso) valor).descripcion());
            l.setFont(Tema.fuente(seleccionado ? Font.BOLD : Font.PLAIN, 13f));
            l.setBorder(BorderFactory.createEmptyBorder(5, 10, 5, 10));
            l.setOpaque(seleccionado);
            l.setBackground(Tema.mezclar(Tema.paleta().tarjeta(), Tema.paleta().acento(), 0.15f));
            l.setForeground(lista.isEnabled() ? Tema.paleta().texto() : Tema.paleta().textoDeshabilitado());
            return l;
        }
    }
}
