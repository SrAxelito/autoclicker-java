package autoclicker.ui;

import autoclicker.modelo.Atajo;
import com.github.kwhat.jnativehook.keyboard.NativeKeyEvent;
import org.junit.jupiter.api.Test;

import java.awt.event.KeyEvent;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TeclasDeAtajoTest {

    @Test
    void incluyeLaTeclaYSusModificadores() {
        Atajo ctrlShiftR = new Atajo(Atajo.Tipo.TECLA, NativeKeyEvent.VC_R, Atajo.CTRL | Atajo.SHIFT, "Ctrl+Shift+R");
        assertEquals(Set.of(KeyEvent.VK_R, KeyEvent.VK_CONTROL, KeyEvent.VK_SHIFT), PanelMacro.teclasDe(ctrlShiftR));
    }

    @Test
    void unBotonDelMouseNoTieneTeclas() {
        assertTrue(PanelMacro.teclasDe(new Atajo(Atajo.Tipo.MOUSE, 4, 0, "Botón 4")).isEmpty());
    }
}
