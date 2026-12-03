package autoclicker.ui;

import autoclicker.RegistroErrores;
import autoclicker.servicio.VentanasSistema;
import autoclicker.persistencia.PreferenciasRepository;
import autoclicker.ui.componentes.BotonModerno;
import autoclicker.ui.componentes.CampoNumerico;
import autoclicker.ui.componentes.ControlSegmentado;
import autoclicker.ui.componentes.Etiqueta;
import autoclicker.ui.componentes.PanelFondo;
import autoclicker.ui.componentes.PanelTarjeta;
import autoclicker.ui.tema.Tema;
import autoclicker.ui.tema.PreferenciaTema;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.datatransfer.StringSelection;
import java.awt.*;
import java.awt.event.KeyEvent;

/**
 * Ventana de opciones que se abre con el engranaje.
 * Permite cambiar el tema y, si el sistema tiene bandeja, elegir si al
 * minimizar la ventana se esconde en ella.
 */
// Hereda Serializable de Swing, pero nunca se serializa: el aviso "serial" no aplica.
@SuppressWarnings("serial")
public final class DialogoOpciones extends JDialog {

    private static final int ANCHO_MINIMO = 380;

    /**
     * @param selectorParada selector del atajo de la parada de emergencia (lo crea la ventana,
     *                       que es quien registra el atajo)
     */
    public DialogoOpciones(JFrame duenio, PreferenciasRepository preferencias, JComponent selectorParada,
                           AjustesAfk afk, GestorPerfiles perfiles) {
        super(duenio, "Opciones", true);

        PanelFondo raiz = new PanelFondo(new GridBagLayout());
        raiz.setBorder(new EmptyBorder(22, 22, 20, 22));

        Etiqueta titulo = new Etiqueta("Opciones", Etiqueta.Rol.TEXTO, Tema.fuente(Font.BOLD, 20f));
        Etiqueta subtitulo = new Etiqueta("Personaliza la aplicación",
                Etiqueta.Rol.SUAVE, Tema.fuente(Font.PLAIN, 13f));

        ControlSegmentado<PreferenciaTema> selectorTema = new ControlSegmentado<>(PreferenciaTema.values());
        selectorTema.setSeleccion(Tema.preferencia());
        selectorTema.alCambiar(tema -> {
            Tema.aplicarPreferencia(tema);
            preferencias.guardarTema(tema.name());
            repaint();
        });

        PanelTarjeta tarjetaTema = Diseno.tarjeta("Tema", selectorTema,
                "Sistema sigue el modo claro u oscuro del equipo");

        PanelTarjeta tarjetaParada = Diseno.tarjeta("Parada de emergencia", selectorParada,
                "Detiene todo desde cualquier pestaña, aunque la ventana no esté activa");

        PanelTarjeta tarjetaAfk = tarjetaAfk(afk);

        PanelTarjeta tarjetaPerfiles = Diseno.tarjeta("Perfiles", perfiles.botones(),
                "Guarda los ajustes por juego, o empieza con una plantilla");

        BotonModerno copiarBtn = new BotonModerno("Copiar información para soporte", BotonModerno.Variante.SECUNDARIO);
        copiarBtn.addActionListener(e -> {
            Toolkit.getDefaultToolkit().getSystemClipboard().setContents(
                    new StringSelection(RegistroErrores.informeParaSoporte(60)), null);
            copiarBtn.setText("Copiado: pégalo al pedir ayuda");
        });
        PanelTarjeta tarjetaSoporte = Diseno.tarjeta("Ayuda (versión " + RegistroErrores.version() + ")",
                copiarBtn, "Versión, sistema y los últimos errores registrados");

        PanelTarjeta tarjetaBandeja = null;
        if (IconoBandeja.esCompatible()) {
            ControlSegmentado<Boolean> selectorBandeja = new ControlSegmentado<>(
                    new Boolean[]{true, false}, new String[]{"A la bandeja", "A la barra de tareas"});
            selectorBandeja.setSeleccion(preferencias.cargarMinimizarABandeja());
            selectorBandeja.alCambiar(preferencias::guardarMinimizarABandeja);
            tarjetaBandeja = Diseno.tarjeta("Al minimizar", selectorBandeja,
                    "En la bandeja los atajos siguen funcionando");
        }

        BotonModerno listo = new BotonModerno("Listo", BotonModerno.Variante.PRIMARIO);
        listo.addActionListener(e -> dispose());

        agregar(raiz, titulo, 0, 0);
        agregar(raiz, subtitulo, 1, 2);
        agregar(raiz, tarjetaTema, 2, 18);
        agregar(raiz, tarjetaParada, 3, 12);
        agregar(raiz, tarjetaAfk, 4, 12);
        agregar(raiz, tarjetaPerfiles, 5, 12);
        if (tarjetaBandeja != null) agregar(raiz, tarjetaBandeja, 6, 12);
        agregar(raiz, tarjetaSoporte, 7, 12);
        agregar(raiz, listo, 8, 18);

        // Esc cierra la ventana
        getRootPane().registerKeyboardAction(e -> dispose(),
                KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), JComponent.WHEN_IN_FOCUSED_WINDOW);
        getRootPane().setDefaultButton(listo);

