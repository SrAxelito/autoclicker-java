package autoclicker.ui;

import autoclicker.RegistroErrores;
import autoclicker.persistencia.ArchivosGrabacion;
import autoclicker.persistencia.PreferenciasRepository;

import javax.swing.JFileChooser;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import javax.swing.filechooser.FileSystemView;
import java.awt.Component;
import java.awt.Desktop;
import java.awt.Dialog;
import java.awt.FileDialog;
import java.awt.Frame;
import java.awt.Window;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Optional;

/**
 * Ventanas de abrir y guardar archivos: la nativa del sistema (en Windows, la
 * misma del Explorador), abriendo en la carpeta que corresponde y recordando
 * la última usada de cada tipo.
 */
final class Archivos {

    static final String ABRIR_EN_ULTIMA = "archivos.abrirEnUltima";
    private static final boolean WINDOWS = System.getProperty("os.name", "").toLowerCase(Locale.ROOT).contains("win");
    private static final boolean MAC = System.getProperty("os.name", "").toLowerCase(Locale.ROOT).contains("mac");

    private Archivos() { }

    /** La carpeta Documentos del usuario (en Windows, también si está en OneDrive). */
    static Path documentos() {
        try {
            File d = FileSystemView.getFileSystemView().getDefaultDirectory();
            if (d != null && d.isDirectory()) return d.toPath();
        } catch (RuntimeException e) {
            // sin sistema de archivos gráfico: se usa la carpeta personal
        }
        return Path.of(System.getProperty("user.home"));
    }

    /** La carpeta de grabaciones (la elegida en Opciones o Documentos/AutoClicker/Grabaciones). */
    static Path carpetaGrabaciones(PreferenciasRepository preferencias) {
        return preferencias.cargarCarpetaGrabaciones().map(Path::of)
                .orElseGet(() -> ArchivosGrabacion.carpetaPredeterminada(documentos()));
    }

    /** La crea si no existe; devuelve si quedó disponible. */
    static boolean asegurar(Path carpeta) {
        try {
            Files.createDirectories(carpeta);
            return true;
        } catch (IOException e) {
            return false;
        }
    }

    /**
     * Dónde abrir la ventana para un tipo de archivo: la última carpeta usada
     * (según Opciones) o la asignada.
     */
    static Path inicial(PreferenciasRepository preferencias, String tipo, Path asignada) {
        boolean ultima = preferencias.cargarBooleano(ABRIR_EN_ULTIMA, true);
        Path p = ArchivosGrabacion.carpetaParaElegir(ultima, preferencias.cargarUltimaCarpeta(tipo).map(Path::of), asignada);
        if (p.equals(asignada)) asegurar(asignada);
        return p;
    }

    /** Elige un archivo para abrir. */
    static Optional<Path> abrir(Component duenio, String titulo, PreferenciasRepository preferencias,
                                String tipo, Path asignada, String extension) {
        FileDialog d = dialogo(duenio, titulo, FileDialog.LOAD);
        d.setDirectory(inicial(preferencias, tipo, asignada).toString());
        // En Windows el filtro se pone así; en macOS y Linux, con el FilenameFilter
        if (WINDOWS) d.setFile("*" + extension);
        d.setFilenameFilter((carpeta, nombre) -> nombre.toLowerCase(Locale.ROOT).endsWith(extension));
        d.setVisible(true);
        return resultado(d, preferencias, tipo);
    }

