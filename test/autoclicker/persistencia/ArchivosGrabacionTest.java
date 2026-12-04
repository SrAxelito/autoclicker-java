package autoclicker.persistencia;

import autoclicker.modelo.EventoMacro;
import autoclicker.modelo.Grabacion;
import autoclicker.modelo.TipoGrabacion;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import java.time.Instant;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ArchivosGrabacionTest {

    private static final Instant LAS_2203 = Instant.parse("2026-12-04T03:03:00Z"); // 22:03 en Bogotá
    private static final ZoneId BOGOTA = ZoneId.of("America/Bogota");

    @Test
    void elNombreSugeridoDiceLaPestanaYLaHora() {
        assertEquals("Mouse y teclado 2026-12-03 22.03.json",
                ArchivosGrabacion.nombreSugerido(TipoGrabacion.COMPLETA, LAS_2203, BOGOTA));
        assertEquals("Teclado 2026-12-03 22.03.json",
                ArchivosGrabacion.nombreSugerido(TipoGrabacion.TECLADO, LAS_2203, BOGOTA));
    }

    @Test
    void agregaLaExtensionYBuscaUnNombreLibre(@TempDir Path dir) throws IOException {
        assertEquals(dir.resolve("farmeo.json"), ArchivosGrabacion.conExtension(dir.resolve("farmeo")));
        assertEquals(dir.resolve("farmeo.JSON"), ArchivosGrabacion.conExtension(dir.resolve("farmeo.JSON")));
        Path a = dir.resolve("Mouse.json");
        assertEquals(a, ArchivosGrabacion.libre(a));
        Files.writeString(a, "{}");
        assertEquals(dir.resolve("Mouse (2).json"), ArchivosGrabacion.libre(a));
        Files.writeString(dir.resolve("Mouse (2).json"), "{}");
        assertEquals(dir.resolve("Mouse (3).json"), ArchivosGrabacion.libre(a));
    }

    @Test
    void abreEnLaUltimaCarpetaSiExisteYSeEligioAsi(@TempDir Path dir) throws IOException {
        Path asignada = dir.resolve("Grabaciones");
        Path ultima = Files.createDirectory(dir.resolve("Otra"));
        assertEquals(ultima, ArchivosGrabacion.carpetaParaElegir(true, Optional.of(ultima), asignada));
        assertEquals(asignada, ArchivosGrabacion.carpetaParaElegir(false, Optional.of(ultima), asignada));
        assertEquals(asignada, ArchivosGrabacion.carpetaParaElegir(true, Optional.empty(), asignada), "primera vez");
        assertEquals(asignada, ArchivosGrabacion.carpetaParaElegir(true, Optional.of(dir.resolve("borrada")), asignada));
        assertEquals(Path.of("Docs", "AutoClicker", "Grabaciones"), ArchivosGrabacion.carpetaPredeterminada(Path.of("Docs")));
    }

    @Test
    void lasRecientesSonLasMasNuevasQueSirvenEnLaPestana(@TempDir Path dir) throws IOException {
        Grabacion g = new Grabacion(List.of(new EventoMacro.MovimientoMouse(0, 1, 1)), 13_300);
        guardar(dir.resolve("vieja.json"), g, TipoGrabacion.MOUSE, 100);
        guardar(dir.resolve("nueva.json"), g, TipoGrabacion.COMPLETA, 300);
        guardar(dir.resolve("de teclado.json"), g, TipoGrabacion.TECLADO, 200);
        Files.writeString(dir.resolve("otra cosa.json"), "[1, 2, 3]");
        Files.writeString(dir.resolve("notas.txt"), "hola");

        List<ArchivosGrabacion.Reciente> mouse = ArchivosGrabacion.recientes(List.of(dir, dir), TipoGrabacion.MOUSE, 10);
        assertEquals(List.of("nueva", "vieja"), mouse.stream().map(ArchivosGrabacion.Reciente::nombre).toList(),
                "sin la de teclado, sin lo que no es grabación y sin repetir la carpeta");
        assertEquals(13_300, mouse.get(0).duracionMs());
        assertEquals(TipoGrabacion.COMPLETA, mouse.get(0).tipo());

        assertEquals(3, ArchivosGrabacion.recientes(List.of(dir), TipoGrabacion.COMPLETA, 10).size());
        assertEquals(1, ArchivosGrabacion.recientes(List.of(dir), TipoGrabacion.COMPLETA, 1).size());
        assertTrue(ArchivosGrabacion.recientes(List.of(dir.resolve("no-existe")), TipoGrabacion.MOUSE, 10).isEmpty());
    }

    @Test
    void lasCarpetasSeRecuerdanPorTipoYNoViajanEnLosPerfiles() {
        PreferenciasRepository prefs = new PreferenciasRepository(new PreferenciasEnMemoria());
        prefs.guardarUltimaCarpeta("C:/viejo"); // la clave de versiones anteriores
        assertEquals("C:/viejo", prefs.cargarUltimaCarpeta("grabaciones").orElseThrow());
        prefs.guardarUltimaCarpeta("perfiles", "C:/perfiles");
        prefs.guardarUltimaCarpeta("grabaciones", "C:/grab");
        assertEquals("C:/grab", prefs.cargarUltimaCarpeta("grabaciones").orElseThrow());
        assertEquals("C:/perfiles", prefs.cargarUltimaCarpeta("perfiles").orElseThrow());
        prefs.guardarCarpetaGrabaciones("D:/Macros");
        assertEquals("D:/Macros", prefs.cargarCarpetaGrabaciones().orElseThrow());
        assertTrue(prefs.exportar().stringPropertyNames().stream().noneMatch(k -> k.startsWith("archivos.")));
        prefs.guardarCarpetaGrabaciones(null);
        assertTrue(prefs.cargarCarpetaGrabaciones().isEmpty());
    }

    private static void guardar(Path ruta, Grabacion g, TipoGrabacion tipo, long segundos) throws IOException {
        GrabacionRepository.guardar(ruta, g, tipo);
        Files.setLastModifiedTime(ruta, FileTime.from(Instant.ofEpochSecond(1_700_000_000L + segundos)));
    }
}
