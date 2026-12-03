package autoclicker.servicio;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CronometroTest {

    private static final long MIN = 60_000_000_000L;
    private static final long T0 = 5_000_000_000L;

    @Test
    void duranteLaCuentaRegresivaNoLlevaTiempo() {
        Cronometro c = new Cronometro();
        c.reiniciar();
        assertEquals(-1, c.milisegundos(T0));
    }

    @Test
    void cuentaDesdeQueEmpieza() {
        Cronometro c = new Cronometro();
        c.empezar(0, T0);
        assertEquals(1_500, c.milisegundos(T0 + 1_500_000_000L));
    }

    @Test
    void sinLimiteNuncaSeCumpleNiAcortaLasEsperas() {
        Cronometro c = new Cronometro();
        c.empezar(0, T0);
        assertFalse(c.seCumplio(T0 + 100 * MIN));
        assertEquals(T0 + 100 * MIN, c.sinPasarDelLimite(T0 + 100 * MIN));
        assertFalse(c.terminoPorTiempo());
    }

    @Test
    void conLimiteSeCumpleAlPasarElTiempoYAcortaLaUltimaEspera() {
        Cronometro c = new Cronometro();
        c.empezar(2, T0);
        assertFalse(c.seCumplio(T0 + 2 * MIN - 1));
        assertEquals(T0 + 2 * MIN, c.sinPasarDelLimite(T0 + 3 * MIN));
        assertEquals(T0 + MIN, c.sinPasarDelLimite(T0 + MIN));
        assertTrue(c.seCumplio(T0 + 2 * MIN));
        assertTrue(c.terminoPorTiempo());

        c.reiniciar();
        assertFalse(c.terminoPorTiempo());
    }
}
