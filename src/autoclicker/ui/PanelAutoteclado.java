package autoclicker.ui;

import java.util.ArrayList;
import java.awt.GridLayout;
import java.awt.Font;
import java.awt.BorderLayout;
import javax.swing.JPanel;
import autoclicker.ui.tema.Tema;
import autoclicker.ui.componentes.ControlSegmentado;
import autoclicker.ui.componentes.Etiqueta;
import autoclicker.modelo.Atajo;
import autoclicker.modelo.ConfiguracionClics;
import autoclicker.modelo.ConfiguracionTecleo;
import autoclicker.persistencia.PreferenciasRepository;
import autoclicker.servicio.AtajoService;
import autoclicker.servicio.ConversorTeclas;
import autoclicker.servicio.EstadoListener;
import autoclicker.servicio.TecleadorService;
import autoclicker.ui.componentes.BotonModerno;
import autoclicker.ui.componentes.CampoIntervalo;
import autoclicker.ui.componentes.CampoNumerico;
import autoclicker.ui.componentes.IndicadorEstado;
import autoclicker.ui.componentes.SelectorAtajo;
import com.github.kwhat.jnativehook.keyboard.NativeKeyEvent;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import java.util.List;

/**
 * Pestaña del autoteclado: pulsaciones repetidas de una tecla o combinación.
 * Los parámetros se guardan al iniciar y al cerrar la ventana, y se
 * recuperan al abrir el programa.
 */
// Hereda Serializable de Swing, pero nunca se serializa: el aviso "serial" no aplica.
@SuppressWarnings("serial")
final class PanelAutoteclado extends PanelModo implements EstadoListener {

    private static final String CLAVE_ATAJO = "tecleo.atajo";
    private static final String CLAVE_UNIDAD = "tecleo.unidadIntervalo";
    private static final int REFRESCO_PROGRESO_MS = 100;
    private static final Atajo TECLA_PREDETERMINADA =
            new Atajo(Atajo.Tipo.TECLA, NativeKeyEvent.VC_SPACE, 0, "Espacio");

    private final TecleadorService servicio;
    private final AtajoService atajos;
    private final PreferenciasRepository preferencias;
    private final AtajoConfigurable atajo;

    private Atajo teclaActual = TECLA_PREDETERMINADA;
    private final SelectorAtajo selectorTecla = new SelectorAtajo();
    private final ControlSegmentado<ConfiguracionTecleo.Modo> modoControl = new ControlSegmentado<>(
            ConfiguracionTecleo.Modo.values(), new String[]{"Pulsar", "Mantener", "Alternar"});
    /** Al alternar, las teclas que van después de la principal. */
    private final List<Atajo> alternas = new ArrayList<>();
    private final Etiqueta alternasTexto = new Etiqueta("", Etiqueta.Rol.SUAVE, Tema.fuente(Font.PLAIN, 12f));
    private final BotonModerno agregarTeclaBtn = new BotonModerno("Agregar tecla", BotonModerno.Variante.SECUNDARIO);
    private final BotonModerno quitarTeclaBtn = new BotonModerno("Quitar", BotonModerno.Variante.SECUNDARIO);

    // Los valores con los que nacen los campos son los predeterminados de la primera vez
    private final CampoIntervalo intervaloCampo =
            new CampoIntervalo(100, ConfiguracionTecleo.INTERVALO_MINIMO_MS);
    private final CampoNumerico esperaCampo       = new CampoNumerico(3, 0, 60, 1, "s");
    private final CampoNumerico repeticionesCampo = new CampoNumerico(0, 0, 10_000_000, 1, "veces");
    private final CampoNumerico limiteCampo       =
            new CampoNumerico(0, 0, ConfiguracionClics.LIMITE_MAXIMO_MINUTOS, 1, "min");
    private final SelectorMonitor selectorMonitor = new SelectorMonitor();

    private final BotonModerno iniciarBtn = new BotonModerno("Iniciar", BotonModerno.Variante.PRIMARIO);
    private final BotonModerno detenerBtn = new BotonModerno("Detener", BotonModerno.Variante.PELIGRO);
    private final Timer relojProgreso = new Timer(REFRESCO_PROGRESO_MS, e -> mostrarProgreso());
    /** Configuración de la sesión en marcha (o de la última), para calcular el progreso. */
    private ConfiguracionTecleo sesion;

