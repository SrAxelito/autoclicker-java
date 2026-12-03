package autoclicker.ui;

import autoclicker.modelo.Atajo;
import autoclicker.modelo.EdicionGrabacion;
import autoclicker.modelo.Grabacion;
import autoclicker.modelo.Velocidad;
import autoclicker.persistencia.GrabacionRepository;
import autoclicker.persistencia.PreferenciasRepository;
import autoclicker.persistencia.UltimaGrabacionRepository;
import autoclicker.servicio.AtajoService;
import autoclicker.servicio.ConversorTeclas;
import autoclicker.servicio.EstadoListener;
import autoclicker.servicio.GrabadoraService;
import autoclicker.servicio.ReproductorService;
import autoclicker.ui.componentes.BotonModerno;
import autoclicker.ui.componentes.CampoNumerico;
import autoclicker.ui.componentes.ControlSegmentado;
import autoclicker.ui.componentes.Etiqueta;
import autoclicker.ui.componentes.IndicadorEstado;
import autoclicker.ui.tema.Tema;

import javax.swing.JFileChooser;
import javax.swing.JPanel;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.BorderLayout;
import java.awt.Font;
import java.io.File;
import java.io.IOException;
import java.time.Instant;
import java.time.ZonedDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/**
 * Pestaña de grabación: graba lo que hace el usuario y lo reproduce
 * las veces indicadas. Es la misma clase para "Mouse", "Teclado" y
 * "Mouse + Teclado"; lo que cambia entre ellas viene en el {@link ModoGrabacion}.
 * Las repeticiones se guardan al reproducir y al cerrar la ventana. La
 * última grabación de cada pestaña se recuerda sola entre ejecuciones
 * ({@link UltimaGrabacionRepository}), y además se puede guardar y cargar
 * en archivos JSON.
 */
// Hereda Serializable de Swing, pero nunca se serializa: el aviso "serial" no aplica.
@SuppressWarnings("serial")
final class PanelMacro extends PanelModo implements EstadoListener {

    private static final int REFRESCO_GRABACION_MS = 200;
    private static final String SIN_GRABACION = "Todavía no hay nada grabado";

    private final String clave;
    private final String titulo;
    private final GrabadoraService grabadora;
    private final ReproductorService reproductor;
    private final AtajoService atajos;
    private final PreferenciasRepository preferencias;
    private final String claveRepeticiones;
    private final AtajoConfigurable atajoGrabar;
    private final AtajoConfigurable atajoReproducir;
    private final UltimaGrabacionRepository memoria;
    private final BotonModerno cargarBtn = new BotonModerno("Cargar", BotonModerno.Variante.SECUNDARIO);
    private final BotonModerno guardarBtn = new BotonModerno("Guardar", BotonModerno.Variante.SECUNDARIO);
    private final BotonModerno editarBtn = new BotonModerno("Editar…", BotonModerno.Variante.SECUNDARIO);

    private Grabacion grabacion = Grabacion.VACIA;
    /** De qué archivo se cargó la grabación actual (null si se grabó) y cuándo. */
    private String archivoDeOrigen;
    private Instant fechaGrabacion;

    private final Etiqueta resumen = new Etiqueta(SIN_GRABACION,
            Etiqueta.Rol.TEXTO, Tema.fuente(Font.BOLD, 15f));
    private final Etiqueta detalle = new Etiqueta(" ", Etiqueta.Rol.SUAVE, Tema.fuente(Font.PLAIN, 12f));
    // El valor con el que nace el campo es el predeterminado de la primera vez
    private final CampoNumerico repeticionesCampo = new CampoNumerico(1, 0, 1_000_000, 1, "veces");
    private final ControlSegmentado<Velocidad> velocidadControl = new ControlSegmentado<>(
            Velocidad.values(),
            Arrays.stream(Velocidad.values()).map(Velocidad::etiqueta).toArray(String[]::new));
    private final BotonModerno grabarBtn = new BotonModerno("Grabar", BotonModerno.Variante.PELIGRO);
    private final BotonModerno reproducirBtn = new BotonModerno("Reproducir", BotonModerno.Variante.PRIMARIO);
    private final Timer relojGrabacion = new Timer(REFRESCO_GRABACION_MS, e -> mostrarProgresoGrabacion());
    private final Timer relojReproduccion = new Timer(REFRESCO_GRABACION_MS, e -> mostrarProgresoReproduccion());
    /** Repeticiones y velocidad de la reproducción en marcha, para el texto del progreso. */
    private int repeticionesEnCurso;
    private Velocidad velocidadEnCurso = Velocidad.NORMAL;

