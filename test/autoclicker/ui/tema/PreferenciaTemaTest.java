package autoclicker.ui.tema;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PreferenciaTemaTest {

    @Test
    void sistemaSigueAlModoDelEquipo() {
        assertEquals(TemaVisual.OSCURO, PreferenciaTema.SISTEMA.resolver(true));
        assertEquals(TemaVisual.CLARO, PreferenciaTema.SISTEMA.resolver(false));
    }

    @Test
    void claroYOscuroNoDependenDelEquipo() {
        assertEquals(TemaVisual.CLARO, PreferenciaTema.CLARO.resolver(true));
        assertEquals(TemaVisual.OSCURO, PreferenciaTema.OSCURO.resolver(false));
    }

    @Test
    void laPrimeraVezSigueAlSistemaYLasGuardadasSeRespetan() {
        assertEquals(PreferenciaTema.SISTEMA, PreferenciaTema.desde(null));
        assertEquals(PreferenciaTema.OSCURO, PreferenciaTema.desde("OSCURO"));
        assertEquals(PreferenciaTema.CLARO, PreferenciaTema.desde("CLARO"));
        assertEquals(PreferenciaTema.CLARO, PreferenciaTema.desde("ROSA"));
    }

    @Test
    void leeElRegistroDeWindows() {
        String oscuro = "\r\nHKEY_CURRENT_USER\\Software\\Microsoft\\Windows\\CurrentVersion\\Themes\\Personalize\r\n"
                + "    AppsUseLightTheme    REG_DWORD    0x0\r\n";
        String claro = "    AppsUseLightTheme    REG_DWORD    0x1\n";
        assertTrue(ModoOscuroSistema.esOscuroEnWindows(oscuro));
        assertFalse(ModoOscuroSistema.esOscuroEnWindows(claro));
        assertFalse(ModoOscuroSistema.esOscuroEnWindows("ERROR: El sistema no pudo encontrar la clave"));
    }
}
