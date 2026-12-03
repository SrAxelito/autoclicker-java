package autoclicker.ui;

import autoclicker.ui.componentes.BotonModerno;
import autoclicker.ui.componentes.Etiqueta;
import autoclicker.ui.componentes.PanelFondo;
import autoclicker.ui.tema.Tema;

import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.Timer;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.Font;
import java.awt.GridLayout;

/**
 * Aviso con cuenta atrás antes de suspender o apagar: se puede cancelar o
 * hacerlo ya. No bloquea la ventana (si nadie lo ve, se cumple igual).
 */
// Hereda Serializable de Swing, pero nunca se serializa: el aviso "serial" no aplica.
@SuppressWarnings("serial")
final class CuentaRegresiva extends JDialog {

    static final int SEGUNDOS = 60;

    private int quedan;
    private final Timer reloj;

    CuentaRegresiva(JFrame duenio, String que, Runnable alCumplirse) {
        super(duenio, que, false);
        quedan = SEGUNDOS;
        Etiqueta titulo = new Etiqueta(que + " en " + quedan + " s", Etiqueta.Rol.TEXTO, Tema.fuente(Font.BOLD, 18f));
        Etiqueta nota = new Etiqueta("Se terminó lo programado. Cancela si sigues usando el PC.",
                Etiqueta.Rol.SUAVE, Tema.fuente(Font.PLAIN, 13f));
        BotonModerno cancelar = new BotonModerno("Cancelar", BotonModerno.Variante.PRIMARIO);
        BotonModerno ahora = new BotonModerno("Hacerlo ya", BotonModerno.Variante.PELIGRO);

        reloj = new Timer(1000, null);
        reloj.addActionListener(e -> {
            quedan--;
            titulo.setText(que + " en " + quedan + " s");
            if (quedan <= 0) {
                reloj.stop();
                dispose();
                alCumplirse.run();
            }
        });
        cancelar.addActionListener(e -> {
            reloj.stop();
            dispose();
        });
        ahora.addActionListener(e -> {
            reloj.stop();
            dispose();
            alCumplirse.run();
        });

        JPanel botones = new JPanel(new GridLayout(1, 2, 10, 0));
        botones.setOpaque(false);
        botones.add(cancelar);
        botones.add(ahora);
        JPanel textos = new JPanel(new GridLayout(2, 1, 0, 4));
        textos.setOpaque(false);
        textos.add(titulo);
        textos.add(nota);

        PanelFondo raiz = new PanelFondo(new BorderLayout(0, 18));
        raiz.setBorder(new EmptyBorder(22, 24, 20, 24));
        raiz.add(textos, BorderLayout.CENTER);
        raiz.add(botones, BorderLayout.SOUTH);
        setContentPane(raiz);
        setAlwaysOnTop(true);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        addWindowListener(new java.awt.event.WindowAdapter() {
            @Override public void windowClosed(java.awt.event.WindowEvent e) { reloj.stop(); }
        });
        pack();
        setLocationRelativeTo(null);
    }

    void empezar() {
        setVisible(true);
        reloj.start();
    }
}