    PanelMacro(ModoGrabacion modo, AtajoService atajos, PreferenciasRepository preferencias,
               UltimaGrabacionRepository memoria) {
        this.clave = modo.clave();
        this.memoria = memoria;
        this.titulo = modo.titulo();
        this.grabadora = modo.grabadora();
        this.reproductor = modo.reproductor();
        this.atajos = atajos;
        this.preferencias = preferencias;
        this.claveRepeticiones = modo.claveRepeticiones();
        cargarBtn.addActionListener(e -> cargarDesdeArchivo());
        guardarBtn.addActionListener(e -> guardarEnArchivo());

        atajoGrabar = new AtajoConfigurable(modo.prefijoAtajos() + ".grabar", modo.atajoGrabar(),
                () -> alternarGrabacion(false), atajos, preferencias);
        atajoReproducir = new AtajoConfigurable(modo.prefijoAtajos() + ".reproducir", modo.atajoReproducir(),
                this::alternarReproduccion, atajos, preferencias);
        AtajoConfigurable.sonHermanos(atajoGrabar, atajoReproducir);
        atajoGrabar.setAlCambiar(this::actualizarControles);
        atajoReproducir.setAlCambiar(this::actualizarControles);

        repeticionesCampo.setValor(
                preferencias.cargarRepeticiones(claveRepeticiones, repeticionesCampo.getValor()));
        velocidadControl.setSeleccion(preferencias.cargarVelocidad(claveVelocidad()));

        atajos.agregarOyente(grabadora);
        reproductor.setListener(this);

        JPanel textosGrabacion = new JPanel(new BorderLayout(0, 4));
        textosGrabacion.setOpaque(false);
        textosGrabacion.add(resumen, BorderLayout.NORTH);
        textosGrabacion.add(detalle, BorderLayout.CENTER);

        Diseno.Pila opciones = pilaDeOpciones();
        opciones.agregar(Diseno.tarjeta("Grabación", textosGrabacion, modo.descripcion()), 0);
        JPanel archivo = new JPanel(new java.awt.GridLayout(1, 3, 8, 0));
        archivo.setOpaque(false);
        archivo.add(cargarBtn);
        archivo.add(guardarBtn);
        archivo.add(editarBtn);
        editarBtn.addActionListener(e -> editar());
        opciones.agregar(Diseno.tarjeta("Archivo", archivo,
                "Carga, guarda o edita la grabación (quitar trozos, acortar pausas…)"), 12);
        opciones.agregar(Diseno.dosColumnas(
                Diseno.tarjeta("Repeticiones", repeticionesCampo, "0 = repetir hasta detener"),
                Diseno.tarjeta("Velocidad", velocidadControl, "Cambia solo las esperas")), 12);
        opciones.agregar(Diseno.dosColumnas(
                Diseno.tarjeta("Grabar / detener", atajoGrabar.selector(), null),
                Diseno.tarjeta("Reproducir / detener", atajoReproducir.selector(), null)), 12);

        Diseno.Pila pie = pilaDelPie();
        pie.agregar(estado, 28);
        pie.agregar(Diseno.dosColumnas(grabarBtn, reproducirBtn), 12);

        grabarBtn.addActionListener(e -> alternarGrabacion(true));
        reproducirBtn.addActionListener(e -> alternarReproduccion());
        estado.setEstado(atajos.estaDisponible()
                ? "Graba con " + atajoGrabar.nombre() + " y reproduce con " + atajoReproducir.nombre()
                : "Listo para grabar", IndicadorEstado.Tono.INACTIVO);
        recuperarUltimaGrabacion();
        actualizarControles();
    }

    // ---- ModoPanel ----

    @Override public String titulo() { return titulo; }
    @Override public List<String> clavesAtajo() { return List.of(atajoGrabar.clave(), atajoReproducir.clave()); }
    /** Los servicios son la única fuente de verdad: aquí no se guarda una copia del estado. */
    @Override public boolean estaOcupado() { return grabadora.estaGrabando() || reproductor.estaCorriendo(); }
    @Override public boolean estaGrabando() { return grabadora.estaGrabando(); }

    @Override
    public void detenerTodo() {
        if (grabadora.estaGrabando()) grabadora.detener(false);
        reproductor.detener();
    }

    @Override
    public void guardarParametros() {
        preferencias.guardarRepeticiones(claveRepeticiones, repeticionesCampo.getValor());
        preferencias.guardarVelocidad(claveVelocidad(), velocidadControl.getSeleccion());
    }

