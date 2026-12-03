package autoclicker.ui;

import autoclicker.persistencia.PreferenciasRepository;
import autoclicker.ui.componentes.Logo;

import javax.swing.JFrame;
import javax.swing.SwingUtilities;
import java.awt.AWTException;
import java.awt.Frame;
import java.awt.MenuItem;
import java.awt.PopupMenu;
import java.awt.SystemTray;
import java.awt.TrayIcon;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;

/**
 * Icono de AutoClicker en la bandeja del sistema (junto al reloj).
 *
 * Al minimizar la ventana, si la opción está activada, la ventana se
 * esconde y queda solo el icono: los atajos globales siguen funcionando.
 * Desde el icono se vuelve a mostrar la ventana (doble clic o "Mostrar")
 * o se cierra el programa ("Salir"), que pasa por el mismo cierre que la X:
 * se detiene todo y se guardan los parámetros.
 *
 * Si el sistema no tiene bandeja (algunos escritorios de Linux), no hace nada.
 */
final class IconoBandeja {

    private final JFrame ventana;
    private final PreferenciasRepository preferencias;
    private TrayIcon icono;

    private IconoBandeja(JFrame ventana, PreferenciasRepository preferencias) {
        this.ventana = ventana;
        this.preferencias = preferencias;
    }

    /** true si este sistema tiene bandeja donde poner el icono. */
    static boolean esCompatible() {
        try {
            return SystemTray.isSupported();
        } catch (RuntimeException | LinkageError e) {
            return false;
        }
    }

    /**
     * Pone el icono en la bandeja y prepara la ventana para minimizarse a ella.
     * @return el icono, o null si el sistema no tiene bandeja o no lo permitió
     */
    static IconoBandeja instalar(JFrame ventana, PreferenciasRepository preferencias) {
        if (!esCompatible()) return null;
        IconoBandeja bandeja = new IconoBandeja(ventana, preferencias);
        return bandeja.agregarIcono() ? bandeja : null;
    }

    /** Vuelve a dibujar el icono, por ejemplo con el acento de un tema nuevo. */
    void actualizarImagen() {
        if (icono != null) icono.setImage(Logo.crear(64));
    }

    /** Quita el icono de la bandeja (al cerrar el programa). */
    void quitar() {
        if (icono == null) return;
        try {
            SystemTray.getSystemTray().remove(icono);
        } catch (RuntimeException ignorada) {
            // Al salir no importa si ya no estaba
        }
        icono = null;
    }

    // ---- Lógica interna ----

    private boolean agregarIcono() {
        MenuItem mostrar = new MenuItem("Mostrar AutoClicker");
        mostrar.addActionListener(e -> SwingUtilities.invokeLater(this::mostrarVentana));
        MenuItem salir = new MenuItem("Salir");
        salir.addActionListener(e -> SwingUtilities.invokeLater(this::salir));

        PopupMenu menu = new PopupMenu();
        menu.add(mostrar);
        menu.addSeparator();
        menu.add(salir);

        TrayIcon nuevo = new TrayIcon(Logo.crear(64), "AutoClicker", menu);
        nuevo.setImageAutoSize(true);
        // En Windows el doble clic llega como ActionEvent del icono
        nuevo.addActionListener(e -> SwingUtilities.invokeLater(this::mostrarVentana));
        try {
            SystemTray.getSystemTray().add(nuevo);
        } catch (AWTException | RuntimeException e) {
            return false;
        }
        icono = nuevo;

        ventana.addWindowStateListener(e -> {
            boolean minimizada = (e.getNewState() & Frame.ICONIFIED) != 0;
            if (minimizada && preferencias.cargarMinimizarABandeja()) {
                ventana.setVisible(false);
            }
        });
        ventana.addWindowListener(new WindowAdapter() {
            @Override public void windowClosing(WindowEvent e) {
                quitar();
            }
        });
        return true;
    }

    private void mostrarVentana() {
        ventana.setVisible(true);
        ventana.setExtendedState(ventana.getExtendedState() & ~Frame.ICONIFIED);
        ventana.toFront();
        ventana.requestFocus();
    }

    /** Cierra igual que la X, para que se detenga todo y se guarden los parámetros. */
    private void salir() {
        ventana.dispatchEvent(new WindowEvent(ventana, WindowEvent.WINDOW_CLOSING));
    }
}
