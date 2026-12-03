package autoclicker.ui.tema;

import org.junit.jupiter.api.Test;

import java.awt.Color;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AcentoTest {

    /** Contraste según WCAG 2: 4.5 es lo mínimo para texto normal. */
    static double contraste(Color a, Color b) {
        double x = luz(a);
        double y = luz(b);
        return (Math.max(x, y) + 0.05) / (Math.min(x, y) + 0.05);
    }

    private static double luz(Color c) {
        double[] v = {c.getRed() / 255.0, c.getGreen() / 255.0, c.getBlue() / 255.0};
        for (int i = 0; i < 3; i++) v[i] = v[i] <= 0.03928 ? v[i] / 12.92 : Math.pow((v[i] + 0.055) / 1.055, 2.4);
        return 0.2126 * v[0] + 0.7152 * v[1] + 0.0722 * v[2];
    }

    @Test
    void elTextoSobreCadaAcentoSeLeeEnLosDosTemas() {
        for (Acento a : Acento.values()) {
            for (boolean oscuro : new boolean[]{false, true}) {
                double c = contraste(a.color(oscuro), a.textoEncima(oscuro));
                assertTrue(c >= 4.5, a + (oscuro ? " oscuro" : " claro") + ": contraste " + c);
            }
        }
    }

    @Test
    void cadaAcentoSeDistingueDelFondo() {
        for (Acento a : Acento.values()) {
            assertTrue(contraste(a.color(true), TemaVisual.OSCURO.paleta().fondo()) >= 4.5, a + " sobre fondo oscuro");
            assertTrue(contraste(a.color(false), TemaVisual.CLARO.paleta().fondo()) >= 4.5, a + " sobre fondo claro");
        }
    }

    @Test
    void elTextoDeLosTemasSeLeeSobreSusTarjetas() {
        for (TemaVisual t : TemaVisual.values()) {
            Paleta p = t.paleta();
            assertTrue(contraste(p.texto(), p.tarjeta()) >= 7, t + " texto");
            assertTrue(contraste(p.textoSuave(), p.tarjeta()) >= 4.5, t + " texto suave");
        }
    }

    @Test
    void cambiarElAcentoCambiaLaPaletaSinTocarLosNeutros() {
        Acento antes = Tema.acento();
        try {
            Tema.aplicarAcento(Acento.LIMA);
            boolean oscuro = Tema.actual().esOscuro();
            assertEquals(Acento.LIMA.color(oscuro), Tema.paleta().acento());
            assertEquals(Acento.LIMA.textoEncima(oscuro), Tema.paleta().textoSobreAcento());
            assertEquals(Tema.actual().paleta().fondo(), Tema.paleta().fondo());
        } finally {
            Tema.aplicarAcento(antes);
        }
    }

    @Test
    void unNombreDesconocidoUsaElPredeterminado() {
        assertEquals(Acento.PLATA, Acento.desde(null));
        assertEquals(Acento.PLATA, Acento.desde("MENTA"));
        assertEquals(Acento.ROSA, Acento.desde("ROSA"));
    }
}
