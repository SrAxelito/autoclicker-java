package autoclicker.servicio;

import autoclicker.modelo.EventoMacro.MovimientoMouse;
import autoclicker.modelo.Grabacion;
import autoclicker.modelo.Velocidad;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ReproductorServiceTest {

    @Test
    void cadaRepeticionDuraSegunLaVelocidad() {
        Grabacion g = new Grabacion(List.of(new MovimientoMouse(0, 1, 1)), 4000);
        assertEquals(8000, ReproductorService.duracionDeUnaRepeticion(g, Velocidad.LENTA));
        assertEquals(4000, ReproductorService.duracionDeUnaRepeticion(g, Velocidad.NORMAL));
        assertEquals(1000, ReproductorService.duracionDeUnaRepeticion(g, Velocidad.MUY_RAPIDA));
    }

    @Test
    void unaRepeticionNuncaDuraMenosDe50Ms() {
        Grabacion corta = new Grabacion(List.of(new MovimientoMouse(0, 1, 1)), 60);
        assertEquals(50, ReproductorService.duracionDeUnaRepeticion(corta, Velocidad.MUY_RAPIDA));
    }
}
