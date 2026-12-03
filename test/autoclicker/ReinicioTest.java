package autoclicker;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ReinicioTest {

    @Test
    void conElLanzadorInstaladoBastaSuRuta() {
        assertEquals(List.of("C:\\Program Files\\AutoClicker\\AutoClicker.exe"),
                Reinicio.comando(Optional.of("C:\\Program Files\\AutoClicker\\AutoClicker.exe"), Optional.empty(), "app.jar"));
    }

    @Test
    void conJavaRepiteLosArgumentosQueTenia() {
        assertEquals(List.of("/usr/bin/java", "-cp", "x.jar", "autoclicker.Main"),
                Reinicio.comando(Optional.of("/usr/bin/java"),
                        Optional.of(new String[]{"-cp", "x.jar", "autoclicker.Main"}), "otro"));
    }

    @Test
    void conJavaSinArgumentosLosArmaConElClasspath() {
        assertEquals(List.of("C:\\jdk\\bin\\javaw.exe", "-cp", "a.jar;b.jar", "autoclicker.Main"),
                Reinicio.comando(Optional.of("C:\\jdk\\bin\\javaw.exe"), Optional.empty(), "a.jar;b.jar"));
    }

    @Test
    void sinEjecutableNoHayComando() {
        assertTrue(Reinicio.comando(Optional.empty(), Optional.empty(), "x").isEmpty());
    }
}
