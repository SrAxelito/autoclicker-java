package autoclicker.ui;

import autoclicker.modelo.Atajo;
import autoclicker.modelo.Paso;
import autoclicker.modelo.Rutina;
import autoclicker.persistencia.PreferenciasRepository;
import autoclicker.servicio.AtajoService;
import autoclicker.servicio.ConversorTeclas;
import autoclicker.servicio.EstadoListener;
import autoclicker.servicio.RutinaService;
import autoclicker.ui.componentes.BotonModerno;
import autoclicker.ui.componentes.CampoIntervalo;
import autoclicker.ui.componentes.ControlSegmentado;
import autoclicker.ui.componentes.IndicadorEstado;
import com.github.kwhat.jnativehook.keyboard.NativeKeyEvent;

import javax.swing.SwingUtilities;
import javax.swing.Timer;
import java.util.ArrayList;
import java.util.List;

/**
 * Pestaña "Anti-AFK": hace un gesto pequeño cada cierto tiempo para que el
 * juego no te saque por inactividad. Por dentro es una rutina infinita de
 * [gesto, esperar].
 */
// Hereda Serializable de Swing, pero nunca se serializa: el aviso "serial" no aplica.
@SuppressWarnings("serial")
final class PanelAntiAfk extends PanelModo implements EstadoListener {

    /** Qué gesto hace. */
    enum Accion {
        CAMARA("Mover cámara"),
        SALTAR("Saltar"),
        PASO("Paso adelante y atrás"),
        TECLA("Otra tecla");

        private final String texto;

        Accion(String texto) {
            this.texto = texto;
        }

        @Override
        public String toString() {
            return texto;
        }
    }

    private static final String CLAVE_ATAJO = "antiafk.atajo";
    private static final String CLAVE_ACCION = "antiafk.accion";
    private static final String CLAVE_INTERVALO = "antiafk.intervaloMs";
    private static final String CLAVE_UNIDAD = "antiafk.unidad";
    private static final String CLAVE_TECLA = "antiafk.tecla";
    static final long INTERVALO_PREDETERMINADO_MS = 120_000;
    private static final long INTERVALO_MINIMO_MS = 1_000;
    private static final int PIXELES_CAMARA = 40;
    private static final long MS_PASO = 300;

    private final RutinaService servicio;
    private final AtajoService atajos;
    private final PreferenciasRepository preferencias;
    private final AtajoConfigurable atajo;

    private final ControlSegmentado<Accion> accion = new ControlSegmentado<>(Accion.values());
    private final CampoIntervalo intervalo = new CampoIntervalo(INTERVALO_PREDETERMINADO_MS, INTERVALO_MINIMO_MS);
    private final BotonModerno teclaBtn = new BotonModerno("", BotonModerno.Variante.SECUNDARIO);
    private Atajo tecla;

    private final BotonModerno iniciarBtn = new BotonModerno("Iniciar", BotonModerno.Variante.PRIMARIO);
    private final BotonModerno detenerBtn = new BotonModerno("Detener", BotonModerno.Variante.PELIGRO);
    private final Timer reloj = new Timer(250, e -> mostrarCuenta());
    private String ultimoMensaje = "";

    PanelAntiAfk(RutinaService servicio, AtajoService atajos, PreferenciasRepository preferencias) {
        this.servicio = servicio;
        this.atajos = atajos;
        this.preferencias = preferencias;
        this.atajo = new AtajoConfigurable(CLAVE_ATAJO, AtajoService.F6, this::alternar, atajos, preferencias);
        atajo.setAlCambiar(this::mostrarAtajo);

        accion.setAnchosProporcionales(true);
        accion.setSeleccion(leerAccion());
        accion.alCambiar(a -> actualizarControles());
        intervalo.setMilisegundos(
                Math.max(INTERVALO_MINIMO_MS, preferencias.cargarNumero(CLAVE_INTERVALO, INTERVALO_PREDETERMINADO_MS)),
                CampoIntervalo.Unidad.desde(preferencias.cargarUnidad(CLAVE_UNIDAD).orElse(CampoIntervalo.Unidad.MIN.name())));
        tecla = preferencias.cargarAtajo(CLAVE_TECLA).orElse(AtajoService.tecla(NativeKeyEvent.VC_SPACE));
        teclaBtn.addActionListener(e -> capturarTecla());

        Diseno.Pila opciones = pilaDeOpciones();
        opciones.agregar(Diseno.tarjeta("Qué hacer", accion,
                "Algo pequeño para que el juego no te saque por inactividad"), 0);
        opciones.agregar(Diseno.dosColumnas(
                Diseno.tarjeta("Cada", intervalo, null),
                Diseno.tarjeta("Tecla (si eliges \"Otra tecla\")", teclaBtn, null)), 12);
        opciones.agregar(Diseno.tarjeta("Atajo para iniciar / detener", atajo.selector(),
                "Combínalo con \"Pausar al usar el PC\" en Opciones"), 12);

        Diseno.Pila pie = pilaDelPie();
        pie.agregar(estado, 28);
        pie.agregar(Diseno.dosColumnas(iniciarBtn, detenerBtn), 12);
        iniciarBtn.addActionListener(e -> iniciar());
        detenerBtn.addActionListener(e -> servicio.detener());
        servicio.setListener(this);

        mostrarAtajo();
        actualizarControles();
        estado.setEstado("Listo para evitar que te saquen por AFK", IndicadorEstado.Tono.INACTIVO);
    }