    PanelAutoteclado(TecleadorService servicio, AtajoService atajos, PreferenciasRepository preferencias) {
        this.servicio = servicio;
        this.atajos = atajos;
        this.preferencias = preferencias;
        this.atajo = new AtajoConfigurable(CLAVE_ATAJO, AtajoService.F6, this::alternar, atajos, preferencias);
        atajo.setAlCambiar(this::mostrarAtajo);

        selectorTecla.setDisponible(atajos.estaDisponible());
        selectorTecla.setNombre(teclaActual.nombre());
        selectorTecla.setAlActivar(this::alternarCapturaTecla);

        mostrarConfiguracion(preferencias.cargarConfiguracionTecleo(leerConfiguracionParaGuardar()));

        modoControl.alCambiar(m -> actualizarControles());
        agregarTeclaBtn.addActionListener(e -> capturarAlterna());
        quitarTeclaBtn.addActionListener(e -> {
            if (!alternas.isEmpty()) alternas.remove(alternas.size() - 1);
            actualizarControles();
        });

        JPanel botonesAlternas = new JPanel(new GridLayout(1, 2, 8, 0));
        botonesAlternas.setOpaque(false);
        botonesAlternas.add(agregarTeclaBtn);
        botonesAlternas.add(quitarTeclaBtn);
        JPanel filaAlternas = new JPanel(new BorderLayout(12, 0));
        filaAlternas.setOpaque(false);
        filaAlternas.add(alternasTexto, BorderLayout.CENTER);
        filaAlternas.add(botonesAlternas, BorderLayout.EAST);
        JPanel contenidoModo = new JPanel(new BorderLayout(0, 8));
        contenidoModo.setOpaque(false);
        contenidoModo.add(modoControl, BorderLayout.NORTH);
        contenidoModo.add(filaAlternas, BorderLayout.CENTER);

        Diseno.Pila opciones = pilaDeOpciones();
        opciones.agregar(Diseno.tarjeta("Tecla a pulsar", selectorTecla, "Acepta modificadores (Ctrl, Alt, Shift)"), 0);
        opciones.agregar(Diseno.tarjeta("Modo", contenidoModo,
                "Mantener: la deja apretada (W para caminar). Alternar: una tecla distinta cada vez"), 12);
        opciones.agregar(Diseno.dosColumnas(
                Diseno.tarjeta("Intervalo entre pulsaciones", intervaloCampo, null),
                Diseno.tarjeta("Espera inicial", esperaCampo, null)), 12);
        opciones.agregar(Diseno.dosColumnas(
                Diseno.tarjeta("Repeticiones", repeticionesCampo, "0 = repetir hasta detener"),
                Diseno.tarjeta("Detener después de", limiteCampo, "0 = sin límite de tiempo")), 12);
        if (selectorMonitor.hayMultiplesMonitores()) {
            opciones.agregar(Diseno.tarjeta("Monitor activo", selectorMonitor,
                    "Se pausa mientras el cursor está en otro monitor. Las teclas van a la ventana activa"), 12);
        }
        opciones.agregar(Diseno.tarjeta("Atajo para iniciar / detener", atajo.selector(), notaAtajo()), 12);

        Diseno.Pila pie = pilaDelPie();
        pie.agregar(estado, 28);
        pie.agregar(Diseno.dosColumnas(iniciarBtn, detenerBtn), 12);

        iniciarBtn.addActionListener(e -> iniciar());
        detenerBtn.addActionListener(e -> servicio.detener());
        detenerBtn.setEnabled(false);
        servicio.setListener(this);
        mostrarAtajo();
    }

    // ---- ModoPanel ----

    @Override public String titulo() { return "Autoteclado"; }
    @Override public List<String> clavesAtajo() { return List.of(atajo.clave()); }
    /** El servicio es la única fuente de verdad: aquí no se guarda una copia del estado. */
    @Override public boolean estaOcupado() { return servicio.estaCorriendo(); }

