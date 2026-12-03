package autoclicker.ui;

import autoclicker.modelo.BotonMouse;
import autoclicker.modelo.ConfiguracionClics;
import autoclicker.persistencia.PreferenciasRepository;
import autoclicker.servicio.AtajoService;
import autoclicker.servicio.ClickerService;
import autoclicker.servicio.EstadoListener;
import autoclicker.ui.componentes.BotonModerno;
import autoclicker.ui.componentes.CampoIntervalo;
import autoclicker.ui.componentes.CampoNumerico;
import autoclicker.ui.componentes.ControlSegmentado;
import autoclicker.ui.componentes.IndicadorEstado;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import java.util.List;

/**
 * Pestaña del autoclicker: clics repetidos en la posición actual del mouse
 * o en un punto fijo de la pantalla.
 * Los parámetros se guardan al iniciar y al cerrar la ventana, y se
 * recuperan al abrir el programa.
 */
// Hereda Serializable de Swing, pero nunca se serializa: el aviso "serial" no aplica.
@SuppressWarnings("serial")
final class PanelAutoclicker extends PanelModo implements EstadoListener {

    private static final String CLAVE_ATAJO = "atajo"; // se mantiene la clave de versiones anteriores
    private static final String CLAVE_UNIDAD = "clics.unidadIntervalo";
    private static final int REFRESCO_PROGRESO_MS = 100;

    private final ClickerService servicio;
    private final AtajoService atajos;
    private final PreferenciasRepository preferencias;
    private final AtajoConfigurable atajo;

    // Los valores con los que nacen los campos son los predeterminados de la primera vez
    private final CampoIntervalo intervaloCampo =
            new CampoIntervalo(100, ConfiguracionClics.INTERVALO_MINIMO_MS);
    private final CampoNumerico esperaCampo    = new CampoNumerico(3, 0, 60, 1, "s");
    private final CampoNumerico clicsCampo     = new CampoNumerico(0, 0, 10_000_000, 1, "clics");
    private final CampoNumerico limiteCampo    =
            new CampoNumerico(0, 0, ConfiguracionClics.LIMITE_MAXIMO_MINUTOS, 1, "min");
    private final ControlSegmentado<BotonMouse> botonControl =
            new ControlSegmentado<>(BotonMouse.values());
    private final ControlSegmentado<TipoClic> tipoControl = new ControlSegmentado<>(
            TipoClic.values(), new String[]{"Simple", "Doble", "Mantener"});
    private final SelectorMonitor selectorMonitor = new SelectorMonitor();
    private final SelectorPosicion selectorPosicion = new SelectorPosicion();

    private final BotonModerno iniciarBtn = new BotonModerno("Iniciar", BotonModerno.Variante.PRIMARIO);
    private final BotonModerno detenerBtn = new BotonModerno("Detener", BotonModerno.Variante.PELIGRO);
    private final Timer relojProgreso = new Timer(REFRESCO_PROGRESO_MS, e -> mostrarProgreso());
    /** Configuración de la sesión en marcha (o de la última), para calcular el progreso. */
    private ConfiguracionClics sesion;