    /** La rutina que repite: el gesto y luego la espera. Pública al paquete para probarla. */
    static Rutina rutinaPara(Accion accion, long intervaloMs, Atajo tecla) {
        List<Paso> pasos = new ArrayList<>();
        switch (accion) {
            case CAMARA -> {
                pasos.add(new Paso.MoverMouse(PIXELES_CAMARA, 0, true));
                pasos.add(new Paso.Esperar(150));
                pasos.add(new Paso.MoverMouse(-PIXELES_CAMARA, 0, true));
            }
            case SALTAR -> pasos.add(new Paso.Tecla(AtajoService.tecla(NativeKeyEvent.VC_SPACE)));
            case PASO -> {
                pasos.add(new Paso.MantenerTecla(AtajoService.tecla(NativeKeyEvent.VC_W), MS_PASO));
                pasos.add(new Paso.MantenerTecla(AtajoService.tecla(NativeKeyEvent.VC_S), MS_PASO));
            }
            case TECLA -> pasos.add(new Paso.Tecla(tecla));
        }
        pasos.add(new Paso.Esperar(Math.max(INTERVALO_MINIMO_MS, intervaloMs)));
        return new Rutina("Anti-AFK", pasos, 0);
    }

    // ---- ModoPanel ----

    @Override public String titulo() { return "Anti-AFK"; }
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
        preferencias.guardarTexto(CLAVE_ACCION, accion.getSeleccion().name());
        preferencias.guardarNumero(CLAVE_INTERVALO, intervalo.getMilisegundos());
        preferencias.guardarUnidad(CLAVE_UNIDAD, intervalo.getUnidad().name());
        preferencias.guardarAtajo(CLAVE_TECLA, tecla);
    }

    private Accion leerAccion() {
        try {
            return Accion.valueOf(preferencias.cargarTexto(CLAVE_ACCION).orElse(Accion.CAMARA.name()));
        } catch (IllegalArgumentException e) {
            return Accion.CAMARA;
        }
    }

    private void capturarTecla() {
        if (atajos.estaCapturando()) {
            atajos.cancelarCaptura();
            mostrarTecla();
            return;
        }
        teclaBtn.setText("Pulsa una tecla…");
        atajos.capturarSoloTeclas(t -> SwingUtilities.invokeLater(() -> {
            if (t != null && ConversorTeclas.esConvertible(t.codigo())) {
                tecla = t;
                preferencias.guardarAtajo(CLAVE_TECLA, t);
            }
            mostrarTecla();
        }));
    }

    private void mostrarTecla() {
        teclaBtn.setText(tecla.nombre());
    }

    private void iniciar() {
        if (atajos.estaCapturando()) atajos.cancelarCaptura();
        guardarParametros();
        Rutina r = rutinaPara(accion.getSeleccion(), intervalo.getMilisegundos(), tecla);
        if (!servicio.iniciar(r, 3)) return;
        reloj.start();
        actualizarControles();
    }

    private void alternar() {
        if (servicio.estaCorriendo()) servicio.detener();
        else iniciar();
    }

    /** Muestra cuánto falta para el próximo gesto. */
    private void mostrarCuenta() {
        if (!servicio.estaCorriendo()) return;
        if (servicio.estaPausado()) {
            estado.setEstado(ultimoMensaje, IndicadorEstado.Tono.ACTIVO);
            return;
        }
        long ms = servicio.milisegundosDeEsperaRestantes();
        if (ms < 0) return; // cuenta regresiva o haciendo el gesto: lo muestra alCambiarEstado
        // Cada vuelta es [gesto, esperar]: si está esperando, el gesto de esta vuelta ya se hizo.
        int gestos = servicio.vueltasHechas() + 1;
        estado.setEstado("Activo · próximo gesto en " + ProgresoSesion.tiempo(ms)
                + " · " + gestos + (gestos == 1 ? " gesto hecho" : " gestos hechos"), IndicadorEstado.Tono.ACTIVO);
    }

    private void mostrarAtajo() {
        if (atajos.estaDisponible()) {
            iniciarBtn.setTextos("Iniciar  ·  " + atajo.nombre(), "Iniciar");
            detenerBtn.setTextos("Detener  ·  " + atajo.nombre(), "Detener");
        }
    }

    @Override
    public void alCambiarEstado(String mensaje) {
        SwingUtilities.invokeLater(() -> {
            ultimoMensaje = mensaje;
            if (servicio.estaPausado() || servicio.milisegundosDeEsperaRestantes() < 0) {
                estado.setEstado(mensaje.startsWith("Empieza") ? mensaje + " — cambia a tu juego" : mensaje,
                        IndicadorEstado.Tono.ACTIVO);
            }
        });
    }

    @Override
    public void alTerminar(String mensajeFinal) {
        SwingUtilities.invokeLater(() -> {
            if (servicio.estaCorriendo()) return;
            reloj.stop();
            estado.setEstado(mensajeFinal.replace("vueltas", "gestos").replace("vuelta", "gesto"),
                    IndicadorEstado.Tono.INACTIVO);
            actualizarControles();
        });
    }

    private void actualizarControles() {
        boolean libre = !servicio.estaCorriendo();
        iniciarBtn.setEnabled(libre);
        detenerBtn.setEnabled(!libre);
        accion.setEnabled(libre);
        intervalo.setEnabled(libre);
        teclaBtn.setEnabled(libre && accion.getSeleccion() == Accion.TECLA);
        atajo.setEnabled(libre);
        mostrarTecla();
        avisarCambioDeOcupado();
    }
}
