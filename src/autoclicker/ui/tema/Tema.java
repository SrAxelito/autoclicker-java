package autoclicker.ui.tema;

import javax.swing.SwingUtilities;
import java.awt.*;
import java.awt.font.TextAttribute;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ScheduledExecutorService;

/**
 * Tema activo, tipografía y medidas de la interfaz.
 * Los componentes leen los colores con {@code Tema.paleta()} al dibujarse,
 * así que al cambiar de tema basta con repintar.
 */
public final class Tema {

    private Tema() { }

    // ---- Tema activo ----

    private static volatile TemaVisual actual = TemaVisual.CLARO;
    private static volatile Acento acento = Acento.PREDETERMINADO;
    private static volatile Paleta paleta = TemaVisual.CLARO.paleta(Acento.PREDETERMINADO);
    private static final List<Runnable> oyentes = new CopyOnWriteArrayList<>();

    public static Paleta paleta() {
        return paleta;
    }

    public static Acento acento() {
        return acento;
    }

    /** Cambia el color de acento y avisa para que todo se repinte. */
    public static void aplicarAcento(Acento nuevo) {
        if (nuevo == null || nuevo == acento) return;
        acento = nuevo;
        paleta = actual.paleta(acento);
        oyentes.forEach(Runnable::run);
    }

    public static TemaVisual actual() {
        return actual;
    }

    public static void aplicar(TemaVisual nuevo) {
        if (nuevo == null || nuevo == actual) return;
        actual = nuevo;
        paleta = actual.paleta(acento);
        oyentes.forEach(Runnable::run);
    }

    private static volatile PreferenciaTema preferencia = PreferenciaTema.CLARO;
    private static ScheduledExecutorService revisorSistema;

    /** La preferencia elegida (Sistema, Claro u Oscuro). */
    public static PreferenciaTema preferencia() {
        return preferencia;
    }

    /**
     * Aplica la preferencia del usuario. Con "Sistema" mira ahora el modo del
     * sistema operativo y sigue sus cambios mientras la preferencia no cambie.
     * Se llama desde el hilo de Swing.
     */
    public static synchronized void aplicarPreferencia(PreferenciaTema nueva) {
        preferencia = (nueva != null) ? nueva : PreferenciaTema.CLARO;
        if (revisorSistema != null) {
            revisorSistema.shutdownNow();
            revisorSistema = null;
        }
        if (preferencia == PreferenciaTema.SISTEMA) {
            boolean oscuro = ModoOscuroSistema.estaActivo();
            aplicar(preferencia.resolver(oscuro));
            revisorSistema = ModoOscuroSistema.seguir(oscuro, ahora -> SwingUtilities.invokeLater(() -> {
                if (preferencia == PreferenciaTema.SISTEMA) aplicar(PreferenciaTema.SISTEMA.resolver(ahora));
            }));
        } else {
            aplicar(preferencia.resolver(false));
        }
    }

    /** Se ejecuta cada vez que cambia el tema. */
    public static void alCambiar(Runnable accion) {
        oyentes.add(accion);
    }

    // ---- Medidas ----

    public static final int RADIO = 16;
    public static final int RADIO_CAMPO = 11;

    // ---- Tipografía ----

    /** Inter, que viene con el programa: igual en Windows, macOS y Linux. Null si no se pudo cargar. */
    private static final Font INTER = cargar("Inter-Regular.ttf");
    private static final Font INTER_SEMI = cargar("Inter-SemiBold.ttf");
    private static final String FAMILIA = (INTER != null) ? null : elegirFamilia();

    private static Font cargar(String archivo) {
        try (java.io.InputStream in = Tema.class.getResourceAsStream("fuentes/" + archivo)) {
            if (in == null) return null;
            Font f = Font.createFont(Font.TRUETYPE_FONT, in);
            GraphicsEnvironment.getLocalGraphicsEnvironment().registerFont(f);
            return f;
        } catch (java.io.IOException | FontFormatException | RuntimeException e) {
            return null;
        }
    }

    /** Si se está usando Inter (y no la fuente del sistema). */
    public static boolean conInter() {
        return INTER != null;
    }

    /**
     * Sin Inter (por ejemplo, al probar sin empaquetar), la primera familia
     * instalada entre las preferidas. No se pide la lista completa de fuentes:
     * armarla obliga a Java a leerlas todas y retrasa la apertura.
     */
    private static String elegirFamilia() {
        for (String candidata : candidatas()) {
            if (estaInstalada(candidata)) return candidata;
        }
        return Font.SANS_SERIF;
    }

    private static String[] candidatas() {
        String sistema = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
        if (sistema.contains("win")) return new String[]{"Segoe UI", "Roboto"};
        if (sistema.contains("mac")) return new String[]{"Helvetica Neue", "Roboto"};
        return new String[]{"Roboto", Font.SANS_SERIF};
    }

    /** Cuando una familia no existe, Java entrega en su lugar la fuente genérica "Dialog". */
    private static boolean estaInstalada(String familia) {
        return new Font(familia, Font.PLAIN, 12).getFamily(Locale.ENGLISH).equalsIgnoreCase(familia);
    }

    /** Negrita = Inter SemiBold: se ve más fina y moderna que una negrita completa. */
    public static Font fuente(int estilo, float tamano) {
        if (INTER != null) {
            Font base = ((estilo & Font.BOLD) != 0 && INTER_SEMI != null) ? INTER_SEMI : INTER;
            return base.deriveFont(Font.PLAIN, tamano);
        }
        return new Font(FAMILIA, estilo, 1).deriveFont(tamano);
    }

    /** Fuente pequeña con letras espaciadas, para títulos de sección. */
    public static Font fuenteEtiqueta() {
        return fuente(Font.BOLD, 11f).deriveFont(Map.of(TextAttribute.TRACKING, 0.08f));
    }

    // ---- Utilidades de dibujo ----

    public static void suavizar(Graphics2D g) {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
    }

    /** Mezcla dos colores: t = 0 devuelve a, t = 1 devuelve b. */
    public static Color mezclar(Color a, Color b, float t) {
        return new Color(
                Math.round(a.getRed()   + (b.getRed()   - a.getRed())   * t),
                Math.round(a.getGreen() + (b.getGreen() - a.getGreen()) * t),
                Math.round(a.getBlue()  + (b.getBlue()  - a.getBlue())  * t));
    }
}