        setContentPane(raiz);
        setAlwaysOnTop(true);
        setResizable(false);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        pack();
        if (getWidth() < ANCHO_MINIMO) setSize(ANCHO_MINIMO, getHeight());
        setLocationRelativeTo(duenio);
    }

    private static void agregar(JPanel panel, JComponent componente, int fila, int espacioArriba) {
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.gridy = fila;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.insets = new Insets(espacioArriba, 0, 0, 0);
        panel.add(componente, c);
    }

    /**
     * Pausas del modo AFK: al usar el mouse o el teclado, y (en Windows) solo
     * con la ventana del juego al frente.
     */
    private PanelTarjeta tarjetaAfk(AjustesAfk afk) {
        ControlSegmentado<Boolean> alVolver = new ControlSegmentado<>(
                new Boolean[]{false, true}, new String[]{"No pausar", "Pausar al usar el PC"});
        CampoNumerico segundos = new CampoNumerico(afk.segundosParaReanudar(), 1, 600, 1, "s");
        alVolver.setSeleccion(afk.pausaAlVolver());
        segundos.setEnabled(afk.pausaAlVolver());
        Runnable guardar = () -> afk.setPausaAlVolver(Boolean.TRUE.equals(alVolver.getSeleccion()), segundos.getValor());
        alVolver.alCambiar(v -> {
            segundos.setEnabled(Boolean.TRUE.equals(v));
            guardar.run();
        });
        segundos.setAlCambiar(guardar);

        JPanel filaSegundos = new JPanel(new BorderLayout(10, 0));
        filaSegundos.setOpaque(false);
        filaSegundos.add(new Etiqueta("Reanudar tras no tocar nada durante",
                Etiqueta.Rol.SUAVE, Tema.fuente(Font.PLAIN, 12f)), BorderLayout.CENTER);
        segundos.setPreferredSize(new Dimension(150, segundos.getPreferredSize().height));
        filaSegundos.add(segundos, BorderLayout.EAST);

        JPanel contenido = new JPanel(new GridLayout(0, 1, 0, 8));
        contenido.setOpaque(false);
        contenido.add(alVolver);
        contenido.add(filaSegundos);

        if (afk.ventanaDisponible()) {
            BotonModerno elegir = new BotonModerno(textoVentana(afk.ventanaJuego()), BotonModerno.Variante.SECUNDARIO);
            elegir.addActionListener(e -> elegirVentana(afk, elegir));
            contenido.add(elegir);
        }
        return Diseno.tarjeta("Modo AFK", contenido,
                "Al pausar, los clics y teclas se detienen hasta que dejes el mouse y el teclado"
                        + (afk.ventanaDisponible() ? "; con un juego elegido, también si no está al frente" : ""));
    }

    private static String textoVentana(String juego) {
        return (juego == null) ? "Solo con el juego al frente: elegir ventana…" : "Solo con \"" + juego + "\" al frente";
    }

    /** Muestra las ventanas abiertas para elegir la del juego (o "Ninguna"). */
    private void elegirVentana(AjustesAfk afk, BotonModerno boton) {
        JPopupMenu menu = new JPopupMenu();
        JMenuItem ninguna = new JMenuItem("Ninguna (funciona con cualquier ventana)");
        ninguna.addActionListener(e -> {
            afk.setVentanaJuego(null);
            boton.setText(textoVentana(null));
        });
        menu.add(ninguna);
        menu.addSeparator();
        for (String titulo : VentanasSistema.titulosVisibles()) {
            if (titulo.equals(getTitle()) || titulo.equals("AutoClicker")) continue;
            String corto = titulo.length() > 60 ? titulo.substring(0, 59) + "…" : titulo;
            JMenuItem opcion = new JMenuItem(corto);
            opcion.addActionListener(e -> {
                // El título puede cambiar (nivel, FPS...): se deja acortarlo a lo que no cambia
                String texto = (String) JOptionPane.showInputDialog(this,
                        "Texto que siempre tiene el título del juego (puedes acortarlo):",
                        "Ventana del juego", JOptionPane.PLAIN_MESSAGE, null, null, titulo);
                if (texto != null && !texto.isBlank()) {
                    afk.setVentanaJuego(texto.trim());
                    boton.setText(textoVentana(texto.trim()));
                }
            });
            menu.add(opcion);
        }
        menu.show(boton, 0, boton.getHeight());
    }
}
