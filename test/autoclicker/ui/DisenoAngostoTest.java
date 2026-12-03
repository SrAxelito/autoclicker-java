package autoclicker.ui;

import autoclicker.persistencia.PreferenciasEnMemoria;
import autoclicker.persistencia.PreferenciasRepository;
import autoclicker.servicio.AtajoService;
import autoclicker.ui.componentes.ControlSegmentado;
import autoclicker.ui.componentes.Nota;
import autoclicker.ui.componentes.PanelTarjeta;
import org.junit.jupiter.api.Test;

import javax.swing.JComponent;
import javax.swing.JPanel;
import java.awt.Component;
import java.awt.Container;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Las pantallas se arman a un ancho angosto y se comprueba que ninguna tarjeta
 * ni control quede más bajo de lo que necesita (el error que aplastaba las
 * tarjetas en Opciones con la ventana angosta o con escalado en Windows).
 */
class DisenoAngostoTest {

    private static final int[] ANCHOS = {360, 480, 640, 900};

    @Test
    void lasOpcionesNoSeAplastanANingunAncho() {
        PreferenciasRepository prefs = new PreferenciasRepository(new PreferenciasEnMemoria());
        AtajoService atajos = new AtajoService();
        AjustesAfk afk = new AjustesAfk(atajos, prefs);
        Avisos avisos = new Avisos(prefs, () -> null);
        Programador programador = new Programador(prefs, List.of(), () -> { }, avisos, null);
        PanelOpciones opciones = new PanelOpciones(prefs, new JPanel(), afk,
                new GestorPerfiles(null, prefs, null, () -> { }), v -> { },
                avisos.controles(null), programador.controles(),
                new AjustesSistema(prefs, avisos).controles());
        for (int ancho : ANCHOS) comprobar(opciones, ancho);
    }

    @Test
    void unaTarjetaConNotaLargaCreceEnVezDeCortarla() {
        String larga = "Al pausar, los clics y teclas se detienen hasta que dejes el mouse y el teclado; "
                + "con un juego elegido, también si no está al frente";
        JPanel pila = new JPanel(new LayoutPila());
        PanelTarjeta tarjeta = Diseno.tarjeta("Modo AFK",
                new ControlSegmentado<>(new String[]{"No pausar", "Pausar al usar el PC"}), larga);
        pila.add(tarjeta, new LayoutPila.Lugar(0, 0));
        disponer(pila, 900);
        int altoAncho = tarjeta.getHeight();
        disponer(pila, 320);
        assertTrue(tarjeta.getHeight() > altoAncho, "a 320 px la nota ocupa más líneas");
        Nota nota = buscar(tarjeta, Nota.class).get(0);
        assertTrue(nota.getHeight() >= nota.getPreferredSize().height);
    }

    @Test
    void lasDosColumnasSeApilanSiNoCaben() {
        JPanel izquierda = new JPanel();
        izquierda.setMinimumSize(new java.awt.Dimension(200, 40));
        izquierda.setPreferredSize(new java.awt.Dimension(200, 40));
        JPanel derecha = new JPanel();
        derecha.setMinimumSize(new java.awt.Dimension(200, 40));
        derecha.setPreferredSize(new java.awt.Dimension(200, 40));
        JComponent columnas = Diseno.dosColumnas(izquierda, derecha);
        JPanel pila = new JPanel(new LayoutPila());
        pila.add(columnas, new LayoutPila.Lugar(0, 0));
        disponer(pila, 600);
        assertTrue(izquierda.getY() == derecha.getY(), "a 600 px van lado a lado");
        disponer(pila, 300);
        assertTrue(derecha.getY() > izquierda.getY(), "a 300 px se apilan");
        assertTrue(columnas.getHeight() >= 80);
    }

    // ---- Ayudas ----

    private static void comprobar(JComponent raiz, int ancho) {
        disponer(raiz, ancho);
        List<String> aplastados = new ArrayList<>();
        for (Component c : buscar(raiz, Component.class)) {
            boolean importa = c instanceof PanelTarjeta || c instanceof ControlSegmentado || c instanceof Nota;
            if (importa && c.isVisible() && c.getHeight() < c.getPreferredSize().height) {
                aplastados.add(c.getClass().getSimpleName() + " " + c.getHeight() + "<" + c.getPreferredSize().height);
            }
        }
        assertFalse(!aplastados.isEmpty(), "a " + ancho + " px quedaron aplastados: " + aplastados);
    }

    /** Diseña el árbol completo a ese ancho, varias pasadas como haría Swing con revalidate. */
    static void disponer(JComponent raiz, int ancho) {
        for (int i = 0; i < 4; i++) {
            raiz.setSize(ancho, Math.max(raiz.getPreferredSize().height, 2_000));
            acomodar(raiz);
        }
    }

    private static void acomodar(Component c) {
        if (!(c instanceof Container k)) return;
        k.doLayout();
        for (Component h : k.getComponents()) acomodar(h);
    }

    static <T> List<T> buscar(Component c, Class<T> tipo) {
        List<T> r = new ArrayList<>();
        if (tipo.isInstance(c)) r.add(tipo.cast(c));
        if (c instanceof Container k) for (Component h : k.getComponents()) r.addAll(buscar(h, tipo));
        return r;
    }
}
