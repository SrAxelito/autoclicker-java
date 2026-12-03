package autoclicker.persistencia;

import autoclicker.modelo.EventoMacro.PresionBoton;
import autoclicker.modelo.EventoMacro.SueltaBoton;
import autoclicker.modelo.Grabacion;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UltimaGrabacionRepositoryTest {

    private static final Instant FECHA = Instant.parse("2026-12-02T20:15:00Z");
    private static final Grabacion CLIC = new Grabacion(List.of(
            new PresionBoton(0, 1, 5, 5), new SueltaBoton(30, 1, 5, 5)), 30);

    @Test
    void recuerdaUnaGrabacionHechaEnLaPestana(@TempDir Path carpeta) throws IOException {
        UltimaGrabacionRepository memoria = new UltimaGrabacionRepository(carpeta.resolve("grabaciones"));

        memoria.guardar("mouse", CLIC, null, FECHA);

        UltimaGrabacionRepository.Recordada r = memoria.cargar("mouse").orElseThrow();
        assertEquals(CLIC, r.grabacion());
        assertNull(r.archivo());
        assertFalse(r.fueCargada());
        assertEquals(FECHA, r.fecha());
    }

    @Test
    void recuerdaDeQueArchivoSeCargo(@TempDir Path carpeta) throws IOException {
        UltimaGrabacionRepository memoria = new UltimaGrabacionRepository(carpeta);

        memoria.guardar("completo", CLIC, "rutina ñandú.json", FECHA);

        UltimaGrabacionRepository.Recordada r = memoria.cargar("completo").orElseThrow();
        assertTrue(r.fueCargada());
        assertEquals("rutina ñandú.json", r.archivo());
    }

    @Test
    void cadaPestanaTieneLaSuyaYLaNuevaReemplazaALaAnterior(@TempDir Path carpeta) throws IOException {
        UltimaGrabacionRepository memoria = new UltimaGrabacionRepository(carpeta);
        Grabacion otra = new Grabacion(CLIC.eventos(), 999);

        memoria.guardar("mouse", CLIC, null, FECHA);
        memoria.guardar("teclado", otra, null, FECHA);
        memoria.guardar("mouse", otra, "x.json", FECHA);

        assertEquals(otra, memoria.cargar("mouse").orElseThrow().grabacion());
        assertEquals("x.json", memoria.cargar("mouse").orElseThrow().archivo());
        assertEquals(otra, memoria.cargar("teclado").orElseThrow().grabacion());
        assertFalse(Files.exists(carpeta.resolve("mouse.json.tmp")));
    }

    @Test
    void sinNadaGuardadoNoHayGrabacion(@TempDir Path carpeta) {
        assertTrue(new UltimaGrabacionRepository(carpeta.resolve("no-existe")).cargar("mouse").isEmpty());
    }

    @Test
    void unArchivoDanadoSeIgnora(@TempDir Path carpeta) throws IOException {
        Files.writeString(carpeta.resolve("mouse.json"), "{ esto no es una grabación");
        assertTrue(new UltimaGrabacionRepository(carpeta).cargar("mouse").isEmpty());
    }

    @Test
    void sinElArchivoDeDatosUsaLaFechaDelArchivo(@TempDir Path carpeta) throws IOException {
        UltimaGrabacionRepository memoria = new UltimaGrabacionRepository(carpeta);
        memoria.guardar("mouse", CLIC, null, FECHA);
        Files.delete(carpeta.resolve("mouse.properties"));

        UltimaGrabacionRepository.Recordada r = memoria.cargar("mouse").orElseThrow();
        assertEquals(CLIC, r.grabacion());
        assertNull(r.archivo());
    }

    @Test
    void noAceptaClavesQueSalganDeLaCarpeta(@TempDir Path carpeta) {
        UltimaGrabacionRepository memoria = new UltimaGrabacionRepository(carpeta);
        assertThrows(IllegalArgumentException.class, () -> memoria.cargar("../otra"));
        assertThrows(IllegalArgumentException.class, () -> memoria.guardar("Mouse X", CLIC, null, FECHA));
    }
}
