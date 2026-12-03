package autoclicker.ui;

import autoclicker.Reinicio;
import autoclicker.persistencia.PerfilRepository;
import autoclicker.persistencia.PerfilRepository.Perfil;
import autoclicker.persistencia.PreferenciasRepository;
import autoclicker.ui.componentes.BotonModerno;

import javax.swing.JComponent;
import javax.swing.JFileChooser;
import javax.swing.JMenu;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.Component;
import java.awt.GridLayout;
import java.io.File;
import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

/**
 * Lo que hacen los botones de la tarjeta "Perfiles": guardar los ajustes con
 * un nombre, cargar uno (o una plantilla), exportarlo e importarlo.
 * Cargar cambia muchos ajustes a la vez, así que el programa se reinicia.
 */
final class GestorPerfiles {

    /** Lo que hace la ventana principal antes de cambiar de perfil. */
    interface Ventana {
        /** Detiene lo que esté en marcha y guarda lo de cada pestaña. */
        void detenerYGuardar();
    }

    private final Component duenio;
    private final PreferenciasRepository preferencias;
    private final PerfilRepository repositorio;
    private final Ventana ventana;
    /** Qué hacer para reiniciar; en las pruebas no se reinicia de verdad. */
    private final java.util.function.BooleanSupplier reiniciar;

    GestorPerfiles(Component duenio, PreferenciasRepository preferencias, PerfilRepository repositorio, Ventana ventana) {
        this(duenio, preferencias, repositorio, ventana, Reinicio::ahora);
    }

    GestorPerfiles(Component duenio, PreferenciasRepository preferencias, PerfilRepository repositorio,
                   Ventana ventana, java.util.function.BooleanSupplier reiniciar) {
        this.duenio = duenio;
        this.preferencias = preferencias;
        this.repositorio = repositorio;
        this.ventana = ventana;
        this.reiniciar = reiniciar;
    }

    /** Los botones de la tarjeta. */
    JComponent botones() {
        BotonModerno guardar = new BotonModerno("Guardar actual…", BotonModerno.Variante.SECUNDARIO);
        BotonModerno cargar = new BotonModerno("Cargar", BotonModerno.Variante.SECUNDARIO);
        BotonModerno exportar = new BotonModerno("Exportar…", BotonModerno.Variante.SECUNDARIO);
        BotonModerno importar = new BotonModerno("Importar…", BotonModerno.Variante.SECUNDARIO);
        cargar.setFlechaMenu(true);
        guardar.addActionListener(e -> guardarActual());
        cargar.addActionListener(e -> menuCargar().show(cargar, 0, cargar.getHeight()));
        exportar.addActionListener(e -> exportar());
        importar.addActionListener(e -> importar());
        JPanel p = new JPanel(new GridLayout(2, 2, 8, 8));
        p.setOpaque(false);
        p.add(guardar);
        p.add(cargar);
        p.add(exportar);
        p.add(importar);
        return p;
    }

    // ---- Acciones ----

    /** Guarda los ajustes de ahora como un perfil con nombre. */
    void guardarActual() {
        String nombre = pedirNombre("Nombre del perfil (por ejemplo, el del juego):", "");
        if (nombre == null) return;
        if (repositorio.cargar(nombre).isPresent() && !confirmar(
                "Ya hay un perfil \"" + nombre + "\". ¿Reemplazarlo con los ajustes de ahora?", "Guardar perfil")) {
            return;
        }
        ventana.detenerYGuardar();
        try {
            repositorio.guardar(new Perfil(nombre, preferencias.exportar()));
            avisar("Perfil \"" + nombre + "\" guardado.");
        } catch (IOException e) {
            error("No se pudo guardar el perfil", e);
        }
    }

    JPopupMenu menuCargar() {
        JPopupMenu menu = new JPopupMenu();
        List<String> nombres = repositorio.listar();
        if (nombres.isEmpty()) {
            JMenuItem vacio = new JMenuItem("Aún no hay perfiles guardados");
            vacio.setEnabled(false);
            menu.add(vacio);
        }
        for (String n : nombres) {
            JMenuItem item = new JMenuItem(n);
            item.addActionListener(e -> repositorio.cargar(n).ifPresent(this::cargar));
            menu.add(item);
        }
        menu.addSeparator();
        JMenu plantillas = new JMenu("Plantillas");
        for (PlantillasPerfiles.Plantilla p : PlantillasPerfiles.todas()) {
            JMenuItem item = new JMenuItem(p.nombre());
            item.setToolTipText(p.descripcion());
            item.addActionListener(e -> aplicarPlantilla(p));
            plantillas.add(item);
        }
        menu.add(plantillas);
        if (!nombres.isEmpty()) {
            JMenu borrar = new JMenu("Borrar un perfil");
            for (String n : nombres) {
                JMenuItem item = new JMenuItem(n);
                item.addActionListener(e -> borrar(n));
                borrar.add(item);
            }
            menu.add(borrar);
        }
        return menu;
    }

