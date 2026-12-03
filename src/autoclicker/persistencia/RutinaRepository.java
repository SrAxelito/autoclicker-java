package autoclicker.persistencia;

import autoclicker.modelo.Atajo;
import autoclicker.modelo.BotonMouse;
import autoclicker.modelo.Paso;
import autoclicker.modelo.Posicion;
import autoclicker.modelo.Rutina;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Properties;
import java.util.stream.Stream;

/**
 * Guarda las rutinas, una por archivo {@code .rutina} (formato properties,
 * legible) en la carpeta "rutinas" de la carpeta de datos.
 */
public final class RutinaRepository {

    private static final String EXTENSION = ".rutina";

    private final Path carpeta;

    public RutinaRepository(Path carpeta) {
        this.carpeta = carpeta;
    }

    public static RutinaRepository predeterminado() {
        return new RutinaRepository(CarpetaDatos.usuario().resolve("rutinas"));
    }

    /** Las rutinas guardadas, ordenadas por nombre. Las que no se pueden leer se omiten. */
    public List<Rutina> listar() {
        List<Rutina> rutinas = new ArrayList<>();
        if (!Files.isDirectory(carpeta)) return rutinas;
        try (Stream<Path> archivos = Files.list(carpeta)) {
            archivos.filter(p -> p.getFileName().toString().endsWith(EXTENSION))
                    .forEach(p -> leer(p).ifPresent(rutinas::add));
        } catch (IOException e) {
            return rutinas;
        }
        rutinas.sort(Comparator.comparing(r -> r.nombre().toLowerCase(Locale.ROOT)));
        return rutinas;
    }

    public Optional<Rutina> cargar(String nombre) {
        Path archivo = archivoDe(nombre);
        return Files.isRegularFile(archivo) ? leer(archivo) : Optional.empty();
    }

    /** Guarda (o reemplaza) la rutina con su nombre. */
    public void guardar(Rutina rutina) throws IOException {
        Files.createDirectories(carpeta);
        Properties datos = aPropiedades(rutina);
        Path destino = archivoDe(rutina.nombre());
        Path temporal = carpeta.resolve(destino.getFileName() + ".tmp");
        try (Writer w = Files.newBufferedWriter(temporal, StandardCharsets.UTF_8)) {
            datos.store(w, "Rutina de AutoClicker");
        }
        Files.move(temporal, destino, StandardCopyOption.REPLACE_EXISTING);
    }

    public void borrar(String nombre) throws IOException {
        Files.deleteIfExists(archivoDe(nombre));
    }

    /** Nombre de archivo seguro en cualquier sistema a partir del nombre de la rutina. */
    static String nombreDeArchivo(String nombre) {
        return nombreDeArchivo(nombre, EXTENSION);
    }

    /** Lo mismo con otra extensión (la usan también los perfiles). */
    static String nombreDeArchivo(String nombre, String extension) {
        String limpio = nombre.trim().toLowerCase(Locale.ROOT).replaceAll("[^\\p{L}\\p{N}]+", "-")
                .replaceAll("^-+|-+$", "");
        if (limpio.isEmpty()) limpio = "sin-nombre";
        if (limpio.length() > 60) limpio = limpio.substring(0, 60);
        return limpio + "-" + Integer.toHexString(nombre.trim().hashCode()) + extension;
    }

    private Path archivoDe(String nombre) {
        return carpeta.resolve(nombreDeArchivo(nombre));
    }

    // ---- Formato ----

