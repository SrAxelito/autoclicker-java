package autoclicker.modelo;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ConfiguracionTecleoTest {

    private static final Atajo TECLA_ESPACIO = new Atajo(Atajo.Tipo.TECLA, 57, 0, "Espacio");
    private static final Atajo BOTON_MOUSE = new Atajo(Atajo.Tipo.MOUSE, 4, 0, "Botón lateral 1");

    @Test
    void aceptaValoresValidos() {
        assertDoesNotThrow(() -> new ConfiguracionTecleo(TECLA_ESPACIO, 10, 0, 0));
        assertDoesNotThrow(() -> new ConfiguracionTecleo(TECLA_ESPACIO, 100, 20, 3));
    }

    @Test
    void ceroRepeticionesSignificaInfinito() {
        assertTrue(new ConfiguracionTecleo(TECLA_ESPACIO, 100, 0, 3).esInfinito());
        assertFalse(new ConfiguracionTecleo(TECLA_ESPACIO, 100, 10, 3).esInfinito());
    }

    @Test
    void rechazaIntervalosMenoresAlMinimo() {
        assertThrows(IllegalArgumentException.class,
                () -> new ConfiguracionTecleo(TECLA_ESPACIO, 9, 0, 0));
        assertThrows(IllegalArgumentException.class,
                () -> new ConfiguracionTecleo(TECLA_ESPACIO, 0, 0, 0));
        assertThrows(IllegalArgumentException.class,
                () -> new ConfiguracionTecleo(TECLA_ESPACIO, -10, 0, 0));
    }

    @Test
    void rechazaRepeticionesOEsperaNegativas() {
        assertThrows(IllegalArgumentException.class,
                () -> new ConfiguracionTecleo(TECLA_ESPACIO, 100, -1, 0));
        assertThrows(IllegalArgumentException.class,
                () -> new ConfiguracionTecleo(TECLA_ESPACIO, 100, 0, -1));
    }

    @Test
    void exigeTeclaNoNula() {
        assertThrows(NullPointerException.class,
                () -> new ConfiguracionTecleo(null, 100, 0, 0));
    }

    @Test
    void rechazaTeclaDeTipoMouse() {
        assertThrows(IllegalArgumentException.class,
                () -> new ConfiguracionTecleo(BOTON_MOUSE, 100, 0, 0));
    }

    @Test
    void constructorSinMonitorUsaTodos() {
        ConfiguracionTecleo config = new ConfiguracionTecleo(TECLA_ESPACIO, 100, 0, 3);
        assertEquals(ConfiguracionClics.TODOS_LOS_MONITORES, config.monitor());
    }

    @Test
    void aceptaMonitoresValidos() {
        assertDoesNotThrow(() -> new ConfiguracionTecleo(TECLA_ESPACIO, 100, 0, 0, -1));
        assertDoesNotThrow(() -> new ConfiguracionTecleo(TECLA_ESPACIO, 100, 0, 0, 0));
        assertDoesNotThrow(() -> new ConfiguracionTecleo(TECLA_ESPACIO, 100, 0, 0, 1));
    }

    @Test
    void rechazaMonitorMenorQueMenosUno() {
        assertThrows(IllegalArgumentException.class,
                () -> new ConfiguracionTecleo(TECLA_ESPACIO, 100, 0, 0, -2));
    }

    @Test
    void alAlternarLasTeclasVanEnOrdenYVuelvenALaPrimera() {
        Atajo a = new Atajo(Atajo.Tipo.TECLA, 30, 0, "A");
        Atajo d = new Atajo(Atajo.Tipo.TECLA, 32, 0, "D");
        Atajo s = new Atajo(Atajo.Tipo.TECLA, 31, 0, "S");
        ConfiguracionTecleo alternar = new ConfiguracionTecleo(a, 100, 0, 0)
                .conModo(ConfiguracionTecleo.Modo.ALTERNAR, List.of(d, s));
        assertEquals(List.of(a, d, s, a), List.of(alternar.teclaDeLaPulsacion(0), alternar.teclaDeLaPulsacion(1),
                alternar.teclaDeLaPulsacion(2), alternar.teclaDeLaPulsacion(3)));

        ConfiguracionTecleo pulsar = alternar.conModo(ConfiguracionTecleo.Modo.PULSAR, List.of(d, s));
        assertEquals(a, pulsar.teclaDeLaPulsacion(1), "sin alternar siempre es la principal");
        assertThrows(IllegalArgumentException.class, () -> alternar.conModo(ConfiguracionTecleo.Modo.ALTERNAR,
                List.of(new Atajo(Atajo.Tipo.MOUSE, 4, 0, "Botón 4"))));
    }
}