    private String claveVelocidad() {
        return "velocidad." + clave;
    }

    // ---- Grabar ----

    /**
     * @param desdeLaVentana true si se usó el botón: el clic sobre el botón
     *                       no debe quedar dentro de la grabación
     */
    private void alternarGrabacion(boolean desdeLaVentana) {
        if (reproductor.estaCorriendo()) return;
        if (atajos.estaCapturando()) atajos.cancelarCaptura();

        if (grabadora.estaGrabando()) {
            relojGrabacion.stop();
            Grabacion nueva = grabadora.detener(desdeLaVentana);
            // Detenida con el atajo: la tecla del atajo (y sus modificadores) no forman parte de lo grabado
            if (!desdeLaVentana && grabadora.tipo().incluyeTeclado()) {
                nueva = EdicionGrabacion.sinTeclasAlFinal(nueva, teclasDe(atajoGrabar.atajo()), 1_500);
            }
            if (nueva.estaVacia()) {
                // Se conserva la grabación anterior: grabar "nada" no debe borrarla
                estado.setEstado("No se grabó ninguna acción", IndicadorEstado.Tono.INACTIVO);
            } else {
                usarGrabacion(nueva, null, Instant.now());
                estado.setEstado("Grabación lista", IndicadorEstado.Tono.INACTIVO);
            }
        } else {
            grabadora.iniciar();
            relojGrabacion.start();
            mostrarProgresoGrabacion();
        }
        actualizarControles();
    }

    /** Los códigos de KeyEvent de un atajo de teclado: la tecla y sus modificadores. */
    static java.util.Set<Integer> teclasDe(Atajo atajo) {
        java.util.Set<Integer> codigos = new java.util.HashSet<>();
        if (atajo.tipo() != Atajo.Tipo.TECLA) return codigos;
        int tecla = ConversorTeclas.aCodigoJava(atajo.codigo());
        if (tecla != java.awt.event.KeyEvent.VK_UNDEFINED) codigos.add(tecla);
        if ((atajo.modificadores() & Atajo.CTRL) != 0) codigos.add(java.awt.event.KeyEvent.VK_CONTROL);
        if ((atajo.modificadores() & Atajo.SHIFT) != 0) codigos.add(java.awt.event.KeyEvent.VK_SHIFT);
        if ((atajo.modificadores() & Atajo.ALT) != 0) codigos.add(java.awt.event.KeyEvent.VK_ALT);
        if ((atajo.modificadores() & Atajo.META) != 0) {
            codigos.add(java.awt.event.KeyEvent.VK_WINDOWS);
            codigos.add(java.awt.event.KeyEvent.VK_META);
        }
        return codigos;
    }

    private void editar() {
        if (grabacion.estaVacia() || grabadora.estaGrabando() || reproductor.estaCorriendo()) return;
        EditorGrabacion.editar(this, titulo, grabacion).ifPresent(editada -> {
            usarGrabacion(editada, archivoDeOrigen, fechaGrabacion);
            estado.setEstado("Grabación editada", IndicadorEstado.Tono.INACTIVO);
            actualizarControles();
        });
    }

    private void mostrarProgresoGrabacion() {
        estado.setEstado("Grabando…  " + segundos(grabadora.milisegundosGrabados())
                + "  ·  " + grabadora.cantidadEventos() + " acciones", IndicadorEstado.Tono.GRABANDO);
    }

    /** Con un número fijo de repeticiones: barra de progreso y cuánto falta. */
    private void mostrarProgresoReproduccion() {
        if (!reproductor.estaCorriendo() || repeticionesEnCurso <= 0) return;
        long restante = reproductor.milisegundosRestantes();
        if (restante < 0) return;
        String sufijo = (velocidadEnCurso == Velocidad.NORMAL) ? "" : "  ·  " + velocidadEnCurso.etiqueta();
        int actual = Math.min(reproductor.repeticionActual(), repeticionesEnCurso);
        estado.setEstado("Reproduciendo… " + actual + " de " + repeticionesEnCurso + sufijo
                + "  ·  faltan " + ProgresoSesion.tiempo(restante), IndicadorEstado.Tono.ACTIVO);
        estado.setProgreso(reproductor.progreso());
    }

    // ---- Reproducir ----

