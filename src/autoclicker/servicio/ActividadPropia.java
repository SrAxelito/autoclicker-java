package autoclicker.servicio;

import java.util.concurrent.ConcurrentHashMap;
import java.util.Map;

/**
 * Lo último que hizo el propio programa con el mouse y el teclado. La escucha
 * global también recibe los clics y teclas que genera Robot; con esto se
 * distinguen de los del usuario (ver {@link VigilanteUsuario}).
 */
public final class ActividadPropia {

    /** Hasta cuánto después de una acción propia se considera que el aviso es suyo. */
    static final long VENTANA_NS = 250_000_000L;

    private static final ActividadPropia GLOBAL = new ActividadPropia();

    private volatile long ultimoBotonNs = Long.MIN_VALUE / 2;
    private volatile long ultimoMovimientoNs = Long.MIN_VALUE / 2;
    private final Map<Integer, Long> teclas = new ConcurrentHashMap<>();

    public static ActividadPropia global() {
        return GLOBAL;
    }

    void boton(long ahoraNs) { ultimoBotonNs = ahoraNs; }

    void movimiento(long ahoraNs) {
        ultimoMovimientoNs = ahoraNs;
    }

    /** @param codigoJava código de KeyEvent */
    void tecla(int codigoJava, long ahoraNs) { teclas.put(codigoJava, ahoraNs); }

    boolean esBotonPropio(long ahoraNs) {
        return ahoraNs - ultimoBotonNs < VENTANA_NS;
    }

    /**
     * Un movimiento justo después de que el programa movió el cursor. No se
     * comparan las coordenadas: con la escala de pantalla de Windows la escucha
     * global y Robot pueden no medir igual.
     */
    boolean esMovimientoPropio(long ahoraNs) {
        return ahoraNs - ultimoMovimientoNs < VENTANA_NS;
    }

    boolean esTeclaPropia(int codigoJava, long ahoraNs) {
        Long cuando = teclas.get(codigoJava);
        return cuando != null && ahoraNs - cuando < VENTANA_NS;
    }
}
