package autoclicker.servicio;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Controles que no mueven nada: anotan cada acción (en orden) y llevan la
 * cuenta de qué botones y teclas quedaron presionados. Los usa el hilo del
 * servicio y los lee la prueba, por eso todo es synchronized.
 */
final class ControlesFalsos implements Controles {

    private final List<String> acciones = new ArrayList<>();
    private final Set<Integer> botones = new HashSet<>();
    private final Set<Integer> teclas = new HashSet<>();

    private int x = 100;
    private int y = 100;

    @Override public synchronized void mouseMove(int x, int y) {
        acciones.add("mover " + x + "," + y);
        this.x = x;
        this.y = y;
    }

    @Override public synchronized java.awt.Point posicionMouse() { return new java.awt.Point(x, y); }

    /** Qué color "ve" en la pantalla (para los pasos de color). */
    volatile java.util.function.IntSupplier color = () -> -1;

    @Override public int colorEn(int x, int y) { return color.getAsInt(); }

    @Override public synchronized void mousePress(int mascara) {
        acciones.add("presionar " + mascara);
        botones.add(mascara);
    }

    @Override public synchronized void mouseRelease(int mascara) {
        acciones.add("soltar " + mascara);
        botones.remove(mascara);
    }

    @Override public synchronized void mouseWheel(int giro) { acciones.add("rueda " + giro); }

    @Override public synchronized void keyPress(int codigo) {
        acciones.add("tecla+ " + codigo);
        teclas.add(codigo);
    }

    @Override public synchronized void keyRelease(int codigo) {
        acciones.add("tecla- " + codigo);
        teclas.remove(codigo);
    }

    synchronized List<String> acciones() { return List.copyOf(acciones); }

    synchronized long contar(String prefijo) {
        return acciones.stream().filter(a -> a.startsWith(prefijo)).count();
    }

    synchronized boolean hayAlgoPresionado() { return !botones.isEmpty() || !teclas.isEmpty(); }

    synchronized Set<Integer> botonesPresionados() { return Set.copyOf(botones); }
}