    private void alternarReproduccion() {
        if (grabadora.estaGrabando()) return;
        if (reproductor.estaCorriendo()) {
            reproductor.detener();
            return;
        }
        if (grabacion.estaVacia()) return;
        if (atajos.estaCapturando()) atajos.cancelarCaptura();

        // Si no se inició no habrá aviso de final: la interfaz se deja como está.
        int repeticiones = repeticionesCampo.getValor();
        Velocidad velocidad = velocidadControl.getSeleccion();
        if (!reproductor.iniciar(grabacion, repeticiones, velocidad)) return;
        repeticionesEnCurso = repeticiones;
        velocidadEnCurso = velocidad;
        relojReproduccion.start();
        atajos.setTolerarModificadores(true);
        actualizarControles();
        // Se guarda aquí además de al cerrar, por si el programa no se cierra con la X.
        preferencias.guardarRepeticiones(claveRepeticiones, repeticiones);
        preferencias.guardarVelocidad(claveVelocidad(), velocidad);
    }

    // ---- EstadoListener (llegan desde el hilo de reproducción) ----

    @Override
    public void alCambiarEstado(String mensaje) {
        SwingUtilities.invokeLater(() -> estado.setEstado(mensaje, IndicadorEstado.Tono.ACTIVO));
    }

    @Override
    public void alTerminar(String mensajeFinal) {
        SwingUtilities.invokeLater(() -> {
            // Aviso atrasado de la reproducción anterior: ya se inició otra y la
            // interfaz la está mostrando, así que este final no debe desbloquear nada.
            if (reproductor.estaCorriendo()) return;
            relojReproduccion.stop();
            atajos.setTolerarModificadores(false);
            // Si en ese instante ya se empezó a grabar, el estado de grabación manda.
            if (!grabadora.estaGrabando()) {
                estado.setEstado(mensajeFinal, IndicadorEstado.Tono.INACTIVO);
            }
            actualizarControles();
        });
    }

    // ---- Estado de los controles ----

    private void actualizarControles() {
        boolean grabando = grabadora.estaGrabando();
        boolean reproduciendo = reproductor.estaCorriendo();
        boolean conAtajos = atajos.estaDisponible();
        String g = conAtajos ? "  ·  " + atajoGrabar.nombre() : "";
        String r = conAtajos ? "  ·  " + atajoReproducir.nombre() : "";

        grabarBtn.setTextos(grabando ? "Detener" + g : "Grabar" + g, grabando ? "Detener" : "Grabar");
        reproducirBtn.setTextos(reproduciendo ? "Detener" + r : "Reproducir" + r,
                reproduciendo ? "Detener" : "Reproducir");

        grabarBtn.setEnabled(!reproduciendo);
        reproducirBtn.setEnabled(!grabando && (reproduciendo || !grabacion.estaVacia()));

        boolean libre = !grabando && !reproduciendo;
        repeticionesCampo.setEnabled(libre);
        velocidadControl.setEnabled(libre);
        atajoGrabar.setEnabled(libre);
        atajoReproducir.setEnabled(libre);
        cargarBtn.setEnabled(libre);
        guardarBtn.setEnabled(libre && !grabacion.estaVacia());
        editarBtn.setEnabled(libre && !grabacion.estaVacia());
        avisarCambioDeOcupado();
    }

    // ---- Grabación actual, memoria y archivos ----

    /** Pone una grabación como la actual, la muestra y la recuerda para la próxima vez. */
    private void usarGrabacion(Grabacion nueva, String archivo, Instant fecha) {
        mostrarGrabacion(nueva, archivo, fecha);
        try {
            memoria.guardar(clave, nueva, archivo, fecha);
        } catch (IOException | RuntimeException ignorada) {
            // Recordarla es una comodidad: si no se puede, la grabación sigue en uso igual
        }
    }

    private void mostrarGrabacion(Grabacion nueva, String archivo, Instant fecha) {
        grabacion = nueva;
        archivoDeOrigen = archivo;
        fechaGrabacion = fecha;
        if (grabacion.estaVacia()) {
            resumen.setText(SIN_GRABACION);
            detalle.setText(" ");
        } else {
            resumen.setText(TextosGrabacion.resumen(grabacion, grabadora.tipo()));
            detalle.setText(TextosGrabacion.detalle(grabacion, archivoDeOrigen, fechaGrabacion, ZonedDateTime.now()));
        }
    }