    PanelAutoclicker(ClickerService servicio, AtajoService atajos, PreferenciasRepository preferencias) {
        this.servicio = servicio;
        this.atajos = atajos;
        this.preferencias = preferencias;
        this.atajo = new AtajoConfigurable(CLAVE_ATAJO, AtajoService.F6, this::alternar, atajos, preferencias);
        atajo.setAlCambiar(this::mostrarAtajo);
        tipoControl.alCambiar(tipo -> {
            if (tipo == TipoClic.DOBLE) intervaloCampo.asegurarMinimo(ConfiguracionClics.INTERVALO_MINIMO_DOBLE_MS);
            actualizarControles();
        });
        mostrarConfiguracion(preferencias.cargarConfiguracionClics(leerConfiguracionParaGuardar()));
        selectorPosicion.setAlCambiar(this::actualizarControles);
        selectorPosicion.setAlCambiarPuntos(
                () -> preferencias.guardarUltimosPuntos(selectorPosicion.getPuntosElegidos()));

        Diseno.Pila opciones = pilaDeOpciones();
        opciones.agregar(Diseno.dosColumnas(
                Diseno.tarjeta("Intervalo entre clics", intervaloCampo, null),
                Diseno.tarjeta("Espera inicial", esperaCampo, null)), 0);
        opciones.agregar(Diseno.dosColumnas(
                Diseno.tarjeta("Botón del mouse", botonControl, null),
                Diseno.tarjeta("Tipo de clic", tipoControl, null)), 12);
        opciones.agregar(Diseno.dosColumnas(
                Diseno.tarjeta("Repeticiones", clicsCampo, "0 = repetir hasta detener"),
                Diseno.tarjeta("Detener después de", limiteCampo, "0 = sin límite de tiempo")), 12);
        opciones.agregar(Diseno.tarjeta("Posición del clic", selectorPosicion,
                "Con varios puntos, cada clic va al siguiente: 1 → 2 → 3 → 1…"), 12);
        if (selectorMonitor.hayMultiplesMonitores()) {
            opciones.agregar(Diseno.tarjeta("Monitor activo", selectorMonitor,
                    "En los demás monitores los clics se pausan (no aplica con punto fijo)"), 12);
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
        actualizarControles();
    }

    // ---- ModoPanel ----

    @Override public String titulo() { return "Autoclicker"; }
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
        preferencias.guardarConfiguracionClics(leerConfiguracionParaGuardar());
        preferencias.guardarUnidad(CLAVE_UNIDAD, intervaloCampo.getUnidad().name());
    }

    // ---- Parámetros ----

    /** Lo que se elige en "Tipo de clic". */
    private enum TipoClic { SIMPLE, DOBLE, MANTENER }

    /** Configuración para ejecutar la sesión: usa el monitor activo si está disponible, o "Todos". */
    private ConfiguracionClics leerConfiguracionParaTrabajar() {
        return new ConfiguracionClics(
                intervaloCampo.getMilisegundos(),
                clicsCampo.getValor(),
                esperaCampo.getValor(),
                botonControl.getSeleccion(),
                tipoControl.getSeleccion() == TipoClic.DOBLE,
                selectorMonitor.monitorParaTrabajar(),
                selectorPosicion.getPuntos(),
                tipoControl.getSeleccion() == TipoClic.MANTENER,
                limiteCampo.getValor());
    }

    /** Configuración para persistir: conserva el último monitor elegido o cargado. */
    private ConfiguracionClics leerConfiguracionParaGuardar() {
        return new ConfiguracionClics(
                intervaloCampo.getMilisegundos(),
                clicsCampo.getValor(),
                esperaCampo.getValor(),
                botonControl.getSeleccion(),
                tipoControl.getSeleccion() == TipoClic.DOBLE,
                selectorMonitor.monitorParaGuardar(),
                selectorPosicion.getPuntos(),
                tipoControl.getSeleccion() == TipoClic.MANTENER,
                limiteCampo.getValor());
    }

    /** Pone una configuración en los campos; cada campo ajusta el valor a sus propios límites. */
    private void mostrarConfiguracion(ConfiguracionClics config) {
        intervaloCampo.setMilisegundos(config.intervaloMs(),
                CampoIntervalo.Unidad.desde(preferencias.cargarUnidad(CLAVE_UNIDAD).orElse(null)));
        clicsCampo.setValor(config.maxClics());
        limiteCampo.setValor(config.limiteMinutos());
        esperaCampo.setValor(config.esperaSegundos());
        botonControl.setSeleccion(config.boton());
        tipoControl.setSeleccion(config.mantener() ? TipoClic.MANTENER
                : config.dobleClic() ? TipoClic.DOBLE : TipoClic.SIMPLE);
        selectorMonitor.setMonitor(config.monitor());
        selectorPosicion.setPuntos(config.puntos(), preferencias.cargarUltimosPuntos(List.of()));
    }

    // ---- Acciones ----

