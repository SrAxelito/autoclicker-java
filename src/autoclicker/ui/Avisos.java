package autoclicker.ui;

import autoclicker.persistencia.PreferenciasRepository;
import autoclicker.servicio.Discord;
import autoclicker.ui.componentes.BotonModerno;
import autoclicker.ui.componentes.ControlSegmentado;

import javax.swing.JComponent;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import java.awt.Component;
import java.awt.GridLayout;
import java.util.function.Supplier;

/**
 * Avisos cuando algo termina (o pasa algo programado): una notificación del
 * sistema y, si se configuró, un mensaje a un canal de Discord.
 */
final class Avisos {

    static final String CLAVE_SISTEMA = "avisos.sistema";
    static final String CLAVE_DISCORD = "avisos.discord";

    private final PreferenciasRepository preferencias;
    private final Supplier<IconoBandeja> bandeja;

    Avisos(PreferenciasRepository preferencias, Supplier<IconoBandeja> bandeja) {
        this.preferencias = preferencias;
        this.bandeja = bandeja;
    }

    void enviar(String titulo, String texto) {
        IconoBandeja b = bandeja.get();
        if (b != null && preferencias.cargarBooleano(CLAVE_SISTEMA, true)) b.avisar(titulo, texto);
        String url = preferencias.cargarTexto(CLAVE_DISCORD).orElse(null);
        if (url != null) Discord.enviar(url, "**AutoClicker** · " + titulo + ": " + texto);
    }

    /** La tarjeta de Opciones. */
    JComponent controles(Component duenio) {
        ControlSegmentado<Boolean> sistema = new ControlSegmentado<>(new Boolean[]{true, false},
                new String[]{"Avisar al terminar", "No avisar"});
        sistema.setSeleccion(preferencias.cargarBooleano(CLAVE_SISTEMA, true));
        sistema.alCambiar(v -> preferencias.guardarBooleano(CLAVE_SISTEMA, v));

        BotonModerno discord = new BotonModerno(textoDiscord(), BotonModerno.Variante.SECUNDARIO);
        discord.addActionListener(e -> {
            configurarDiscord(duenio);
            discord.setText(textoDiscord());
        });

        JPanel p = new JPanel(new GridLayout(2, 1, 0, 8));
        p.setOpaque(false);
        p.add(sistema);
        p.add(discord);
        return p;
    }

    private String textoDiscord() {
        return preferencias.cargarTexto(CLAVE_DISCORD).isPresent()
                ? "Discord: avisos activados (cambiar…)" : "Avisar también en Discord…";
    }

    private void configurarDiscord(Component duenio) {
        String actual = preferencias.cargarTexto(CLAVE_DISCORD).orElse("");
        Object r = JOptionPane.showInputDialog(duenio,
                "<html>Pega la URL del webhook del canal (en Discord: Editar canal → Integraciones → Webhooks)."
                        + "<br>Déjala vacía para dejar de avisar.</html>",
                "Avisos en Discord", JOptionPane.PLAIN_MESSAGE, null, null, actual);
        if (r == null) return;
        String url = r.toString().trim();
        if (url.isEmpty()) {
            preferencias.guardarTexto(CLAVE_DISCORD, null);
            return;
        }
        if (!Discord.esUrlValida(url)) {
            JOptionPane.showMessageDialog(duenio, "Esa no parece una URL de webhook de Discord.",
                    "Avisos en Discord", JOptionPane.WARNING_MESSAGE);
            return;
        }
        preferencias.guardarTexto(CLAVE_DISCORD, url);
        Discord.enviar(url, "**AutoClicker** · Los avisos de este canal están activados.")
                .thenAccept(ok -> SwingUtilities.invokeLater(() -> JOptionPane.showMessageDialog(duenio,
                        ok ? "Listo: se mandó un mensaje de prueba al canal."
                           : "Se guardó, pero el mensaje de prueba no llegó. Revisa la URL o la conexión.",
                        "Avisos en Discord", ok ? JOptionPane.INFORMATION_MESSAGE : JOptionPane.WARNING_MESSAGE)));
    }
}
