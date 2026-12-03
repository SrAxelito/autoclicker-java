package autoclicker.ui.componentes;

import autoclicker.ui.componentes.CampoIntervalo.Unidad;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class CampoIntervaloTest {

    @Test
    void eligeLaUnidadMasComodaSinPerderPrecision() {
        assertEquals(Unidad.MS, Unidad.mejorPara(100));
        assertEquals(Unidad.MS, Unidad.mejorPara(1_500));
        assertEquals(Unidad.S, Unidad.mejorPara(2_000));
        assertEquals(Unidad.S, Unidad.mejorPara(90_000));
        assertEquals(Unidad.MIN, Unidad.mejorPara(300_000));
    }

    @Test
    void convierteAlValorDeCadaUnidadDentroDeSusLimites() {
        assertEquals(1, Unidad.S.valorPara(500, 10));        // 0,5 s se redondea a 1
        assertEquals(10, Unidad.MS.valorPara(3, 10));         // nunca menos del mínimo
        assertEquals(600_000, Unidad.MS.valorPara(5_000_000, 10));
        assertEquals(1_440, Unidad.MIN.valorPara(Long.MAX_VALUE / 2, 10));
    }

    @Test
    void cincoMinutosSeEscribenComo5Min() {
        CampoIntervalo campo = new CampoIntervalo(100, 10);
        campo.setMilisegundos(300_000, Unidad.MIN);
        assertEquals(Unidad.MIN, campo.getUnidad());
        assertEquals(300_000, campo.getMilisegundos());
    }

    @Test
    void siNoSePuedeEscribirExactoEnLaUnidadPedidaUsaOtra() {
        CampoIntervalo campo = new CampoIntervalo(100, 10);
        campo.setMilisegundos(1_500, Unidad.S);
        assertEquals(Unidad.MS, campo.getUnidad());
        assertEquals(1_500, campo.getMilisegundos());

        campo.setMilisegundos(1_800_000, Unidad.MS);   // 30 min no cabe en ms
        assertEquals(Unidad.MIN, campo.getUnidad());
        assertEquals(1_800_000, campo.getMilisegundos());
    }

    @Test
    void sinUnidadGuardadaUsaLaMasComoda() {
        CampoIntervalo campo = new CampoIntervalo(100, 10);
        campo.setMilisegundos(60_000, null);
        assertEquals(Unidad.MIN, campo.getUnidad());
    }

    @Test
    void asegurarMinimoSubeElIntervaloSoloSiHaceFalta() {
        CampoIntervalo campo = new CampoIntervalo(10, 10);
        campo.asegurarMinimo(20);
        assertEquals(20, campo.getMilisegundos());

        campo.setMilisegundos(5_000, Unidad.S);
        campo.asegurarMinimo(20);
        assertEquals(5_000, campo.getMilisegundos());
    }

    @Test
    void unaUnidadDesconocidaEsNula() {
        assertEquals(Unidad.S, Unidad.desde("S"));
        assertNull(Unidad.desde("HORAS"));
        assertNull(Unidad.desde(null));
    }
}
