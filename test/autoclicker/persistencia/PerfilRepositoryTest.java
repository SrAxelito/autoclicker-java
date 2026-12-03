package autoclicker.persistencia;

import autoclicker.modelo.BotonMouse;
import autoclicker.modelo.ConfiguracionClics;
import autoclicker.persistencia.PerfilRepository.Perfil;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Properties;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PerfilRepositoryTest {

    private static Properties ajustes(String... claveValor) {
        Properties p = new Properties();
        for (int i = 0; i < claveValor.length; i += 2) p.setProperty(claveValor[i], claveValor[i + 1]);
        return p;
    }

    @Test
    void guardaListaYCargaPorNombre(@TempDir Path carpeta) throws IOException {
        PerfilRepository repo = new PerfilRepository(carpeta);
        repo.guardar(new Perfil("Minecraft", ajustes("clics.intervaloMs", "50")));
        repo.guardar(new Perfil("albion: pesca", ajustes("tema", "OSCURO", "nombre.raro", "ñ = á")));

        assertEquals(List.of("albion: pesca", "Minecraft"), repo.listar());
        Perfil leido = repo.cargar("albion: pesca").orElseThrow();
        assertEquals("ñ = á", leido.ajustes().getProperty("nombre.raro"));
        assertFalse(leido.ajustes().containsKey(PerfilRepository.CLAVE_NOMBRE), "las claves del archivo no son ajustes");
    }

    @Test
    void guardarConElMismoNombreReemplaza(@TempDir Path carpeta) throws IOException {
        PerfilRepository repo = new PerfilRepository(carpeta);
        repo.guardar(new Perfil("A", ajustes("x", "1")));
        repo.guardar(new Perfil("A", ajustes("x", "2")));
        assertEquals(List.of("A"), repo.listar());
        assertEquals("2", repo.cargar("A").orElseThrow().ajustes().getProperty("x"));
        repo.borrar("A");
        assertTrue(repo.listar().isEmpty());
    }

    @Test
    void exportaEImportaUnArchivoSuelto(@TempDir Path carpeta) throws IOException {
        Path archivo = carpeta.resolve("para un amigo.perfil");
        PerfilRepository.exportar(new Perfil("Farmeo", ajustes("tecleo.intervaloMs", "1000")), archivo);
        Perfil importado = PerfilRepository.importar(archivo);
        assertEquals("Farmeo", importado.nombre());
        assertEquals("1000", importado.ajustes().getProperty("tecleo.intervaloMs"));
    }

    @Test
    void noImportaArchivosQueNoSonPerfiles(@TempDir Path carpeta) throws IOException {
        Path otro = carpeta.resolve("otro.perfil");
        Files.writeString(otro, "clics.intervaloMs=10\n");
        assertThrows(IOException.class, () -> PerfilRepository.importar(otro));
        assertThrows(IOException.class, () -> PerfilRepository.importar(carpeta.resolve("no-existe.perfil")));
    }

    @Test
    void lasPreferenciasSeExportanYSeReemplazan() {
        PreferenciasRepository prefs = new PreferenciasRepository(new PreferenciasEnMemoria());
        prefs.guardarConfiguracionClics(new ConfiguracionClics(77, 5, 2, BotonMouse.DERECHO, true));
        prefs.guardarTema("OSCURO");
        prefs.guardarUltimaCarpeta("/home/alguien");
        Properties exportado = prefs.exportar();
        assertEquals("77", exportado.getProperty("clics.intervaloMs"));
        assertFalse(exportado.containsKey("archivos.ultimaCarpeta"), "la carpeta es solo de este PC");

        PreferenciasRepository otro = new PreferenciasRepository(new PreferenciasEnMemoria());
        otro.guardarTema("CLARO");
        otro.guardarMinimizarABandeja(false);
        otro.guardarUltimaCarpeta("/mi/carpeta");
        otro.reemplazarCon(exportado);

        assertEquals("OSCURO", otro.cargarTema().orElseThrow());
        ConfiguracionClics c = otro.cargarConfiguracionClics(new ConfiguracionClics(100, 0, 3, BotonMouse.IZQUIERDO, false));
        assertEquals(77, c.intervaloMs());
        assertEquals(BotonMouse.DERECHO, c.boton());
        assertTrue(otro.cargarMinimizarABandeja(), "lo que no estaba en el perfil vuelve a su valor por defecto");
        assertEquals("/mi/carpeta", otro.cargarUltimaCarpeta().orElseThrow());
    }

    @Test
    void aplicarNoBorraLoDemas() {
        PreferenciasRepository prefs = new PreferenciasRepository(new PreferenciasEnMemoria());
        prefs.guardarTema("OSCURO");
        prefs.aplicar(ajustes("clics.intervaloMs", "40"));
        assertEquals("OSCURO", prefs.cargarTema().orElseThrow());
        assertEquals("40", prefs.exportar().getProperty("clics.intervaloMs"));
    }
}
