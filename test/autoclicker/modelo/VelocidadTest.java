package autoclicker.modelo;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class VelocidadTest {

    @Test
    void escalaLosTiemposSegunLaVelocidad() {
        assertEquals(2000, Velocidad.LENTA.escalar(1000));
        assertEquals(1000, Velocidad.NORMAL.escalar(1000));
        assertEquals(500, Velocidad.RAPIDA.escalar(1000));
        assertEquals(250, Velocidad.MUY_RAPIDA.escalar(1000));
        assertEquals(3, Velocidad.MUY_RAPIDA.escalar(10));   // se redondea
    }

    @Test
    void unNombreDesconocidoONuloEsNormal() {
        assertEquals(Velocidad.RAPIDA, Velocidad.desde("RAPIDA"));
        assertEquals(Velocidad.NORMAL, Velocidad.desde("TURBO"));
        assertEquals(Velocidad.NORMAL, Velocidad.desde(null));
    }
}
