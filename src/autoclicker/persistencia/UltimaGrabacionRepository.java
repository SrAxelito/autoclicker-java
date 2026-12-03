package autoclicker.persistencia;

import autoclicker.modelo.Grabacion;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Instant;
import java.util.Optional;
import java.util.Properties;
import java.util.regex.Pattern;

/**
 * Recuerda la última grabación de cada pestaña entre una ejecución y otra,
 * aunque el usuario no la haya guardado en un archivo.
 *
 * Por cada pestaña guarda dos archivos en su carpeta: {@code <clave>.json}
 * con la grabación (mismo formato que "Guardar") y {@code <clave>.properties}
 * con de dónde salió (grabada o cargada de un archivo) y cuándo.
 */
public final class UltimaGrabacionRepository {

    /**
     * Una grabación recordada.
     *
     * @param grabacion la grabación
     * @param archivo   nombre del archivo del que se cargó, o null si se grabó
     * @param fecha     cuándo se grabó o se cargó
     */
    public record Recordada(Grabacion grabacion, String archivo, Instant fecha) {
        public boolean fueCargada() {
            return archivo != null;
        }
    }

    private static final Pattern CLAVE_VALIDA = Pattern.compile("[a-z0-9-]+");

    private final Path carpeta;

    public UltimaGrabacionRepository(Path carpeta) {
        this.carpeta = carpeta;
    }

    /** La de siempre: la subcarpeta "grabaciones" de la carpeta de datos. */
    public static UltimaGrabacionRepository predeterminado() {
        return new UltimaGrabacionRepository(CarpetaDatos.usuario().resolve("grabaciones"));
    }

    /**
     * Recuerda la grabación de una pestaña, reemplazando la anterior.
     *
     * @param clave   nombre de la pestaña, por ejemplo "mouse"
     * @param archivo nombre del archivo del que se cargó, o null si se acaba de grabar
     */
    public void guardar(String clave, Grabacion grabacion, String archivo, Instant fecha) throws IOException {
        validar(clave);
        Files.createDirectories(carpeta);
        // Se escribe en un temporal y se mueve: si el programa se cierra a la
        // mitad, no queda un archivo cortado que luego no se pueda leer.
        Path destino = carpeta.resolve(clave + ".json");
        Path temporal = carpeta.resolve(clave + ".json.tmp");
        GrabacionRepository.guardar(temporal, grabacion);
        Files.move(temporal, destino, StandardCopyOption.REPLACE_EXISTING);

        Properties datos = new Properties();
        datos.setProperty("fecha", fecha.toString());
        if (archivo != null) datos.setProperty("archivo", archivo);
        try (Writer escritor = Files.newBufferedWriter(carpeta.resolve(clave + ".properties"), StandardCharsets.UTF_8)) {
            datos.store(escritor, "Ultima grabacion de la pestana " + clave);
        }
    }

    /**
     * @return la grabación recordada de esa pestaña; vacío si no hay ninguna,
     *         si está vacía o si los archivos no se pueden leer
     */
    public Optional<Recordada> cargar(String clave) {
        validar(clave);
        Path json = carpeta.resolve(clave + ".json");
        if (!Files.isRegularFile(json)) return Optional.empty();
        try {
            Grabacion grabacion = GrabacionRepository.cargar(json);
            if (grabacion.estaVacia()) return Optional.empty();

            String archivo = null;
            Instant fecha = Files.getLastModifiedTime(json).toInstant();
            Path info = carpeta.resolve(clave + ".properties");
            if (Files.isRegularFile(info)) {
                Properties datos = new Properties();
                try (Reader lector = Files.newBufferedReader(info, StandardCharsets.UTF_8)) {
                    datos.load(lector);
                }
                archivo = datos.getProperty("archivo");
                String guardada = datos.getProperty("fecha");
                if (guardada != null) fecha = Instant.parse(guardada);
            }
            return Optional.of(new Recordada(grabacion, archivo, fecha));
        } catch (IOException | RuntimeException e) {
            // Archivo dañado o de otra versión: se empieza sin grabación
            return Optional.empty();
        }
    }

    private static void validar(String clave) {
        if (clave == null || !CLAVE_VALIDA.matcher(clave).matches()) {
            throw new IllegalArgumentException("Clave de pestaña no válida: " + clave);
        }
    }
}
