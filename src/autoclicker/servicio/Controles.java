package autoclicker.servicio;

/**
 * Lo que los servicios necesitan para mover el mouse y pulsar teclas.
 *
 * En el programa lo hace {@link ControlesRobot} con java.awt.Robot; en las
 * pruebas, una versión falsa que solo anota lo que se le pidió, para poder
 * comprobar el comportamiento sin mover el mouse de verdad (y en equipos sin
 * pantalla, donde Robot no existe).
 */
public interface Controles {

    void mouseMove(int x, int y);

    /** @param mascara la de InputEvent.getMaskForButton(boton) */
    void mousePress(int mascara);

    void mouseRelease(int mascara);

    void mouseWheel(int giro);

    /** @param codigo código de tecla de java.awt.event.KeyEvent */
    void keyPress(int codigo);

    void keyRelease(int codigo);

    /** Dónde está el cursor (para los movimientos relativos), o null si no se sabe. */
    default java.awt.Point posicionMouse() {
        return null;
    }

    /** Color del punto (x, y) de la pantalla como 0xRRGGBB, o -1 si no se puede leer. */
    default int colorEn(int x, int y) {
        return -1;
    }
}
