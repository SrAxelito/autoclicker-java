package autoclicker.ui;

import autoclicker.RegistroErrores;
import autoclicker.modelo.Horario;
import autoclicker.persistencia.PreferenciasRepository;
import autoclicker.servicio.Energia;
import autoclicker.ui.componentes.BotonModerno;
import autoclicker.ui.componentes.CampoNumerico;
import autoclicker.ui.componentes.ControlSegmentado;
import autoclicker.ui.componentes.Etiqueta;
import autoclicker.ui.tema.Tema;

import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JMenuItem;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import java.awt.BorderLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.io.IOException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * Opciones > Programar: iniciar una sección a una hora, detener todo a otra,
 * y después (o cuando todo termina solo) suspender o apagar el equipo, con
 * una cuenta atrás que se puede cancelar.
 */
final class Programador {

    static final String CLAVE_INICIO = "programar.inicio";
    static final String CLAVE_FIN = "programar.fin";
    static final String CLAVE_SECCION = "programar.seccion";
    static final String CLAVE_ACCION = "programar.accion";
    static final String CLAVE_AL_TERMINAR = "programar.alTerminarSolo";

    private final PreferenciasRepository preferencias;
    private final List<ModoPanel> modos;
    private final Runnable pararTodo;
    private final Avisos avisos;
    private final JFrame duenio;

    private LocalDateTime ultimoInicio;
    private LocalDateTime ultimoFin;
    private CuentaRegresiva cuenta;

    Programador(PreferenciasRepository preferencias, List<ModoPanel> modos, Runnable pararTodo,
                Avisos avisos, JFrame duenio) {
        this.preferencias = preferencias;
        this.modos = modos;
        this.pararTodo = pararTodo;
        this.avisos = avisos;
        this.duenio = duenio;
    }

    /** Se llama cada pocos segundos: inicia o detiene si llegó la hora. */
    void revisar(LocalDateTime ahora) {
        Horario inicio = preferencias.cargarHorario(CLAVE_INICIO);
        if (inicio.toca(ahora, ultimoInicio)) {
            ultimoInicio = ahora;
            seccionProgramada().ifPresent(m -> {
                m.iniciarProgramado();
                avisos.enviar(m.titulo(), "iniciado a las " + inicio.texto() + " (programado)");
            });
        }
        Horario fin = preferencias.cargarHorario(CLAVE_FIN);
        if (fin.toca(ahora, ultimoFin)) {
            ultimoFin = ahora;
            boolean habia = modos.stream().anyMatch(ModoPanel::estaOcupado);
            pararTodo.run();
            if (habia) avisos.enviar("Programado", "se detuvo todo a las " + fin.texto());
            accionFinal();
        }
    }

    /** Todo lo que estaba en marcha terminó solo (no lo detuvo el usuario). */
    void alTerminarTodoSolo() {
        if (preferencias.cargarBooleano(CLAVE_AL_TERMINAR, false)) accionFinal();
    }

    Energia.Accion accion() {
        try {
            return Energia.Accion.valueOf(preferencias.cargarTexto(CLAVE_ACCION).orElse("NADA"));
        } catch (IllegalArgumentException e) {
            return Energia.Accion.NADA;
        }
    }

    private void accionFinal() {
        Energia.Accion a = accion();
        if (a == Energia.Accion.NADA || (cuenta != null && cuenta.isVisible())) return;
        avisos.enviar("Programado", (a == Energia.Accion.APAGAR ? "el PC se apagará" : "el PC se suspenderá")
                + " en " + CuentaRegresiva.SEGUNDOS + " s");
        cuenta = new CuentaRegresiva(duenio, a == Energia.Accion.APAGAR ? "Apagar el PC" : "Suspender el PC", () -> {
            try {
                Energia.hacer(a);
            } catch (IOException e) {
                RegistroErrores.error("No se pudo " + a.toString().toLowerCase(java.util.Locale.ROOT), e);
            }
        });
        cuenta.empezar();
    }

    private Optional<ModoPanel> seccionProgramada() {
        String titulo = preferencias.cargarTexto(CLAVE_SECCION).orElse(null);
        return modos.stream().filter(ModoPanel::sePuedeProgramar)
                .filter(m -> titulo == null || m.titulo().equals(titulo)).findFirst();
    }

    // ---- Tarjeta de Opciones ----