    @Override
    public void detenerTodo() {
        servicio.detener();
    }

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
        preferencias.guardarConfiguracionTecleo(leerConfiguracionParaGuardar());
        preferencias.guardarUnidad(CLAVE_UNIDAD, intervaloCampo.getUnidad().name());
    }

    // ---- Parámetros ----

    /** Configuración para ejecutar la sesión: usa el monitor activo si está disponible, o "Todos". */
    private ConfiguracionTecleo leerConfiguracionParaTrabajar() {
        return new ConfiguracionTecleo(
                teclaActual,
                intervaloCampo.getMilisegundos(),
                repeticionesCampo.getValor(),
                esperaCampo.getValor(),
                selectorMonitor.monitorParaTrabajar(),
                limiteCampo.getValor(),
                modoControl.getSeleccion(),
                alternas);
    }

    /** Configuración para persistir: conserva el último monitor elegido o cargado. */
    private ConfiguracionTecleo leerConfiguracionParaGuardar() {
        return new ConfiguracionTecleo(
                teclaActual,
                intervaloCampo.getMilisegundos(),
                repeticionesCampo.getValor(),
                esperaCampo.getValor(),
                selectorMonitor.monitorParaGuardar(),
                limiteCampo.getValor(),
                modoControl.getSeleccion(),
                alternas);
    }

    /** Pone una configuración en los campos; cada campo ajusta el valor a sus propios límites. */
    private void mostrarConfiguracion(ConfiguracionTecleo config) {
        teclaActual = config.tecla();
        selectorTecla.setNombre(teclaActual.nombre());
        intervaloCampo.setMilisegundos(config.intervaloMs(),
                CampoIntervalo.Unidad.desde(preferencias.cargarUnidad(CLAVE_UNIDAD).orElse(null)));
        repeticionesCampo.setValor(config.repeticiones());
        limiteCampo.setValor(config.limiteMinutos());
        esperaCampo.setValor(config.esperaSegundos());
        selectorMonitor.setMonitor(config.monitor());
        modoControl.setSeleccion(config.modo());
        alternas.clear();
        alternas.addAll(config.alternas().isEmpty() ? preferencias.cargarTeclasAlternas() : config.alternas());
        actualizarControles();
    }

    /** Captura una tecla más para alternar. */
    private void capturarAlterna() {
        if (atajos.estaCapturando()) atajos.cancelarCaptura();
        agregarTeclaBtn.setText("Pulsa una tecla…");
        atajos.capturarSoloTeclas(nueva -> {
            agregarTeclaBtn.setText("Agregar tecla");
            if (nueva == null || !ConversorTeclas.esConvertible(nueva.codigo())) return;
            if (alternas.size() + 1 < ConfiguracionTecleo.MAXIMO_TECLAS) alternas.add(nueva);
            actualizarControles();
        });
    }

    private String textoAlternas() {
        if (modoControl.getSeleccion() != ConfiguracionTecleo.Modo.ALTERNAR) {
            return alternas.isEmpty() ? "Una sola tecla" : "Una sola tecla · " + alternas.size() + " más guardadas para alternar";
        }
        if (alternas.isEmpty()) return "Agrega las teclas que van después de " + teclaActual.nombre();
        StringBuilder sb = new StringBuilder(teclaActual.nombre());
        alternas.forEach(a -> sb.append(" → ").append(a.nombre()));
        return sb.append(" → …").toString();
    }

    // ---- Acciones ----

    private void alternarCapturaTecla() {
        if (atajos.estaCapturando()) {
            boolean eraEste = selectorTecla.estaCapturando();
            atajos.cancelarCaptura();
            if (eraEste) return;
        }
        selectorTecla.setCapturando(true);
        atajos.capturarSoloTeclas(nueva -> {
            selectorTecla.setCapturando(false);
            if (nueva == null) return; // cancelado con Esc
            if (!ConversorTeclas.esConvertible(nueva.codigo())) {
                selectorTecla.mostrarAviso("Robot no soporta esta tecla");
                return;
            }
            teclaActual = nueva;
            selectorTecla.setNombre(nueva.nombre());
            alternasTexto.setText(textoAlternas());
        });
    }

    private void iniciar() {
        if (atajos.estaCapturando()) atajos.cancelarCaptura();
        try {
            ConfiguracionTecleo configTrabajo = leerConfiguracionParaTrabajar();
            Atajo tecla = configTrabajo.tecla();
            Atajo atajoIniciar = atajos.atajo(atajo.clave());
            if (atajoIniciar != null
                    && tecla.tipo() == atajoIniciar.tipo()
                    && tecla.codigo() == atajoIniciar.codigo()
                    && tecla.modificadores() == atajoIniciar.modificadores()) {
                JOptionPane.showMessageDialog(this,
                        "La tecla a pulsar no puede ser el mismo atajo de iniciar y detener.",
                        "Configuración inválida", JOptionPane.WARNING_MESSAGE);
                return;
            }

            if (!servicio.iniciar(configTrabajo)) return;
            sesion = configTrabajo;
            atajos.setTolerarModificadores(true);
            relojProgreso.start();
            actualizarControles();
            preferencias.guardarConfiguracionTecleo(leerConfiguracionParaGuardar());
            preferencias.guardarUnidad(CLAVE_UNIDAD, intervaloCampo.getUnidad().name());
        } catch (IllegalArgumentException | NullPointerException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(),
                    "Configuración inválida", JOptionPane.WARNING_MESSAGE);
        }
    }

    private void alternar() {
        if (servicio.estaCorriendo()) {
            servicio.detener();
        } else {
            iniciar();
        }
    }

    private String notaAtajo() {
        if (atajos.estaDisponible()) return "Funciona aunque la ventana no esté activa";
        return atajos.fallo()
                .map(AtajoService.FalloEscucha::resumen)
                .orElse("No se pudo activar la escucha global del teclado");
    }

    private void mostrarAtajo() {
        if (atajos.estaDisponible()) {
            iniciarBtn.setTextos("Iniciar  ·  " + atajo.nombre(), "Iniciar");
            detenerBtn.setTextos("Detener  ·  " + atajo.nombre(), "Detener");
        }
    }

    /** Muestra cuántas pulsaciones lleva y cuánto falta (lee el contador y el tiempo del servicio). */
    private void mostrarProgreso() {
        if (sesion == null || !servicio.estaCorriendo() || servicio.estaPausado()) return;
        long ms = servicio.milisegundosEnMarcha();
        if (ms < 0) return;   // cuenta regresiva: se ve el mensaje del servicio
        if (sesion.modo() == ConfiguracionTecleo.Modo.MANTENER) {
            ProgresoSesion p = ProgresoSesion.calcular(0, 0, 0, ms, sesion.limiteMinutos());
            estado.setEstado("Manteniendo " + sesion.tecla().nombre() + "...  ·  " + p.cola(ms),
                    IndicadorEstado.Tono.ACTIVO);
            estado.setProgreso(p.fraccion());
            return;
        }
        int hechos = servicio.pulsacionesHechas();
        ProgresoSesion p = ProgresoSesion.calcular(hechos, sesion.repeticiones(), sesion.intervaloMs(), ms,
                sesion.limiteMinutos());
        String unidad = (sesion.repeticiones() == 0 && hechos == 1) ? "pulsación" : "pulsaciones";
        estado.setEstado(p.texto("Pulsando...", hechos, sesion.repeticiones(), unidad, ms), IndicadorEstado.Tono.ACTIVO);
        estado.setProgreso(p.fraccion());
    }

    // ---- EstadoListener (llegan desde el hilo de tecleo) ----

    @Override
    public void alCambiarEstado(String mensaje) {
        SwingUtilities.invokeLater(() -> estado.setEstado(mensaje, IndicadorEstado.Tono.ACTIVO));
    }

    @Override
    public void alTerminar(String mensajeFinal) {
        SwingUtilities.invokeLater(() -> {
            if (servicio.estaCorriendo()) return;
            atajos.setTolerarModificadores(false);
            relojProgreso.stop();
            estado.setEstado(mensajeFinal, IndicadorEstado.Tono.INACTIVO);
            actualizarControles();
        });
    }

    private void actualizarControles() {
        boolean libre = !servicio.estaCorriendo();
        iniciarBtn.setEnabled(libre);
        detenerBtn.setEnabled(!libre);
        selectorTecla.setEnabled(libre);
        ConfiguracionTecleo.Modo modo = modoControl.getSeleccion();
        boolean repetido = modo != ConfiguracionTecleo.Modo.MANTENER;
        boolean alternando = modo == ConfiguracionTecleo.Modo.ALTERNAR;
        modoControl.setEnabled(libre);
        agregarTeclaBtn.setEnabled(libre && alternando && alternas.size() + 1 < ConfiguracionTecleo.MAXIMO_TECLAS);
        quitarTeclaBtn.setEnabled(libre && alternando && !alternas.isEmpty());
        alternasTexto.setText(textoAlternas());
        alternasTexto.setAtenuada(!libre);
        intervaloCampo.setEnabled(libre && repetido);
        esperaCampo.setEnabled(libre);
        repeticionesCampo.setEnabled(libre && repetido);
        limiteCampo.setEnabled(libre);
        selectorMonitor.setEnabled(libre);
        atajo.setEnabled(libre);
        avisarCambioDeOcupado();
    }
}
