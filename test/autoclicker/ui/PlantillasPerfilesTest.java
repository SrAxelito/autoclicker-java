package autoclicker.ui;

import autoclicker.modelo.BotonMouse;
import autoclicker.modelo.ConfiguracionClics;
import autoclicker.persistencia.PreferenciasEnMemoria;
import autoclicker.persistencia.PreferenciasRepository;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PlantillasPerfilesTest {

    private static final ConfiguracionClics PREDETERMINADA = new ConfiguracionClics(100, 0, 3, BotonMouse.IZQUIERDO, false);

    @Test
    void cadaPlantillaSeAplicaYDejaAjustesValidos() {
        Set<String> nombres = new HashSet<>();
        for (PlantillasPerfiles.Plantilla p : PlantillasPerfiles.todas()) {
            assertTrue(nombres.add(p.nombre()), "nombres repetidos");
            assertFalse(p.descripcion().isBlank());
            PreferenciasRepository prefs = new PreferenciasRepository(new PreferenciasEnMemoria());
            prefs.guardarTema("OSCURO");
            p.aplicar().accept(prefs);
            assertFalse(prefs.exportar().isEmpty());
            assertEquals("OSCURO", prefs.cargarTema().orElseThrow(), "no toca lo que no es suyo");
        }
    }

    @Test
    void clicsRapidosCambiaElIntervalo() {
        PreferenciasRepository prefs = new PreferenciasRepository(new PreferenciasEnMemoria());
        PlantillasPerfiles.todas().get(0).aplicar().accept(prefs);
        assertEquals(25, prefs.cargarConfiguracionClics(PREDETERMINADA).intervaloMs());
    }

    @Test
    void afkSeguroActivaLaPausaAlUsarElPc() {
        PreferenciasRepository prefs = new PreferenciasRepository(new PreferenciasEnMemoria());
        PlantillasPerfiles.todas().stream().filter(p -> p.nombre().equals("AFK seguro")).findFirst().orElseThrow()
                .aplicar().accept(prefs);
        assertTrue(prefs.cargarPausaAlVolver());
        assertEquals("SALTAR", prefs.cargarTexto("antiafk.accion").orElseThrow());
    }
}