    /** Cambia todos los ajustes por los del perfil y reinicia. */
    void cargar(Perfil perfil) {
        if (!confirmar("Se cargará el perfil \"" + perfil.nombre() + "\" y el programa se reiniciará."
                + "\nLo que esté en marcha se detendrá.", "Cargar perfil")) {
            return;
        }
        aplicarYReiniciar(p -> p.reemplazarCon(perfil.ajustes()));
    }

    void aplicarPlantilla(PlantillasPerfiles.Plantilla plantilla) {
        if (!confirmar(plantilla.descripcion() + "\n\nSe aplicará la plantilla \"" + plantilla.nombre()
                + "\" y el programa se reiniciará. Lo demás se queda como está.", "Usar plantilla")) {
            return;
        }
        aplicarYReiniciar(plantilla.aplicar());
    }

    private void aplicarYReiniciar(Consumer<PreferenciasRepository> cambio) {
        // Primero se guarda lo de ahora; si no, al cerrar se pisaría lo cargado
        ventana.detenerYGuardar();
        cambio.accept(preferencias);
        if (!reiniciar.getAsBoolean()) {
            avisar("Listo. Cierra y vuelve a abrir el programa para ver los ajustes nuevos.");
        }
    }

    private void borrar(String nombre) {
        if (!confirmar("¿Borrar el perfil \"" + nombre + "\"?", "Borrar perfil")) return;
        try {
            repositorio.borrar(nombre);
        } catch (IOException e) {
            error("No se pudo borrar el perfil", e);
        }
    }

    private void exportar() {
        String sugerido = repositorio.listar().stream().findFirst().orElse("Mi perfil");
        String nombre = pedirNombre("Nombre del perfil a exportar (se exportan los ajustes de ahora):", sugerido);
        if (nombre == null) return;
        JFileChooser elegir = selector();
        elegir.setSelectedFile(new File(nombre + PerfilRepository.EXTENSION));
        if (elegir.showSaveDialog(duenio) != JFileChooser.APPROVE_OPTION) return;
        Path destino = elegir.getSelectedFile().toPath();
        if (!destino.getFileName().toString().toLowerCase(java.util.Locale.ROOT).endsWith(PerfilRepository.EXTENSION)) {
            destino = destino.resolveSibling(destino.getFileName() + PerfilRepository.EXTENSION);
        }
        ventana.detenerYGuardar();
        try {
            PerfilRepository.exportar(new Perfil(nombre, preferencias.exportar()), destino);
            avisar("Perfil exportado. Puedes pasarle el archivo a otra persona.");
        } catch (IOException e) {
            error("No se pudo exportar", e);
        }
    }

    private void importar() {
        JFileChooser elegir = selector();
        if (elegir.showOpenDialog(duenio) != JFileChooser.APPROVE_OPTION) return;
        Perfil perfil;
        try {
            perfil = PerfilRepository.importar(elegir.getSelectedFile().toPath());
        } catch (IOException e) {
            error("No se pudo importar", e);
            return;
        }
        if (repositorio.cargar(perfil.nombre()).isPresent() && !confirmar(
                "Ya tienes un perfil \"" + perfil.nombre() + "\". ¿Reemplazarlo?", "Importar perfil")) {
            return;
        }
        try {
            repositorio.guardar(perfil);
        } catch (IOException e) {
            error("No se pudo guardar el perfil importado", e);
            return;
        }
        cargar(perfil);
    }

    // ---- Diálogos ----

    private JFileChooser selector() {
        JFileChooser elegir = new JFileChooser(preferencias.cargarUltimaCarpeta().map(File::new).orElse(null));
        elegir.setFileFilter(new FileNameExtensionFilter("Perfiles de AutoClicker (*.perfil)", "perfil"));
        return elegir;
    }

    private String pedirNombre(String mensaje, String inicial) {
        Object r = JOptionPane.showInputDialog(duenio, mensaje, "Perfil", JOptionPane.PLAIN_MESSAGE, null, null, inicial);
        String nombre = (r == null) ? null : r.toString().trim();
        return Optional.ofNullable(nombre).filter(n -> !n.isEmpty()).orElse(null);
    }

    private boolean confirmar(String mensaje, String titulo) {
        return JOptionPane.showConfirmDialog(duenio, mensaje, titulo, JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.QUESTION_MESSAGE) == JOptionPane.OK_OPTION;
    }

    private void avisar(String mensaje) {
        JOptionPane.showMessageDialog(duenio, mensaje, "Perfiles", JOptionPane.INFORMATION_MESSAGE);
    }

    private void error(String titulo, IOException e) {
        JOptionPane.showMessageDialog(duenio, titulo + ":\n" + e.getMessage(), "Perfiles", JOptionPane.ERROR_MESSAGE);
    }
}
