package autoclicker.ui;

import autoclicker.modelo.Paso;
import autoclicker.modelo.Rutina;
import autoclicker.servicio.AtajoService;
import com.github.kwhat.jnativehook.keyboard.NativeKeyEvent;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PanelAntiAfkTest {

    @Test
    void moverCamaraVuelveAlMismoSitioYLuegoEspera() {
        Rutina r = PanelAntiAfk.rutinaPara(PanelAntiAfk.Accion.CAMARA, 120_000, null);
        assertTrue(r.esInfinita());
        int suma = r.pasos().stream().filter(p -> p instanceof Paso.MoverMouse).mapToInt(p -> ((Paso.MoverMouse) p).x()).sum();
        assertEquals(0, suma, "la cámara queda donde estaba");
        assertEquals(new Paso.Esperar(120_000), r.pasos().get(r.pasos().size() - 1));
    }

    @Test
    void cadaAccionPulsaLoQueDice() {
        Rutina saltar = PanelAntiAfk.rutinaPara(PanelAntiAfk.Accion.SALTAR, 60_000, null);
        assertEquals(new Paso.Tecla(AtajoService.tecla(NativeKeyEvent.VC_SPACE)), saltar.pasos().get(0));

        Rutina paso = PanelAntiAfk.rutinaPara(PanelAntiAfk.Accion.PASO, 60_000, null);
        assertInstanceOf(Paso.MantenerTecla.class, paso.pasos().get(0));
        assertInstanceOf(Paso.MantenerTecla.class, paso.pasos().get(1));

        var f = AtajoService.tecla(NativeKeyEvent.VC_F);
        assertEquals(List.of(new Paso.Tecla(f), new Paso.Esperar(60_000)),
                PanelAntiAfk.rutinaPara(PanelAntiAfk.Accion.TECLA, 60_000, f).pasos());
    }

    @Test
    void elIntervaloTieneUnMinimo() {
        Rutina r = PanelAntiAfk.rutinaPara(PanelAntiAfk.Accion.SALTAR, 0, null);
        Paso ultimo = r.pasos().get(r.pasos().size() - 1);
        assertFalse(((Paso.Esperar) ultimo).ms() < 1_000);
    }

    @Test
    void lasPlantillasDeRutinasSonValidas() {
        List<Rutina> ejemplos = PlantillasRutinas.ejemplos();
        assertEquals(3, ejemplos.size());
        ejemplos.forEach(e -> assertFalse(e.pasos().isEmpty()));
    }
}
