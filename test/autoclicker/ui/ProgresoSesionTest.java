package autoclicker.ui;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ProgresoSesionTest {

    @Test
    void conRepeticionesSeSabeCuantoFalta() {
        ProgresoSesion p = ProgresoSesion.calcular(25, 100, 100, 2_500, 0);
        assertEquals(0.25, p.fraccion(), 1e-9);
        assertEquals(7_500, p.restanteMs());
        assertEquals("Clicando... 25 / 100 clics  ·  faltan 8 s", p.texto("Clicando...", 25, 100, "clics", 2_500));
    }

    @Test
    void sinRepeticionesNiLimiteMuestraCuantoLleva() {
        ProgresoSesion p = ProgresoSesion.calcular(42, 0, 100, 65_000, 0);
        assertEquals(-1, p.fraccion());
        assertEquals(-1, p.restanteMs());
        assertEquals("Clicando... 42 clics  ·  1 min 05 s", p.texto("Clicando...", 42, 0, "clics", 65_000));
    }

    @Test
    void conLimiteDeTiempoMandaLoQueTermineAntes() {
        // 1000 clics cada 1 s tardarían ~16 min, pero el límite es de 2 min
        ProgresoSesion p = ProgresoSesion.calcular(30, 1000, 1000, 30_000, 2);
        assertEquals(90_000, p.restanteMs());
        assertEquals(0.25, p.fraccion(), 1e-9);

        // 10 clics cada 1 s terminan antes que el límite de 5 min
        ProgresoSesion q = ProgresoSesion.calcular(5, 10, 1000, 5_000, 5);
        assertEquals(5_000, q.restanteMs());
        assertEquals(0.5, q.fraccion(), 1e-9);
    }

    @Test
    void soloConLimiteDeTiempo() {
        ProgresoSesion p = ProgresoSesion.calcular(0, 0, 0, 45_000, 1);
        assertEquals(0.75, p.fraccion(), 1e-9);
        assertEquals("faltan 15 s", p.cola(45_000));
    }

    @Test
    void elTiempoSeEscribeComoSeLee() {
        assertEquals("0 s", ProgresoSesion.tiempo(0));
        assertEquals("1 s", ProgresoSesion.tiempo(1));          // lo que falta se redondea hacia arriba
        assertEquals("59 s", ProgresoSesion.tiempo(59_000));
        assertEquals("2 min 00 s", ProgresoSesion.tiempo(120_000));
        assertEquals("1 h 01 min", ProgresoSesion.tiempo(3_660_000));
    }
}
