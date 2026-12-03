package autoclicker.modelo;

import java.util.List;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ConfiguracionClicsTest {

    @Test
    void ceroClicsSignificaInfinito() {
        assertTrue(new ConfiguracionClics(100, 0, 3, BotonMouse.IZQUIERDO, false).esInfinito());
        assertFalse(new ConfiguracionClics(100, 25, 3, BotonMouse.IZQUIERDO, false).esInfinito());
    }

    @Test
    void aceptaLosValoresMinimos() {
        assertDoesNotThrow(() -> new ConfiguracionClics(ConfiguracionClics.INTERVALO_MINIMO_MS, 0, 0, BotonMouse.IZQUIERDO, false));
        assertDoesNotThrow(() -> new ConfiguracionClics(ConfiguracionClics.INTERVALO_MINIMO_DOBLE_MS, 0, 0, BotonMouse.CENTRAL, true));
    }

    @Test
    void rechazaIntervalosMenoresAlMinimo() {
        assertThrows(IllegalArgumentException.class,
                () -> new ConfiguracionClics(9, 0, 0, BotonMouse.IZQUIERDO, false));
        assertThrows(IllegalArgumentException.class,
                () -> new ConfiguracionClics(19, 0, 0, BotonMouse.IZQUIERDO, true));
        assertThrows(IllegalArgumentException.class,
                () -> new ConfiguracionClics(0, 0, 0, BotonMouse.IZQUIERDO, false));
    }

    @Test
    void rechazaCantidadesNegativas() {
        assertThrows(IllegalArgumentException.class,
                () -> new ConfiguracionClics(100, -1, 0, BotonMouse.IZQUIERDO, false));
        assertThrows(IllegalArgumentException.class,
                () -> new ConfiguracionClics(100, 0, -1, BotonMouse.IZQUIERDO, false));
    }

    @Test
    void exigeUnBoton() {
        assertThrows(NullPointerException.class,
                () -> new ConfiguracionClics(100, 0, 0, null, false));
    }

    @Test
    void constructorSinMonitorUsaTodos() {
        ConfiguracionClics config = new ConfiguracionClics(100, 0, 3, BotonMouse.IZQUIERDO, false);
        assertEquals(ConfiguracionClics.TODOS_LOS_MONITORES, config.monitor());
    }

    @Test
    void aceptaMonitoresValidos() {
        assertDoesNotThrow(() -> new ConfiguracionClics(100, 0, 0, BotonMouse.IZQUIERDO, false, -1));
        assertDoesNotThrow(() -> new ConfiguracionClics(100, 0, 0, BotonMouse.IZQUIERDO, false, 0));
        assertDoesNotThrow(() -> new ConfiguracionClics(100, 0, 0, BotonMouse.IZQUIERDO, false, 1));
    }

    @Test
    void rechazaMonitorMenorQueMenosUno() {
        assertThrows(IllegalArgumentException.class,
                () -> new ConfiguracionClics(100, 0, 0, BotonMouse.IZQUIERDO, false, -2));
    }

    @Test
    void sinPosicionLosClicsVanAlCursor() {
        ConfiguracionClics config = new ConfiguracionClics(100, 0, 3, BotonMouse.IZQUIERDO, false);
        assertFalse(config.usaPosicionFija());
        assertEquals(null, config.posicion());
    }

    @Test
    void conPosicionUsaElPuntoFijoYConservaLoDemas() {
        ConfiguracionClics base = new ConfiguracionClics(250, 40, 2, BotonMouse.DERECHO, true, 1);
        ConfiguracionClics fija = base.conPosicion(new Posicion(-1280, 300));

        assertTrue(fija.usaPosicionFija());
        assertEquals(new Posicion(-1280, 300), fija.posicion());
        assertEquals(base, fija.conPosicion(null));
    }

    @Test
    void mantenerPresionadoNoSeCombinaConDobleClic() {
        assertThrows(IllegalArgumentException.class,
                () -> new ConfiguracionClics(100, 0, 0, BotonMouse.IZQUIERDO, true, -1, null, true));
        assertDoesNotThrow(() -> new ConfiguracionClics(100, 0, 0, BotonMouse.IZQUIERDO, false, -1, null, true));
    }

    @Test
    void conMantenerQuitaElDobleClicYConservaLoDemas() {
        ConfiguracionClics doble = new ConfiguracionClics(250, 40, 2, BotonMouse.DERECHO, true, 1)
                .conPosicion(new Posicion(5, 6));
        ConfiguracionClics mantenida = doble.conMantener(true);

        assertTrue(mantenida.mantener());
        assertFalse(mantenida.dobleClic());
        assertEquals(new Posicion(5, 6), mantenida.posicion());
        assertEquals(BotonMouse.DERECHO, mantenida.boton());
        assertTrue(mantenida.conPosicion(null).mantener(), "conPosicion conserva mantener");
    }

    @Test
    void elLimiteDeTiempoVaDe0A24Horas() {
        ConfiguracionClics base = new ConfiguracionClics(100, 0, 0, BotonMouse.IZQUIERDO, false);
        assertFalse(base.tieneLimite());
        assertTrue(base.conLimite(30).tieneLimite());
        assertEquals(30, base.conLimite(30).conPosicion(new Posicion(1, 1)).conMantener(true).limiteMinutos());
        assertDoesNotThrow(() -> base.conLimite(ConfiguracionClics.LIMITE_MAXIMO_MINUTOS));
        assertThrows(IllegalArgumentException.class, () -> base.conLimite(-1));
        assertThrows(IllegalArgumentException.class, () -> base.conLimite(ConfiguracionClics.LIMITE_MAXIMO_MINUTOS + 1));
    }

    @Test
    void conVariosPuntosCadaClicVaAlSiguienteYLuegoVuelveAlPrimero() {
        Posicion a = new Posicion(1, 1), b = new Posicion(2, 2), c = new Posicion(3, 3);
        ConfiguracionClics config = new ConfiguracionClics(100, 0, 0, BotonMouse.IZQUIERDO, false)
                .conPuntos(List.of(a, b, c));

        assertEquals(a, config.puntoDelClic(0));
        assertEquals(b, config.puntoDelClic(1));
        assertEquals(c, config.puntoDelClic(2));
        assertEquals(a, config.puntoDelClic(3));
        assertEquals(a, config.posicion(), "el primero es el de mantener presionado");
        assertTrue(config.usaPosicionFija());
    }

    @Test
    void sinPuntosNoHayPuntoDelClic() {
        ConfiguracionClics config = new ConfiguracionClics(100, 0, 0, BotonMouse.IZQUIERDO, false);
        assertEquals(null, config.puntoDelClic(5));
        assertEquals(List.of(), config.puntos());
    }

    @Test
    void comoMuchoVeintePuntos() {
        List<Posicion> veinte = java.util.stream.IntStream.range(0, 20).mapToObj(i -> new Posicion(i, i)).toList();
        ConfiguracionClics base = new ConfiguracionClics(100, 0, 0, BotonMouse.IZQUIERDO, false);
        assertDoesNotThrow(() -> base.conPuntos(veinte));
        List<Posicion> veintiuno = new java.util.ArrayList<>(veinte);
        veintiuno.add(new Posicion(99, 99));
        assertThrows(IllegalArgumentException.class, () -> base.conPuntos(veintiuno));
    }
}
