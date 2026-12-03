package autoclicker.servicio;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class VariacionTest {

    @Test
    void sinVariacionDejaElValorIgual() {
        assertEquals(1_000, Variacion.aplicar(1_000, 0, 10, () -> 0.99));
    }

    @Test
    void variaHastaElPorcentajeHaciaAmbosLados() {
        assertEquals(900, Variacion.aplicar(1_000, 10, 0, () -> 0.0));
        assertEquals(1_000, Variacion.aplicar(1_000, 10, 0, () -> 0.5));
        assertEquals(1_100, Variacion.aplicar(1_000, 10, 0, () -> 1.0));
        for (int i = 0; i < 1_000; i++) {
            long v = Variacion.aplicar(1_000, 25, 0);
            assertTrue(v >= 750 && v <= 1_250, "fuera de rango: " + v);
        }
    }

    @Test
    void nuncaBajaDelMinimoNiPasaDelMaximoPermitido() {
        assertEquals(10, Variacion.aplicar(11, 25, 10, () -> 0.0));
        assertEquals(500, Variacion.aplicar(1_000, 90, 0, () -> 0.0), "el porcentaje se limita a 50");
    }
}