    /**
     * Elige dónde guardar. Si el nombre no traía la extensión, se agrega; y si
     * con ella ya existe, se pregunta (la ventana del sistema ya preguntó por el
     * nombre que escribió el usuario, pero no por este).
     */
    static Optional<Path> guardar(Component duenio, String titulo, PreferenciasRepository preferencias,
                                  String tipo, Path asignada, String nombreSugerido, String extension) {
        FileDialog d = dialogo(duenio, titulo, FileDialog.SAVE);
        d.setDirectory(inicial(preferencias, tipo, asignada).toString());
        d.setFile(nombreSugerido);
        d.setVisible(true);
        Optional<Path> elegido = resultado(d, preferencias, tipo);
        if (elegido.isEmpty()) return elegido;
        Path archivo = elegido.get();
        if (!archivo.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(extension)) {
            archivo = archivo.resolveSibling(archivo.getFileName() + extension);
            if (Files.exists(archivo)) return confirmarReemplazo(duenio, archivo);
        }
        return Optional.of(archivo);
    }

    /**
     * El archivo ya existe: reemplazarlo, guardar una copia con otro nombre
     * ("Nombre (2).json") o no guardar.
     */
    static Optional<Path> confirmarReemplazo(Component duenio, Path archivo) {
        Object[] opciones = {"Reemplazar", "Guardar como copia", "Cancelar"};
        int r = JOptionPane.showOptionDialog(duenio,
                "Ya hay un archivo «" + archivo.getFileName() + "» en esa carpeta.",
                "El archivo ya existe", JOptionPane.DEFAULT_OPTION, JOptionPane.WARNING_MESSAGE,
                null, opciones, opciones[1]);
        return switch (r) {
            case 0 -> Optional.of(archivo);
            case 1 -> Optional.of(ArchivosGrabacion.libre(archivo));
            default -> Optional.empty();
        };
    }

    /** Elegir una carpeta (para la de grabaciones). */
    static Optional<Path> elegirCarpeta(Component duenio, String titulo, Path inicial) {
        if (MAC) {
            // En macOS la ventana nativa sabe elegir carpetas
            System.setProperty("apple.awt.fileDialogForDirectories", "true");
            try {
                FileDialog d = dialogo(duenio, titulo, FileDialog.LOAD);
                d.setDirectory(inicial.toString());
                d.setVisible(true);
                return (d.getFile() == null) ? Optional.empty() : Optional.of(Path.of(d.getDirectory(), d.getFile()));
            } finally {
                System.setProperty("apple.awt.fileDialogForDirectories", "false");
            }
        }
        // La ventana nativa de Windows no elige carpetas desde Java: se usa la de Swing con el aspecto del sistema
        JFileChooser elegir = new JFileChooser(inicial.toFile());
        elegir.setDialogTitle(titulo);
        elegir.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);
        elegir.setAcceptAllFileFilterUsed(false);
        return (elegir.showDialog(duenio, "Usar esta carpeta") == JFileChooser.APPROVE_OPTION)
                ? Optional.of(elegir.getSelectedFile().toPath()) : Optional.empty();
    }

    /** Abre la carpeta en el Explorador (o Finder). */
    static void mostrarEnExplorador(Component duenio, Path carpeta) {
        asegurar(carpeta);
        try {
            Desktop.getDesktop().open(carpeta.toFile());
        } catch (IOException | RuntimeException e) {
            RegistroErrores.error("No se pudo abrir la carpeta", e);
            JOptionPane.showMessageDialog(duenio, "No se pudo abrir la carpeta:\n" + carpeta,
                    "Abrir carpeta", JOptionPane.WARNING_MESSAGE);
        }
    }

    private static FileDialog dialogo(Component duenio, String titulo, int modo) {
        Window w = (duenio instanceof Window v) ? v : (duenio != null ? SwingUtilities.getWindowAncestor(duenio) : null);
        if (w instanceof Dialog dlg) return new FileDialog(dlg, titulo, modo);
        return new FileDialog(w instanceof Frame f ? f : null, titulo, modo);
    }

    private static Optional<Path> resultado(FileDialog d, PreferenciasRepository preferencias, String tipo) {
        if (d.getFile() == null || d.getDirectory() == null) return Optional.empty();
        Path archivo = Path.of(d.getDirectory(), d.getFile());
        preferencias.guardarUltimaCarpeta(tipo, d.getDirectory());
        return Optional.of(archivo);
    }
}