    static Properties aPropiedades(Rutina rutina) {
        Properties p = new Properties();
        p.setProperty("version", "1");
        p.setProperty("nombre", rutina.nombre());
        p.setProperty("repeticiones", String.valueOf(rutina.repeticiones()));
        p.setProperty("pasos", String.valueOf(rutina.pasos().size()));
        for (int i = 0; i < rutina.pasos().size(); i++) {
            String k = "paso." + i + ".";
            switch (rutina.pasos().get(i)) {
                case Paso.Clic c -> {
                    p.setProperty(k + "tipo", "CLIC");
                    p.setProperty(k + "boton", c.boton().name());
                    p.setProperty(k + "doble", String.valueOf(c.doble()));
                    if (c.punto() != null) {
                        p.setProperty(k + "x", String.valueOf(c.punto().x()));
                        p.setProperty(k + "y", String.valueOf(c.punto().y()));
                    }
                }
                case Paso.MantenerClic m -> {
                    p.setProperty(k + "tipo", "MANTENER_CLIC");
                    p.setProperty(k + "boton", m.boton().name());
                    p.setProperty(k + "ms", String.valueOf(m.ms()));
                }
                case Paso.Tecla t -> {
                    p.setProperty(k + "tipo", "TECLA");
                    escribirTecla(p, k, t.tecla());
                }
                case Paso.MantenerTecla m -> {
                    p.setProperty(k + "tipo", "MANTENER_TECLA");
                    escribirTecla(p, k, m.tecla());
                    p.setProperty(k + "ms", String.valueOf(m.ms()));
                }
                case Paso.Esperar e -> {
                    p.setProperty(k + "tipo", "ESPERAR");
                    p.setProperty(k + "ms", String.valueOf(e.ms()));
                }
                case Paso.EsperarColor c -> {
                    p.setProperty(k + "tipo", "ESPERAR_COLOR");
                    p.setProperty(k + "x", String.valueOf(c.x()));
                    p.setProperty(k + "y", String.valueOf(c.y()));
                    p.setProperty(k + "color", c.colorHex());
                    p.setProperty(k + "tolerancia", String.valueOf(c.tolerancia()));
                    p.setProperty(k + "cambie", String.valueOf(c.cambie()));
                    p.setProperty(k + "maximoMs", String.valueOf(c.maximoMs()));
                }
                case Paso.MoverMouse m -> {
                    p.setProperty(k + "tipo", "MOVER");
                    p.setProperty(k + "x", String.valueOf(m.x()));
                    p.setProperty(k + "y", String.valueOf(m.y()));
                    p.setProperty(k + "relativo", String.valueOf(m.relativo()));
                }
            }
        }
        return p;
    }

    /** @throws IllegalArgumentException si los datos no forman una rutina válida */
    static Rutina dePropiedades(Properties p) {
        int cantidad = Integer.parseInt(p.getProperty("pasos", "0"));
        if (cantidad < 0 || cantidad > Rutina.MAXIMO_PASOS) throw new IllegalArgumentException("Demasiados pasos");
        List<Paso> pasos = new ArrayList<>();
        for (int i = 0; i < cantidad; i++) {
            String k = "paso." + i + ".";
            String tipo = p.getProperty(k + "tipo", "");
            pasos.add(switch (tipo) {
                case "CLIC" -> new Paso.Clic(BotonMouse.valueOf(p.getProperty(k + "boton")),
                        p.containsKey(k + "x") ? new Posicion(entero(p, k + "x"), entero(p, k + "y")) : null,
                        Boolean.parseBoolean(p.getProperty(k + "doble")));
                case "MANTENER_CLIC" -> new Paso.MantenerClic(BotonMouse.valueOf(p.getProperty(k + "boton")),
                        largo(p, k + "ms"));
                case "TECLA" -> new Paso.Tecla(leerTecla(p, k));
                case "MANTENER_TECLA" -> new Paso.MantenerTecla(leerTecla(p, k), largo(p, k + "ms"));
                case "ESPERAR" -> new Paso.Esperar(largo(p, k + "ms"));
                case "ESPERAR_COLOR" -> new Paso.EsperarColor(entero(p, k + "x"), entero(p, k + "y"),
                        Integer.parseInt(p.getProperty(k + "color", "").replace("#", ""), 16),
                        entero(p, k + "tolerancia"), Boolean.parseBoolean(p.getProperty(k + "cambie")),
                        largo(p, k + "maximoMs"));
                case "MOVER" -> new Paso.MoverMouse(entero(p, k + "x"), entero(p, k + "y"),
                        Boolean.parseBoolean(p.getProperty(k + "relativo")));
                default -> throw new IllegalArgumentException("Paso desconocido: " + tipo);
            });
        }
        return new Rutina(p.getProperty("nombre"), pasos, Integer.parseInt(p.getProperty("repeticiones", "1")));
    }

    private static Optional<Rutina> leer(Path archivo) {
        Properties p = new Properties();
        try (Reader r = Files.newBufferedReader(archivo, StandardCharsets.UTF_8)) {
            p.load(r);
            return Optional.of(dePropiedades(p));
        } catch (IOException | RuntimeException e) {
            return Optional.empty();
        }
    }

    private static void escribirTecla(Properties p, String k, Atajo tecla) {
        p.setProperty(k + "tecla.codigo", String.valueOf(tecla.codigo()));
        p.setProperty(k + "tecla.modificadores", String.valueOf(tecla.modificadores()));
        p.setProperty(k + "tecla.nombre", tecla.nombre());
    }

    private static Atajo leerTecla(Properties p, String k) {
        return new Atajo(Atajo.Tipo.TECLA, entero(p, k + "tecla.codigo"), entero(p, k + "tecla.modificadores"),
                p.getProperty(k + "tecla.nombre", "?"));
    }

    private static int entero(Properties p, String clave) {
        return Integer.parseInt(p.getProperty(clave));
    }

    private static long largo(Properties p, String clave) {
        return Long.parseLong(p.getProperty(clave));
    }
}
