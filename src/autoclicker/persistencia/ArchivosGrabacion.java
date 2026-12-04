package autoclicker.persistencia;

import autoclicker.modelo.TipoGrabacion;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Dónde y con qué nombre se guardan las grabaciones, y cuáles son las
 * recientes. Sin interfaz: lo usa la pestaña de grabación.
 */
public final class ArchivosGrabacion {

    public static final String EXTENSION = ".json";
    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("yyyy-MM-dd HH.mm");
    private static final Pattern TIPO = Pattern.compile("\"tipo\"\\s*:\\s*\"([A-Z]+)\"");
    private static final Pattern DURACION = Pattern.compile("\"duracionMs\"\\s*:\\s*(\\d+)");
    /** Para la lista de recientes basta el principio del archivo (versión, tipo y duración van primero). */
    private static final int BYTES_CABECERA = 512;

    private ArchivosGrabacion() { }

    /** Una grabación guardada, para el menú de recientes. */
    public record Reciente(Path ruta, String nombre, long duracionMs, TipoGrabacion tipo, Instant modificado) { }

    /** La carpeta de grabaciones si no se eligió otra: Documentos/AutoClicker/Grabaciones. */
    public static Path carpetaPredeterminada(Path documentos) {
        return documentos.resolve("AutoClicker").resolve("Grabaciones");
    }

    /** "Mouse y teclado 2026-12-03 22.03.json": la pestaña y cuándo se grabó. */
    public static String nombreSugerido(TipoGrabacion tipo, Instant cuando, ZoneId zona) {
        String que = switch (tipo) {
            case MOUSE -> "Mouse";
            case TECLADO -> "Teclado";
            case COMPLETA -> "Mouse y teclado";
        };
        return que + " " + FECHA.format(cuando.atZone(zona)) + EXTENSION;
    }

    /** Le agrega ".json" si no lo tiene. */
    public static Path conExtension(Path archivo) {
        String nombre = archivo.getFileName().toString();
        return nombre.toLowerCase(java.util.Locale.ROOT).endsWith(EXTENSION)
                ? archivo : archivo.resolveSibling(nombre + EXTENSION);
    }

    /** El mismo nombre si está libre; si no, "Nombre (2).json", "Nombre (3).json"… */
    public static Path libre(Path deseado) {
        if (!Files.exists(deseado)) return deseado;
        String nombre = deseado.getFileName().toString();
        int punto = nombre.lastIndexOf('.');
        String base = (punto > 0) ? nombre.substring(0, punto) : nombre;
        String ext = (punto > 0) ? nombre.substring(punto) : "";
        for (int n = 2; ; n++) {
            Path otro = deseado.resolveSibling(base + " (" + n + ")" + ext);
            if (!Files.exists(otro)) return otro;
        }
    }

    /**
     * Dónde abrir la ventana de elegir archivo: la última carpeta usada (si se
     * eligió así y todavía existe) o la asignada.
     */
    public static Path carpetaParaElegir(boolean usarUltima, Optional<Path> ultima, Path asignada) {
        if (usarUltima && ultima.isPresent() && Files.isDirectory(ultima.get())) return ultima.get();
        return asignada;
    }

    /**
     * Las grabaciones más nuevas de esas carpetas que sirven en la pestaña:
     * las de su tipo, las de mouse y teclado juntos, y las de la versión 1 (sin tipo).
     */
    public static List<Reciente> recientes(Collection<Path> carpetas, TipoGrabacion pestana, int maximo) {
        List<Reciente> todas = new ArrayList<>();
        Set<Path> vistas = new LinkedHashSet<>();
        for (Path carpeta : carpetas) {
            if (carpeta == null || !Files.isDirectory(carpeta)) continue;
            try (DirectoryStream<Path> archivos = Files.newDirectoryStream(carpeta, "*" + EXTENSION)) {
                for (Path a : archivos) {
                    if (!vistas.add(a.toAbsolutePath().normalize())) continue;
                    leerCabecera(a).filter(r -> sirve(r.tipo(), pestana)).ifPresent(todas::add);
                }
            } catch (IOException e) {
                // Carpeta sin permiso o desconectada: se omite
            }
        }
        todas.sort(Comparator.comparing(Reciente::modificado).reversed());
        return todas.subList(0, Math.min(maximo, todas.size()));
    }

    static boolean sirve(TipoGrabacion delArchivo, TipoGrabacion pestana) {
        return delArchivo == null || delArchivo == pestana || delArchivo == TipoGrabacion.COMPLETA
                || pestana == TipoGrabacion.COMPLETA;
    }

    private static Optional<Reciente> leerCabecera(Path archivo) {
        try (InputStream in = Files.newInputStream(archivo)) {
            String inicio = new String(in.readNBytes(BYTES_CABECERA), StandardCharsets.UTF_8);
            Matcher d = DURACION.matcher(inicio);
            if (!inicio.trim().startsWith("{") || !d.find()) return Optional.empty(); // no es una grabación
            Matcher t = TIPO.matcher(inicio);
            TipoGrabacion tipo = null;
            if (t.find()) {
                try {
                    tipo = TipoGrabacion.valueOf(t.group(1));
                } catch (IllegalArgumentException ignorado) {
                    // tipo desconocido: se trata como versión 1
                }
            }
            String nombre = archivo.getFileName().toString();
            nombre = nombre.substring(0, nombre.length() - EXTENSION.length());
            return Optional.of(new Reciente(archivo, nombre, Long.parseLong(d.group(1)), tipo,
                    Files.getLastModifiedTime(archivo).toInstant()));
        } catch (IOException | NumberFormatException e) {
            return Optional.empty();
        }
    }
}