    /** Al abrir el programa, vuelve a poner la última grabación de esta pestaña. */
    private void recuperarUltimaGrabacion() {
        memoria.cargar(clave).ifPresent(r -> {
            Grabacion propia = r.grabacion().soloDe(grabadora.tipo());
            if (!propia.estaVacia()) {
                mostrarGrabacion(propia, r.archivo(), r.fecha());
                estado.setEstado("Se recuperó la última grabación", IndicadorEstado.Tono.INACTIVO);
            }
        });
    }

    private JFileChooser selectorDeArchivos(String titulo) {
        JFileChooser chooser = new JFileChooser();
        preferencias.cargarUltimaCarpeta()
                .map(File::new)
                .filter(File::isDirectory)
                .ifPresent(chooser::setCurrentDirectory);
        chooser.setDialogTitle(titulo);
        chooser.setFileFilter(new FileNameExtensionFilter("Archivo de macro JSON (*.json)", "json"));
        chooser.setAcceptAllFileFilterUsed(true);
        return chooser;
    }

    private void recordarCarpeta(File archivo) {
        File carpeta = archivo.getAbsoluteFile().getParentFile();
        if (carpeta != null) preferencias.guardarUltimaCarpeta(carpeta.getPath());
    }

    private void cargarDesdeArchivo() {
        if (grabadora.estaGrabando() || reproductor.estaCorriendo()) return;
        JFileChooser chooser = selectorDeArchivos("Cargar grabación");
        if (chooser.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) return;

        File archivo = chooser.getSelectedFile();
        recordarCarpeta(archivo);
        Grabacion cargada;
        try {
            cargada = GrabacionRepository.cargar(archivo);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this,
                    "No se pudo cargar la grabación:\n" + ex.getMessage(),
                    "Error al cargar", JOptionPane.ERROR_MESSAGE);
            return;
        }
        if (cargada.estaVacia()) {
            JOptionPane.showMessageDialog(this,
                    "El archivo no contiene ninguna acción grabada.",
                    "Grabación vacía", JOptionPane.WARNING_MESSAGE);
            return;
        }
        // En "Mouse" o "Teclado" solo se usa la parte que corresponde a la pestaña
        Grabacion propia = cargada.soloDe(grabadora.tipo());
        if (propia.estaVacia()) {
            JOptionPane.showMessageDialog(this,
                    "El archivo no tiene acciones de " + titulo.toLowerCase(Locale.ROOT)
                            + ".\nPrueba a cargarlo en otra pestaña.",
                    "Nada que cargar aquí", JOptionPane.WARNING_MESSAGE);
            return;
        }
        usarGrabacion(propia, archivo.getName(), Instant.now());
        int omitidas = cargada.cantidadAcciones() - propia.cantidadAcciones();
        estado.setEstado(omitidas == 0
                ? "Grabación cargada (" + archivo.getName() + ")"
                : "Cargada solo la parte de " + titulo.toLowerCase(Locale.ROOT)
                        + " (se omitieron " + TextosGrabacion.plural(omitidas, "acción", "acciones") + ")",
                IndicadorEstado.Tono.INACTIVO);
        actualizarControles();
    }

    private void guardarEnArchivo() {
        if (grabacion.estaVacia() || grabadora.estaGrabando() || reproductor.estaCorriendo()) return;
        JFileChooser chooser = selectorDeArchivos("Guardar grabación");
        chooser.setSelectedFile(new File(chooser.getCurrentDirectory(), "grabacion-" + clave + ".json"));
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;

        File archivo = chooser.getSelectedFile();
        if (!archivo.getName().toLowerCase(Locale.ROOT).endsWith(".json")) {
            archivo = new File(archivo.getAbsoluteFile().getParentFile(), archivo.getName() + ".json");
        }
        if (archivo.exists()) {
            int respuesta = JOptionPane.showConfirmDialog(
                    this,
                    "El archivo '" + archivo.getName() + "' ya existe.\n¿Deseas reemplazarlo?",
                    "Confirmar sobrescritura",
                    JOptionPane.YES_NO_OPTION,
                    JOptionPane.WARNING_MESSAGE);
            if (respuesta != JOptionPane.YES_OPTION) return;
        }
        recordarCarpeta(archivo);
        try {
            GrabacionRepository.guardar(archivo, grabacion, grabadora.tipo());
            estado.setEstado("Grabación guardada (" + archivo.getName() + ")", IndicadorEstado.Tono.INACTIVO);
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(this,
                    "No se pudo guardar la grabación:\n" + ex.getMessage(),
                    "Error al guardar", JOptionPane.ERROR_MESSAGE);
        }
    }

    private static String segundos(long ms) {
        return TextosGrabacion.duracion(ms);
    }
}
