package autoclicker;

import autoclicker.persistencia.CarpetaDatos;
import autoclicker.persistencia.PreferenciasRepository;
import autoclicker.servicio.AtajoService;
import autoclicker.servicio.ClickerService;
import autoclicker.servicio.InicioConSistema;
import autoclicker.servicio.RutinaService;
import autoclicker.servicio.TecleadorService;
import autoclicker.ui.ModoGrabacion;
import autoclicker.ui.VentanaPrincipal;
import autoclicker.ui.tema.Acento;
import autoclicker.ui.tema.PreferenciaTema;
import autoclicker.ui.tema.Tema;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import java.awt.AWTException;
import java.util.List;

/**
 * Punto de entrada: arma las piezas (preferencias, servicios y ventana)
 * y muestra la ventana.
 */
public class Main {

    /** La ventana, para traerla al frente si se intenta abrir el programa otra vez. */
    private static volatile VentanaPrincipal ventana;

    public static void main(String[] args) {
        RegistroErrores.iniciar(CarpetaDatos.usuario());
        InstanciaUnica instancia = new InstanciaUnica(CarpetaDatos.usuario());
        if (!instancia.adquirir(() -> SwingUtilities.invokeLater(() -> {
            if (ventana != null) ventana.traerAlFrente();
        }))) {
            RegistroErrores.info("Ya había un AutoClicker abierto: se trae al frente y esta copia se cierra");
            return;
        }
        Runtime.getRuntime().addShutdownHook(new Thread(instancia::liberar, "liberar-instancia"));
        Reinicio.configurar(instancia);

        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception ignored) { }

            PreferenciasRepository preferencias = new PreferenciasRepository();
            Tema.aplicarAcento(Acento.desde(preferencias.cargarTexto("acento").orElse(null)));
            autoclicker.ui.componentes.Animacion.setActivas(preferencias.cargarBooleano("animaciones", true));
            Tema.aplicarPreferencia(PreferenciaTema.desde(preferencias.cargarTema().orElse(null)));

            // Primero lo que puede fallar (Robot lanza AWTException): si falla,
            // todavía no se ha registrado la escucha global, que mantiene viva la JVM.
            ClickerService clicker;
            TecleadorService tecleador;
            List<ModoGrabacion> grabaciones;
            RutinaService rutinas;
            RutinaService antiAfk;
            try {
                clicker = new ClickerService();
                tecleador = new TecleadorService();
                grabaciones = ModoGrabacion.predeterminados();
                rutinas = new RutinaService();
                antiAfk = new RutinaService();
            } catch (AWTException e) {
                mostrarError("No se pudo controlar el mouse o el teclado en este sistema", e);
                return;
            }

            AtajoService atajos = new AtajoService();
            atajos.iniciar();
            try {
                ventana = new VentanaPrincipal(atajos, preferencias, clicker, tecleador, grabaciones, rutinas, antiAfk);
                ventana.setVisible(true);
                // Abierto al iniciar Windows: empieza minimizado (en la bandeja, si está activada)
                if (List.of(args).contains(InicioConSistema.ARGUMENTO)) {
                    ventana.setExtendedState(java.awt.Frame.ICONIFIED);
                }
            } catch (RuntimeException e) {
                // Sin ventana no hay forma de cerrar el programa: se libera la escucha
                // global para que el proceso no quede vivo en segundo plano.
                atajos.cerrar();
                mostrarError("No se pudo abrir la ventana", e);
            }
        });
    }

    private static void mostrarError(String titulo, Exception causa) {
        RegistroErrores.error(titulo, causa);
        String detalle = (causa.getMessage() != null) ? causa.getMessage() : causa.toString();
        JOptionPane.showMessageDialog(null, titulo + ":\n" + detalle, "Error", JOptionPane.ERROR_MESSAGE);
    }
}