package autoclicker.servicio;

import autoclicker.modelo.Atajo;

import java.awt.event.KeyEvent;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Set;

/**
 * Presionar y soltar teclas con sus modificadores, en el orden correcto, y
 * llevar la cuenta de lo presionado para poder soltarlo siempre. Lo usan el
 * autoteclado y las rutinas.
 */
final class Teclas {

    private static final int[][] MODIFICADORES = {
            {Atajo.CTRL, KeyEvent.VK_CONTROL}, {Atajo.ALT, KeyEvent.VK_ALT},
            {Atajo.SHIFT, KeyEvent.VK_SHIFT}, {Atajo.META, KeyEvent.VK_META}};

    private Teclas() { }

    /** true si Robot puede pulsar esa tecla. */
    static boolean sePuedePulsar(Atajo tecla) {
        int codigo = ConversorTeclas.aCodigoJava(tecla.codigo());
        return codigo != KeyEvent.VK_UNDEFINED && codigo > 0;
    }

    /**
     * Presiona los modificadores y luego la tecla.
     * @param sostenidas se anota cada tecla presionada (para soltarla si algo falla)
     * @return lo presionado, para soltarlo en orden inverso con {@link #soltar}
     */
    static Deque<Integer> presionar(Controles controles, Atajo tecla, Set<Integer> sostenidas) {
        Deque<Integer> pulsadas = new ArrayDeque<>();
        for (int[] m : MODIFICADORES) {
            if ((tecla.modificadores() & m[0]) != 0) {
                controles.keyPress(m[1]);
                pulsadas.push(m[1]);
                sostenidas.add(m[1]);
            }
        }
        int codigo = ConversorTeclas.aCodigoJava(tecla.codigo());
        controles.keyPress(codigo);
        pulsadas.push(codigo);
        sostenidas.add(codigo);
        return pulsadas;
    }

    static void soltar(Controles controles, Deque<Integer> pulsadas, Set<Integer> sostenidas) {
        while (!pulsadas.isEmpty()) {
            int tecla = pulsadas.pop();
            try {
                controles.keyRelease(tecla);
            } catch (IllegalArgumentException ignorada) {
                // tecla que Robot no sabe soltar en este sistema
            }
            sostenidas.remove(tecla);
        }
    }

    /** Suelta todo lo que haya quedado presionado. */
    static void soltarTodo(Controles controles, Set<Integer> sostenidas) {
        for (int tecla : sostenidas) {
            try {
                controles.keyRelease(tecla);
            } catch (IllegalArgumentException ignorada) {
                // idem
            }
        }
        sostenidas.clear();
    }
}
