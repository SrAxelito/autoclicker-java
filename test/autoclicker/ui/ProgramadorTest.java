package autoclicker.ui;

import autoclicker.modelo.Horario;
import autoclicker.persistencia.PreferenciasEnMemoria;
import autoclicker.persistencia.PreferenciasRepository;
import org.junit.jupiter.api.Test;

import javax.swing.JComponent;
import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ProgramadorTest {

    /** Una sección de mentira que cuenta cuántas veces la iniciaron. */
    private static final class Seccion implements ModoPanel {
        final String titulo;
        final boolean programable;
        int iniciada;
        boolean ocupada;

        Seccion(String titulo, boolean programable) {
            this.titulo = titulo;
            this.programable = programable;
        }

        @Override public String titulo() { return titulo; }
        @Override public JComponent vista() { return null; }
        @Override public List<String> clavesAtajo() { return List.of(); }
        @Override public boolean estaOcupado() { return ocupada; }
        @Override public String textoEstado() { return ""; }
        @Override public void setAlCambiarOcupado(Runnable accion) { }
        @Override public void detenerTodo() { ocupada = false; }
        @Override public void guardarParametros() { }
        @Override public boolean sePuedeProgramar() { return programable; }
        @Override public void iniciarProgramado() { iniciada++; ocupada = true; }
    }

    private final PreferenciasRepository prefs = new PreferenciasRepository(new PreferenciasEnMemoria());
    private final Seccion grabar = new Seccion("Mouse", false);
    private final Seccion rutinas = new Seccion("Rutinas", true);
    private final Seccion antiAfk = new Seccion("Anti-AFK", true);
    private final AtomicInteger paradas = new AtomicInteger();

    private Programador programador() {
        return new Programador(prefs, List.of(grabar, rutinas, antiAfk), () -> {
            paradas.incrementAndGet();
            List.of(grabar, rutinas, antiAfk).forEach(Seccion::detenerTodo);
        }, new Avisos(prefs, () -> null), null);
    }

    @Test
    void iniciaLaSeccionElegidaALaHoraUnaSolaVez() {
        prefs.guardarHorario(Programador.CLAVE_INICIO, new Horario(true, 3, 0));
        prefs.guardarTexto(Programador.CLAVE_SECCION, "Anti-AFK");
        Programador p = programador();
        p.revisar(LocalDateTime.of(2026, 12, 3, 2, 59));
        assertEquals(0, antiAfk.iniciada);
        p.revisar(LocalDateTime.of(2026, 12, 3, 3, 0, 10));
        p.revisar(LocalDateTime.of(2026, 12, 3, 3, 0, 25));
        assertEquals(1, antiAfk.iniciada);
        assertEquals(0, rutinas.iniciada);
    }

    @Test
    void sinSeccionElegidaUsaLaPrimeraQueSePuedeProgramar() {
        prefs.guardarHorario(Programador.CLAVE_INICIO, new Horario(true, 3, 0));
        programador().revisar(LocalDateTime.of(2026, 12, 3, 3, 1));
        assertEquals(1, rutinas.iniciada);
        assertEquals(0, grabar.iniciada);
    }

    @Test
    void detieneTodoALaHora() {
        prefs.guardarHorario(Programador.CLAVE_FIN, new Horario(true, 6, 30));
        rutinas.ocupada = true;
        programador().revisar(LocalDateTime.of(2026, 12, 3, 6, 31));
        assertEquals(1, paradas.get());
        assertTrue(!rutinas.ocupada);
    }

    @Test
    void laAccionPorDefectoEsNada() {
        assertEquals(autoclicker.servicio.Energia.Accion.NADA, programador().accion());
        programador().alTerminarTodoSolo(); // sin acción no abre nada
    }
}
