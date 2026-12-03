package autoclicker.persistencia;

import autoclicker.modelo.Atajo;
import autoclicker.modelo.BotonMouse;
import autoclicker.modelo.Paso;
import autoclicker.modelo.Posicion;
import autoclicker.modelo.Rutina;
import com.github.kwhat.jnativehook.keyboard.NativeKeyEvent;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RutinaRepositoryTest {

    private static final Atajo CTRL_E = new Atajo(Atajo.Tipo.TECLA, NativeKeyEvent.VC_E, Atajo.CTRL, "Ctrl+E");

    private static Rutina completa() {
        return new Rutina("Farmeo / mina: 1", List.of(
                new Paso.Clic(BotonMouse.IZQUIERDO, null, false),
                new Paso.Clic(BotonMouse.DERECHO, new Posicion(-20, 300), true),
                new Paso.MantenerClic(BotonMouse.CENTRAL, 700),
                new Paso.Tecla(CTRL_E),
                new Paso.MantenerTecla(CTRL_E, 1_200),
                new Paso.Esperar(2_500),
                new Paso.MoverMouse(-40, 5, true),
                new Paso.MoverMouse(800, 600, false),
                new Paso.EsperarColor(10, 20, 0x3A7FFF, 25, true, 30_000)), 7);
    }

    @Test
    void guardaYLeeLaMismaRutina(@TempDir Path carpeta) throws IOException {
        RutinaRepository repo = new RutinaRepository(carpeta);
        repo.guardar(completa());

        assertEquals(List.of(completa()), repo.listar());
        assertEquals(completa(), repo.cargar("Farmeo / mina: 1").orElseThrow());
    }

    @Test
    void elNombreDelArchivoNoLlevaCaracteresProhibidos() {
        String archivo = RutinaRepository.nombreDeArchivo("Farmeo / mina: 1");
        assertFalse(archivo.contains("/"));
        assertFalse(archivo.contains(":"));
    }

    @Test
    void borrarQuitaElArchivo(@TempDir Path carpeta) throws IOException {
        RutinaRepository repo = new RutinaRepository(carpeta);
        repo.guardar(completa());
        repo.borrar(completa().nombre());
        assertTrue(repo.listar().isEmpty());
    }

    @Test
    void ignoraArchivosDanados(@TempDir Path carpeta) throws IOException {
        Files.writeString(carpeta.resolve("rota.rutina"), "pasos=7\npaso.0.tipo=NADA\n");
        RutinaRepository repo = new RutinaRepository(carpeta);
        repo.guardar(completa());
        assertEquals(1, repo.listar().size());
    }
}
