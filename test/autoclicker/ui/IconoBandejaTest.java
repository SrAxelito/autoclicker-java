package autoclicker.ui;

import autoclicker.ui.tema.Tema;
import org.junit.jupiter.api.Test;

import java.awt.Color;
import java.awt.image.BufferedImage;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

class IconoBandejaTest {

    /** Color del centro del punto de la esquina inferior derecha. */
    private static int centroDelPunto(BufferedImage img) {
        return img.getRGB(64 - 15, 64 - 15);
    }

    @Test
    void sinActividadEsElLogoSolo() {
        BufferedImage libre = IconoBandeja.imagen(IconoBandeja.Actividad.LIBRE);
        assertNotEquals(Tema.paleta().exito().getRGB(), centroDelPunto(libre));
    }

    @Test
    void alClicarLlevaUnPuntoVerdeYAlGrabarUnoRojo() {
        assertEquals(Tema.paleta().exito().getRGB(),
                centroDelPunto(IconoBandeja.imagen(IconoBandeja.Actividad.ACTIVO)));
        assertEquals(Tema.paleta().peligro().getRGB(),
                centroDelPunto(IconoBandeja.imagen(IconoBandeja.Actividad.GRABANDO)));
        assertEquals(Color.WHITE.getRGB(),
                IconoBandeja.imagen(IconoBandeja.Actividad.ACTIVO).getRGB(64 - 29, 64 - 15), "aro blanco");
    }
}
