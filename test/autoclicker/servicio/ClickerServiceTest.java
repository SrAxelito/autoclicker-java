package autoclicker.servicio;

import autoclicker.modelo.BotonMouse;
import autoclicker.modelo.ConfiguracionClics;
import autoclicker.modelo.Posicion;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Prueba el cálculo de las pausas del clic, que no necesita mover el mouse de verdad. */
class ClickerServiceTest {

    private static ConfiguracionClics simple(long intervaloMs) {
        return new ConfiguracionClics(intervaloMs, 0, 0, BotonMouse.IZQUIERDO, false);
    }

    private static ConfiguracionClics doble(long intervaloMs) {
        return new ConfiguracionClics(intervaloMs, 0, 0, BotonMouse.IZQUIERDO, true);
    }

    @Test
    void conIntervalosLargosUsaLasPausasCompletas() {
        assertEquals(10, ClickerService.pausaPresionMs(simple(100)));
        assertEquals(10, ClickerService.pausaPresionMs(simple(600_000)));
        assertEquals(10, ClickerService.pausaPresionMs(doble(1000)));
        assertEquals(40, ClickerService.pausaDobleClicMs(doble(1000)));
    }

    @Test
    void conIntervalosCortosAcortaLaPausaDePresion() {
        assertEquals(5, ClickerService.pausaPresionMs(simple(10)));
        assertEquals(7, ClickerService.pausaPresionMs(simple(14)));
        assertEquals(9, ClickerService.pausaPresionMs(simple(18)));
        assertEquals(10, ClickerService.pausaPresionMs(simple(20)));
    }

    @Test
    void conIntervalosCortosAcortaElDobleClic() {
        assertEquals(5, ClickerService.pausaPresionMs(doble(20)));
        assertEquals(5, ClickerService.pausaDobleClicMs(doble(20)));
        assertEquals(7, ClickerService.pausaPresionMs(doble(28)));
        assertEquals(7, ClickerService.pausaDobleClicMs(doble(28)));
        assertEquals(10, ClickerService.pausaPresionMs(doble(50)));
        assertEquals(12, ClickerService.pausaDobleClicMs(doble(50)));
    }

    @Test
    void paraTodosLosIntervalosValidosLaPresionYLaSeparacionNuncaBajanDeCincoMs() {
        for (long intervalo = ConfiguracionClics.INTERVALO_MINIMO_MS; intervalo <= 2000; intervalo++) {
            assertTrue(ClickerService.pausaPresionMs(simple(intervalo)) >= 5,
                    "intervalo simple " + intervalo + " ms: la presión bajó de 5 ms");
        }
        for (long intervalo = ConfiguracionClics.INTERVALO_MINIMO_DOBLE_MS; intervalo <= 2000; intervalo++) {
            ConfiguracionClics config = doble(intervalo);
            assertTrue(ClickerService.pausaPresionMs(config) >= 5,
                    "intervalo doble " + intervalo + " ms: la presión bajó de 5 ms");
            assertTrue(ClickerService.pausaDobleClicMs(config) >= 5,
                    "intervalo doble " + intervalo + " ms: la separación bajó de 5 ms");
        }
    }

    @Test
    void unClicSimpleNuncaOcupaMasDeLaMitadDelIntervalo() {
        for (long intervalo = ConfiguracionClics.INTERVALO_MINIMO_MS; intervalo <= 2000; intervalo++) {
            long ocupado = ClickerService.pausaPresionMs(simple(intervalo));
            assertTrue(ocupado * 2 <= intervalo, "intervalo de " + intervalo + " ms: el clic ocupa " + ocupado + " ms");
        }
    }

    @Test
    void unDobleClicNuncaOcupaMasDeTresCuartosDelIntervalo() {
        for (long intervalo = ConfiguracionClics.INTERVALO_MINIMO_DOBLE_MS; intervalo <= 2000; intervalo++) {
            ConfiguracionClics config = doble(intervalo);
            long ocupado = 2 * ClickerService.pausaPresionMs(config) + ClickerService.pausaDobleClicMs(config);
            assertTrue(ocupado * 4 <= intervalo * 3, "intervalo de " + intervalo + " ms: el doble clic ocupa " + ocupado + " ms");
        }
    }

    @Test
    void conPuntoFijoNoSeFiltraPorMonitor() {
        ConfiguracionClics conMonitor = new ConfiguracionClics(100, 0, 0, BotonMouse.IZQUIERDO, false, 1);
        assertEquals(1, ClickerService.monitorEfectivo(conMonitor));
        assertEquals(ConfiguracionClics.TODOS_LOS_MONITORES,
                ClickerService.monitorEfectivo(conMonitor.conPosicion(new Posicion(10, 20))));
    }
}
