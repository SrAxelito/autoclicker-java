package autoclicker.ui.componentes;

import autoclicker.ui.tema.Tema;

import javax.swing.JMenuItem;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.event.PopupMenuEvent;
import javax.swing.event.PopupMenuListener;
import java.awt.CardLayout;
import java.awt.Font;
import java.util.EnumMap;
import java.util.Map;

/**
 * Campo para un intervalo de tiempo con su unidad: milisegundos, segundos o
 * minutos. La unidad se pulsa ("ms ▾") para elegir otra; al cambiarla el valor
 * se convierte (500 ms → 1 s), de modo que "cada 5 minutos" se escribe como
 * 5 min y no como 300000 ms. Ocupa lo mismo que un {@link CampoNumerico}.
 *
 * Por dentro hay un {@link CampoNumerico} por unidad, cada uno con sus propios
 * límites, y se muestra el de la unidad elegida.
 */
// Hereda Serializable de Swing, pero nunca se serializa: el aviso "serial" no aplica.
@SuppressWarnings("serial")
public final class CampoIntervalo extends JPanel {

    /** Unidad en la que se escribe el intervalo. */
    public enum Unidad {
        MS("ms", "Milisegundos", 1, 600_000, 10),
        S("s", "Segundos", 1_000, 3_600, 1),
        MIN("min", "Minutos", 60_000, 1_440, 1);

        private final String texto;
        private final String nombre;
        private final long factor;
        private final int maximo;
        private final int paso;

        Unidad(String texto, String nombre, long factor, int maximo, int paso) {
            this.texto = texto;
            this.nombre = nombre;
            this.factor = factor;
            this.maximo = maximo;
            this.paso = paso;
        }

        public String texto() { return texto; }

        /** Milisegundos que vale una unidad. */
        public long factor() { return factor; }

        /** Mayor valor que se puede escribir en esta unidad. */
        public int maximo() { return maximo; }

        /** La unidad más cómoda para mostrar ese intervalo sin perder precisión. */
        public static Unidad mejorPara(long ms) {
            if (ms >= MIN.factor && ms % MIN.factor == 0 && ms / MIN.factor <= MIN.maximo) return MIN;
            if (ms >= S.factor && ms % S.factor == 0 && ms / S.factor <= S.maximo) return S;
            return MS;
        }

        /** La unidad con ese nombre (por ejemplo, guardada en preferencias), o null. */
        public static Unidad desde(String nombre) {
            if (nombre == null) return null;
            for (Unidad u : values()) {
                if (u.name().equals(nombre)) return u;
            }
            return null;
        }

        /** El valor que se escribe en esta unidad para ese intervalo (redondeado y dentro de sus límites). */
        int valorPara(long ms, long minimoMs) {
            long minimo = (this == MS) ? minimoMs : 1;
            long valor = Math.round((double) ms / factor);
            return (int) Math.max(minimo, Math.min(maximo, valor));
        }
    }

    private final long minimoMs;
    private final Map<Unidad, CampoNumerico> campos = new EnumMap<>(Unidad.class);
    private final CardLayout tarjetas = new CardLayout();
    private final JPopupMenu menu = new JPopupMenu();
    private Unidad unidad = Unidad.MS;

    /**
     * @param milisegundos valor inicial
     * @param minimoMs     menor intervalo permitido (por ejemplo, 10 ms)
     */
    public CampoIntervalo(long milisegundos, long minimoMs) {
        this.minimoMs = minimoMs;
        setLayout(tarjetas);
        setOpaque(false);

        for (Unidad u : Unidad.values()) {
            JMenuItem opcion = new JMenuItem(u.nombre + " (" + u.texto + ")");
            opcion.addActionListener(e -> cambiarUnidad(u));
            menu.add(opcion);
        }
        for (Unidad u : Unidad.values()) {
            int minimo = (u == Unidad.MS) ? (int) minimoMs : 1;
            CampoNumerico campo = new CampoNumerico(minimo, minimo, u.maximo, u.paso, u.texto);
            campo.setMenuUnidad(menu);
            campos.put(u, campo);
            add(campo, u.name());
        }
        // Los colores del menú se toman del tema cada vez que se abre
        menu.addPopupMenuListener(new PopupMenuListener() {
            @Override public void popupMenuWillBecomeVisible(PopupMenuEvent e) { pintarMenu(); }
            @Override public void popupMenuWillBecomeInvisible(PopupMenuEvent e) { }
            @Override public void popupMenuCanceled(PopupMenuEvent e) { }
        });
        setMilisegundos(milisegundos, Unidad.MS);
    }

    /** El intervalo escrito, en milisegundos. */
    public long getMilisegundos() {
        return campos.get(unidad).getValor() * unidad.factor;
    }

    public Unidad getUnidad() {
        return unidad;
    }

    /**
     * Pone un intervalo en la unidad indicada. Si en esa unidad no se puede
     * escribir exacto (1500 ms en segundos), se usa la unidad más cómoda.
     */
    public void setMilisegundos(long ms, Unidad preferida) {
        Unidad elegida = (preferida != null) ? preferida : Unidad.mejorPara(ms);
        int valor = elegida.valorPara(ms, minimoMs);
        if (valor * elegida.factor != Math.max(ms, minimoMs)) {
            elegida = Unidad.mejorPara(ms);
            valor = elegida.valorPara(ms, minimoMs);
        }
        mostrar(elegida, valor);
    }

    /** Si el intervalo es menor que ese mínimo (por ejemplo, al pasar a doble clic), lo sube. */
    public void asegurarMinimo(long ms) {
        if (getMilisegundos() < ms) mostrar(unidad, unidad.valorPara(ms, minimoMs));
    }

    /** Cambia de unidad convirtiendo el valor escrito. */
    public void cambiarUnidad(Unidad nueva) {
        if (nueva == null || nueva == unidad) return;
        long ms = getMilisegundos();
        mostrar(nueva, nueva.valorPara(ms, minimoMs));
    }

    @Override
    public void setEnabled(boolean habilitado) {
        super.setEnabled(habilitado);
        campos.values().forEach(c -> c.setEnabled(habilitado));
    }

    // ---- Lógica interna ----

    private void mostrar(Unidad nueva, int valor) {
        unidad = nueva;
        campos.get(nueva).setValor(valor);
        tarjetas.show(this, nueva.name());
    }

    private void pintarMenu() {
        menu.setBackground(Tema.paleta().tarjeta());
        menu.setBorder(new LineBorder(Tema.paleta().borde()));
        for (int i = 0; i < menu.getComponentCount(); i++) {
            if (menu.getComponent(i) instanceof JMenuItem opcion) {
                boolean actual = Unidad.values()[i] == unidad;
                opcion.setOpaque(true);
                opcion.setBorder(new EmptyBorder(6, 12, 6, 16));
                opcion.setBackground(Tema.paleta().tarjeta());
                opcion.setForeground(actual ? Tema.paleta().acento() : Tema.paleta().texto());
                opcion.setFont(Tema.fuente(actual ? Font.BOLD : Font.PLAIN, 13f));
            }
        }
    }
}
