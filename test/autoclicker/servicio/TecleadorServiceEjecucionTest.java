package autoclicker.servicio;

import autoclicker.modelo.Atajo;
import autoclicker.modelo.ConfiguracionTecleo;
import com.github.kwhat.jnativehook.keyboard.NativeKeyEvent;
import org.junit.jupiter.api.Test;

import java.awt.event.KeyEvent;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Ejecuta sesiones de verdad del autoteclado con controles falsos. */
class TecleadorServiceEjecucionTest {

    private static final Atajo TECLA_A = new Atajo(Atajo.Tipo.TECLA, NativeKeyEvent.VC_A, 0, "A");
    private static final Atajo CTRL_A = new Atajo(Atajo.Tipo.TECLA, NativeKeyEvent.VC_A, Atajo.CTRL, "Ctrl+A");

    private final ControlesFalsos controles = new ControlesFalsos();
    private final Fin fin = new Fin();

    private TecleadorService servicio() {
        TecleadorService s = new TecleadorService(controles, monitor -> () -> true);
        s.setListener(fin);
        return s;
    }

    @Test
    void pulsaLasVecesPedidasYNoDejaLaTeclaPresionada() throws Exception {
        servicio().iniciar(new ConfiguracionTecleo(TECLA_A, 20, 4, 0));

        assertEquals("Terminado — 4 pulsaciones", fin.esperar());
        assertEquals(4, controles.contar("tecla+ " + KeyEvent.VK_A));
        assertEquals(4, controles.contar("tecla- " + KeyEvent.VK_A));
        assertFalse(controles.hayAlgoPresionado());
    }

    @Test
    void unaCombinacionPresionaElModificadorAntesYLoSueltaDespues() throws Exception {
        servicio().iniciar(new ConfiguracionTecleo(CTRL_A, 20, 1, 0));
        fin.esperar();

        assertEquals(List.of(
                "tecla+ " + KeyEvent.VK_CONTROL,
                "tecla+ " + KeyEvent.VK_A,
                "tecla- " + KeyEvent.VK_A,
                "tecla- " + KeyEvent.VK_CONTROL), controles.acciones());
    }

    @Test
    void alDetenerAMitadNingunaTeclaQuedaPresionada() throws Exception {
        TecleadorService s = servicio();
        s.iniciar(new ConfiguracionTecleo(CTRL_A, 40, 0, 0));
        Thread.sleep(150);
        s.detener();

        assertTrue(fin.esperar().startsWith("Detenido — "));
        assertTrue(controles.contar("tecla+") > 0);
        assertFalse(controles.hayAlgoPresionado());
    }

    private static final Atajo TECLA_D = new Atajo(Atajo.Tipo.TECLA, NativeKeyEvent.VC_D, 0, "D");
    private static final Atajo TECLA_W = new Atajo(Atajo.Tipo.TECLA, NativeKeyEvent.VC_W, 0, "W");

    @Test
    void alAlternarPulsaUnaTeclaDistintaCadaVez() throws Exception {
        servicio().iniciar(new ConfiguracionTecleo(TECLA_A, 20, 5, 0)
                .conModo(ConfiguracionTecleo.Modo.ALTERNAR, List.of(TECLA_D)));
        assertEquals("Terminado — 5 pulsaciones", fin.esperar());

        List<String> presionadas = controles.acciones().stream().filter(a -> a.startsWith("tecla+")).toList();
        assertEquals(List.of("tecla+ " + KeyEvent.VK_A, "tecla+ " + KeyEvent.VK_D, "tecla+ " + KeyEvent.VK_A,
                "tecla+ " + KeyEvent.VK_D, "tecla+ " + KeyEvent.VK_A), presionadas);
        assertFalse(controles.hayAlgoPresionado());
    }

    @Test
    void mantenerDejaLaTeclaApretadaHastaDetener() throws Exception {
        TecleadorService s = servicio();
        s.iniciar(new ConfiguracionTecleo(TECLA_W, 20, 0, 0).conModo(ConfiguracionTecleo.Modo.MANTENER, List.of()));
        Thread.sleep(200);
        assertEquals(1, controles.contar("tecla+ " + KeyEvent.VK_W), "se presiona una sola vez");
        assertTrue(controles.hayAlgoPresionado());

        s.detener();
        assertEquals("Detenido — tecla soltada", fin.esperar());
        assertFalse(controles.hayAlgoPresionado());
    }
}