    private void iniciar() {
        if (atajos.estaCapturando()) atajos.cancelarCaptura();
        selectorPosicion.cancelarEleccion();
        try {
            ConfiguracionClics configTrabajo = leerConfiguracionParaTrabajar();
            // Si ya había una sesión en marcha no se inició nada y no habrá aviso de
            // final: la interfaz se deja como está.
            if (!servicio.iniciar(configTrabajo)) return;
            sesion = configTrabajo;
            relojProgreso.start();
            actualizarControles();
            // Se guarda aquí además de al cerrar, por si el programa no se cierra con la X.
            preferencias.guardarConfiguracionClics(leerConfiguracionParaGuardar());
            preferencias.guardarUnidad(CLAVE_UNIDAD, intervaloCampo.getUnidad().name());
        } catch (IllegalArgumentException | NullPointerException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(),
                    "Configuración inválida", JOptionPane.WARNING_MESSAGE);
        }
    }

    /**
     * Lo que hace el atajo: detener si está trabajando, iniciar si está quieto.
     * Se pregunta al servicio y no a la interfaz, porque la interfaz se entera
     * del final un momento después (el aviso llega con invokeLater).
     */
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

    /**
     * Se ejecuta en el hilo de Swing: lee el contador y el tiempo del servicio en
     * lugar de recibir un aviso por clic, y muestra cuánto lleva y cuánto falta.
     */
    private void mostrarProgreso() {
        if (sesion == null || !servicio.estaCorriendo() || servicio.estaPausado()) return;
        long ms = servicio.milisegundosEnMarcha();
        if (ms < 0) return;   // cuenta regresiva: se ve el mensaje del servicio
        if (sesion.mantener()) {
            ProgresoSesion p = ProgresoSesion.calcular(0, 0, 0, ms, sesion.limiteMinutos());
            estado.setEstado("Manteniendo presionado...  ·  " + p.cola(ms), IndicadorEstado.Tono.ACTIVO);
            estado.setProgreso(p.fraccion());
            return;
        }
        int hechos = servicio.clicsHechos();
        ProgresoSesion p = ProgresoSesion.calcular(hechos, sesion.maxClics(), sesion.intervaloMs(), ms,
                sesion.limiteMinutos());
        estado.setEstado(p.texto("Clicando...", hechos, sesion.maxClics(), "clics", ms), IndicadorEstado.Tono.ACTIVO);
        estado.setProgreso(p.fraccion());
    }

    // ---- EstadoListener (llegan desde el hilo de clics) ----

    @Override
    public void alCambiarEstado(String mensaje) {
        SwingUtilities.invokeLater(() -> estado.setEstado(mensaje, IndicadorEstado.Tono.ACTIVO));
    }

    @Override
    public void alTerminar(String mensajeFinal) {
        SwingUtilities.invokeLater(() -> {
            // Aviso atrasado de la sesión anterior: ya se inició otra y la interfaz
            // la está mostrando, así que este final no debe desbloquear nada.
            if (servicio.estaCorriendo()) return;
            relojProgreso.stop();
            estado.setEstado(mensajeFinal, IndicadorEstado.Tono.INACTIVO);
            actualizarControles();
        });
    }

    /** Pone los controles según el estado del servicio. Se llama desde el hilo de Swing. */
    private void actualizarControles() {
        boolean libre = !servicio.estaCorriendo();
        iniciarBtn.setEnabled(libre);
        detenerBtn.setEnabled(!libre);
        // Al mantener presionado no hay intervalo ni repeticiones
        boolean repetido = tipoControl.getSeleccion() != TipoClic.MANTENER;
        intervaloCampo.setEnabled(libre && repetido);
        esperaCampo.setEnabled(libre);
        clicsCampo.setEnabled(libre && repetido);
        limiteCampo.setEnabled(libre);
        botonControl.setEnabled(libre);
        tipoControl.setEnabled(libre);
        selectorPosicion.setEnabled(libre);
        // Con punto fijo el monitor activo no se usa
        selectorMonitor.setEnabled(libre && !selectorPosicion.usaPuntoFijo());
        atajo.setEnabled(libre);
        avisarCambioDeOcupado();
    }
}