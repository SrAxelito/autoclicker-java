package autoclicker.servicio;

import com.sun.jna.Native;
import com.sun.jna.Pointer;
import com.sun.jna.win32.StdCallLibrary;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Ventanas abiertas en Windows: cuál está al frente y la lista de las
 * visibles (para elegir la del juego). Usa JNA para llamar a user32.dll.
 * En otros sistemas no hace nada: {@link #disponible()} devuelve false.
 */
public final class VentanasSistema {

    /** Las funciones de user32.dll que se usan. */
    private interface User32 extends StdCallLibrary {
        Pointer GetForegroundWindow();
        int GetWindowTextW(Pointer ventana, char[] texto, int largo);
        boolean IsWindowVisible(Pointer ventana);
        boolean EnumWindows(EnumWindowsProc alEncontrar, Pointer dato);

        interface EnumWindowsProc extends StdCallCallback {
            boolean callback(Pointer ventana, Pointer dato);
        }
    }

    private static final User32 USER32 = cargar();

    private VentanasSistema() { }

    private static User32 cargar() {
        if (!System.getProperty("os.name", "").toLowerCase(Locale.ROOT).contains("win")) return null;
        try {
            return Native.load("user32", User32.class);
        } catch (Throwable e) {   // librería nativa que no carga: la opción queda oculta
            return null;
        }
    }

    /** true si se puede saber qué ventana está al frente (solo Windows). */
    public static boolean disponible() {
        return USER32 != null;
    }

    /** Título de la ventana que está al frente, o null si no se puede saber. */
    public static String tituloAlFrente() {
        if (USER32 == null) return null;
        try {
            Pointer ventana = USER32.GetForegroundWindow();
            return (ventana == null) ? "" : titulo(ventana);
        } catch (RuntimeException | LinkageError e) {
            return null;
        }
    }

    /** Títulos de las ventanas visibles con título, sin repetir. */
    public static List<String> titulosVisibles() {
        List<String> titulos = new ArrayList<>();
        if (USER32 == null) return titulos;
        try {
            USER32.EnumWindows((ventana, dato) -> {
                if (USER32.IsWindowVisible(ventana)) {
                    String t = titulo(ventana);
                    if (!t.isBlank() && !titulos.contains(t)) titulos.add(t);
                }
                return true;
            }, null);
        } catch (RuntimeException | LinkageError e) {
            // se devuelve lo que se haya alcanzado a leer
        }
        return titulos;
    }

    private static String titulo(Pointer ventana) {
        char[] texto = new char[512];
        int largo = USER32.GetWindowTextW(ventana, texto, texto.length);
        return new String(texto, 0, Math.max(0, largo));
    }
}
