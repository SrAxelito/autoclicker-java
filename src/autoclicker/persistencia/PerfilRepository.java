package autoclicker.persistencia;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.Properties;

/**
 * Perfiles: todos los ajustes guardados con un nombre (por ejemplo, uno por
 * juego). Cada perfil es un archivo {@code .perfil} de texto que también se
 * puede exportar e importar para pasárselo a otra persona.
 */
public final class PerfilRepository {

    public static final String EXTENSION = ".perfil";
    /** Claves propias del archivo, que no son ajustes. */
    static final String CLAVE_NOMBRE = "perfil.nombre";
    static final String CLAVE_FORMATO = "perfil.formato";
    static final String FORMATO = "1";

    private final Path carpeta;

    public PerfilRepository(Path carpeta) {
        this.carpeta = carpeta;
    }

    public static PerfilRepository predeterminado() {
        return new PerfilRepository(CarpetaDatos.usuario().resolve("perfiles"));
    }

    /** Un perfil leído: su nombre y sus ajustes. */
    public record Perfil(String nombre, Properties ajustes) {
        public Perfil {
            if (nombre == null || nombre.isBlank()) throw new IllegalArgumentException("El perfil necesita un nombre.");
            nombre = nombre.trim();
            Properties copia = new Properties();
            copia.putAll(ajustes);
            ajustes = copia;
        }
    }

    /** Los nombres de los perfiles guardados, en orden alfabético. */
    public List<String> listar() {
        List<String> nombres = new ArrayList<>();
        if (!Files.isDirectory(carpeta)) return nombres;
        try (DirectoryStream<Path> archivos = Files.newDirectoryStream(carpeta, "*" + EXTENSION)) {
            for (Path a : archivos) leer(a).ifPresent(p -> nombres.add(p.nombre()));
        } catch (IOException e) {
            return nombres;
        }
        nombres.sort(Comparator.comparing(String::toLowerCase));
        return nombres;
    }

    public Optional<Perfil> cargar(String nombre) {
        return leer(archivoDe(nombre));
    }

    public void guardar(Perfil perfil) throws IOException {
        Files.createDirectories(carpeta);
        escribir(perfil, archivoDe(perfil.nombre()));
    }

    public void borrar(String nombre) throws IOException {
        Files.deleteIfExists(archivoDe(nombre));
    }

    /** Escribe el perfil en un archivo elegido por el usuario. */
    public static void exportar(Perfil perfil, Path destino) throws IOException {
        escribir(perfil, destino);
    }

    /**
     * Lee un perfil de un archivo cualquiera.
     * @throws IOException si no se puede leer o no es un perfil de AutoClicker
     */
    public static Perfil importar(Path origen) throws IOException {
        return leer(origen).orElseThrow(() -> new IOException("El archivo no es un perfil de AutoClicker."));
    }

    // ---- Formato ----

    private Path archivoDe(String nombre) {
        return carpeta.resolve(RutinaRepository.nombreDeArchivo(nombre, EXTENSION));
    }

    private static void escribir(Perfil perfil, Path destino) throws IOException {
        Properties p = new Properties();
        p.putAll(perfil.ajustes());
        p.setProperty(CLAVE_FORMATO, FORMATO);
        p.setProperty(CLAVE_NOMBRE, perfil.nombre());
        Path temporal = destino.resolveSibling(destino.getFileName() + ".tmp");
        try (OutputStream salida = Files.newOutputStream(temporal);
             Writer w = new java.io.OutputStreamWriter(salida, StandardCharsets.UTF_8)) {
            p.store(w, "Perfil de AutoClicker");
        }
        Files.move(temporal, destino, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
    }

    private static Optional<Perfil> leer(Path archivo) {
        if (!Files.isRegularFile(archivo)) return Optional.empty();
        Properties p = new Properties();
        try (InputStream entrada = Files.newInputStream(archivo);
             Reader r = new java.io.InputStreamReader(entrada, StandardCharsets.UTF_8)) {
            p.load(r);
        } catch (IOException | IllegalArgumentException e) {
            return Optional.empty();
        }
        String nombre = p.getProperty(CLAVE_NOMBRE);
        if (!FORMATO.equals(p.getProperty(CLAVE_FORMATO)) || nombre == null || nombre.isBlank()) {
            return Optional.empty();
        }
        p.remove(CLAVE_FORMATO);
        p.remove(CLAVE_NOMBRE);
        return Optional.of(new Perfil(nombre, p));
    }
}
