package autoclicker.ui;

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
    private final IndicadorEstado estado = new IndicadorEstado();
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

        Diseno.Pila opciones = pilaDeOpciones();
        opciones.agregar(Diseno.tarjeta("Tecla a pulsar", selectorTecla, "Acepta modificadores (Ctrl, Alt, Shift)"), 0);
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
                limiteCampo.getValor());
    }

    /** Configuración para persistir: conserva el último monitor elegido o cargado. */
    private ConfiguracionTecleo leerConfiguracionParaGuardar() {
        return new ConfiguracionTecleo(
                teclaActual,
                intervaloCampo.getMilisegundos(),
                repeticionesCampo.getValor(),
                esperaCampo.getValor(),
                selectorMonitor.monitorParaGuardar(),
                limiteCampo.getValor());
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
        intervaloCampo.setEnabled(libre);
        esperaCampo.setEnabled(libre);
        repeticionesCampo.setEnabled(libre);
        limiteCampo.setEnabled(libre);
        selectorMonitor.setEnabled(libre);
        atajo.setEnabled(libre);
        avisarCambioDeOcupado();
    }
}
