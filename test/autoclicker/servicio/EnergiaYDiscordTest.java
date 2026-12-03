package autoclicker.servicio;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EnergiaYDiscordTest {

    @Test
    void cadaSistemaTieneSuComando() {
        assertEquals(List.of("shutdown", "/s", "/t", "0"), Energia.comando(Energia.Accion.APAGAR, "Windows 11"));
        assertEquals("rundll32.exe", Energia.comando(Energia.Accion.SUSPENDER, "Windows 10").get(0));
        assertEquals(List.of("pmset", "sleepnow"), Energia.comando(Energia.Accion.SUSPENDER, "Mac OS X"));
        assertEquals(List.of("systemctl", "poweroff"), Energia.comando(Energia.Accion.APAGAR, "Linux"));
        assertTrue(Energia.comando(Energia.Accion.NADA, "Windows 11").isEmpty());
    }

    @Test
    void reconoceLasUrlsDeWebhook() {
        assertTrue(Discord.esUrlValida("https://discord.com/api/webhooks/123456/abc-DEF_9"));
        assertTrue(Discord.esUrlValida(" https://discordapp.com/api/webhooks/1/x "));
        assertFalse(Discord.esUrlValida("http://discord.com/api/webhooks/1/x"), "solo https");
        assertFalse(Discord.esUrlValida("https://evil.com/api/webhooks/1/x"));
        assertFalse(Discord.esUrlValida(null));
    }

    @Test
    void elMensajeSeEscapaComoJson() {
        assertEquals("{\"username\":\"AutoClicker\",\"content\":\"dijo \\\"hola\\\"\\n\\\\fin\"}",
                Discord.json("dijo \"hola\"\n\\fin"));
        assertTrue(Discord.json("x".repeat(5_000)).length() < 2_000);
    }

    @Test
    void conUrlInvalidaNoManda() throws Exception {
        assertFalse(Discord.enviar("no-es-url", "hola").get());
    }
}
