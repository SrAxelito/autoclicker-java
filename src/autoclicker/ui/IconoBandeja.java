package autoclicker.ui;

import autoclicker.persistencia.PreferenciasRepository;
import autoclicker.ui.componentes.Logo;
import autoclicker.ui.tema.Tema;

import javax.swing.JFrame;
import javax.swing.SwingUtilities;
import java.awt.AWTException;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Frame;
import java.awt.MenuItem;
import java.awt.PopupMenu;
import java.awt.SystemTray;
import java.awt.TrayIcon;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.awt.geom.Ellipse2D;
import java.awt.image.BufferedImage;

/**
 * Icono de AutoClicker en la bandeja del sistema (junto al reloj).
 *
 * Al minimizar la ventana, si la opción está activada, la ventana se
 * esconde y queda solo el icono: los atajos globales siguen funcionando.
 * Desde el icono se vuelve a mostrar la ventana (doble clic o "Mostrar")
 * o se cierra el programa ("Salir"), que pasa por el mismo cierre que la X:
 * se detiene todo y se guardan los parámetros.
 *
 * Mientras algo está en marcha, el icono lleva un punto (verde al clicar,
 * pulsar o reproducir; rojo al grabar) y su texto dice qué está haciendo.
 *
 * Si el sistema no tiene bandeja (algunos escritorios de Linux), no hace nada.
 */
final class IconoBandeja {

    /** Qué está pasando, para dibujar el icono. */
    enum Actividad { LIBRE, ACTIVO, GRABANDO }

    /** Windows corta los textos de la bandeja de más de 127 caracteres. */
    private static final int LARGO_MAXIMO_TEXTO = 120;

    private final JFrame ventana;
    private final PreferenciasRepository preferencias;
    private TrayIcon icono;
    private Actividad actividad = Actividad.LIBRE;
    private String textoActual = "AutoClicker";

    private IconoBandeja(JFrame ventana, PreferenciasRepository preferencias) {
        this.ventana = ventana;
        this.preferencias = preferencias;
    }

    /** true si este sistema tiene bandeja donde poner el icono. */
    private Runnable alDetenerTodo = () -> { };

    /** Qué hace "Detener todo" del menú del icono. */
    void setAlDetenerTodo(Runnable accion) {
        this.alDetenerTodo = (accion != null) ? accion : () -> { };
    }

    /** Muestra un aviso junto al reloj (en Windows, una notificación). */
    void avisar(String titulo, String texto) {
        if (icono != null) icono.displayMessage(titulo, texto, java.awt.TrayIcon.MessageType.INFO);
    }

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
        if (icono != null) icono.setImage(imagen(actividad));
    }

    /**
     * Muestra qué está haciendo el programa.
     * @param detalle lo que dice la barra de estado de la pestaña ocupada; null si no hay nada en marcha
     */
    void actualizarEstado(Actividad nueva, String detalle) {
        if (icono == null) return;
        String texto = (detalle == null || detalle.isBlank()) ? "AutoClicker" : "AutoClicker — " + detalle;
        if (texto.length() > LARGO_MAXIMO_TEXTO) texto = texto.substring(0, LARGO_MAXIMO_TEXTO - 1) + "…";
        if (nueva != actividad) {
            actividad = nueva;
            icono.setImage(imagen(nueva));
        }
        if (!texto.equals(textoActual)) {
            textoActual = texto;
            icono.setToolTip(texto);
        }
    }

    /** El logo, con un punto de color en la esquina si hay algo en marcha. */
    static BufferedImage imagen(Actividad actividad) {
        BufferedImage img = Logo.crear(64);
        if (actividad == Actividad.LIBRE) return img;
        Graphics2D g = img.createGraphics();
        Tema.suavizar(g);
        Color color = (actividad == Actividad.GRABANDO) ? Tema.paleta().peligro() : Tema.paleta().exito();
        float d = 30;
        float x = 64 - d;
        float y = 64 - d;
        g.setColor(Color.WHITE);
        g.fill(new Ellipse2D.Float(x, y, d, d));
        g.setColor(color);
        g.fill(new Ellipse2D.Float(x + 5, y + 5, d - 10, d - 10));
        g.dispose();
        return img;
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
        MenuItem detener = new MenuItem("Detener todo");
        detener.addActionListener(e -> SwingUtilities.invokeLater(() -> alDetenerTodo.run()));
        MenuItem salir = new MenuItem("Salir");
        salir.addActionListener(e -> SwingUtilities.invokeLater(this::salir));

        PopupMenu menu = new PopupMenu();
        menu.add(mostrar);
        menu.add(detener);
        menu.addSeparator();
        menu.add(salir);

        TrayIcon nuevo = new TrayIcon(imagen(Actividad.LIBRE), "AutoClicker", menu);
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