    JComponent controles() {
        JPanel p = new JPanel(new LayoutPila());
        p.setOpaque(false);
        Diseno.Pila pila = new Diseno.Pila(p);

        BotonModerno seccion = new BotonModerno("", BotonModerno.Variante.SECUNDARIO);
        seccion.setFlechaMenu(true);
        Runnable mostrarSeccion = () -> seccion.setText(seccionProgramada().map(ModoPanel::titulo).orElse("—"));
        mostrarSeccion.run();
        seccion.addActionListener(e -> {
            JPopupMenu menu = new JPopupMenu();
            for (ModoPanel m : modos) {
                if (!m.sePuedeProgramar()) continue;
                JMenuItem item = new JMenuItem(m.titulo());
                item.addActionListener(ev -> {
                    preferencias.guardarTexto(CLAVE_SECCION, m.titulo());
                    mostrarSeccion.run();
                });
                menu.add(item);
            }
            menu.show(seccion, 0, seccion.getHeight());
        });
        pila.agregar(filaHorario("Iniciar", CLAVE_INICIO, seccion), 0);
        pila.agregar(filaHorario("Detener todo", CLAVE_FIN, null), 14);

        ControlSegmentado<Energia.Accion> accion = new ControlSegmentado<>(Energia.Accion.values());
        accion.setSeleccion(accion());
        accion.alCambiar(a -> preferencias.guardarTexto(CLAVE_ACCION, a.name()));
        pila.agregar(conTitulo("Después de detener a la hora:", accion), 14);

        ControlSegmentado<Boolean> alTerminar = new ControlSegmentado<>(new Boolean[]{false, true},
                new String[]{"Solo a la hora", "También si todo termina solo"});
        alTerminar.setSeleccion(preferencias.cargarBooleano(CLAVE_AL_TERMINAR, false));
        alTerminar.alCambiar(v -> preferencias.guardarBooleano(CLAVE_AL_TERMINAR, v));
        pila.agregar(alTerminar, 8);
        return p;
    }

    /** "[No | Iniciar a las] [HH] [MM] [sección]". */
    private JComponent filaHorario(String que, String clave, JComponent extra) {
        Horario h = preferencias.cargarHorario(clave);
        ControlSegmentado<Boolean> activo = new ControlSegmentado<>(new Boolean[]{false, true},
                new String[]{"No", que + " a las"});
        CampoNumerico hora = new CampoNumerico(h.hora(), 0, 23, 1, "h");
        CampoNumerico minuto = new CampoNumerico(h.minuto(), 0, 59, 5, "min");
        activo.setSeleccion(h.activo());
        Runnable guardar = () -> {
            boolean on = Boolean.TRUE.equals(activo.getSeleccion());
            hora.setEnabled(on);
            minuto.setEnabled(on);
            if (extra != null) extra.setEnabled(on);
            preferencias.guardarHorario(clave, new Horario(on, hora.getValor(), minuto.getValor()));
            // Cambiar la hora permite volver a dispararla hoy
            if (clave.equals(CLAVE_INICIO)) ultimoInicio = null; else ultimoFin = null;
        };
        activo.alCambiar(v -> guardar.run());
        hora.setAlCambiar(guardar);
        minuto.setAlCambiar(guardar);
        boolean on = h.activo();
        hora.setEnabled(on);
        minuto.setEnabled(on);
        if (extra != null) extra.setEnabled(on);

        JPanel campos = new JPanel(new GridLayout(1, 3, 8, 0));
        campos.setOpaque(false);
        campos.add(hora);
        campos.add(minuto);
        JPanel hueco = new JPanel();
        hueco.setOpaque(false);
        campos.add(extra != null ? extra : hueco);
        JPanel fila = new JPanel(new GridLayout(2, 1, 0, 8));
        fila.setOpaque(false);
        fila.add(activo);
        fila.add(campos);
        return fila;
    }

    private static JComponent conTitulo(String texto, JComponent control) {
        JPanel p = new JPanel(new BorderLayout(0, 6));
        p.setOpaque(false);
        p.add(new Etiqueta(texto, Etiqueta.Rol.SUAVE, Tema.fuente(Font.PLAIN, 12f)), BorderLayout.NORTH);
        p.add(control, BorderLayout.CENTER);
        return p;
    }
}
