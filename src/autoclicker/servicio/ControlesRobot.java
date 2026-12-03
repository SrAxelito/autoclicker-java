package autoclicker.servicio;

import java.awt.Robot;

/**
 * Controles de verdad: delega en java.awt.Robot y anota cada acción en
 * {@link ActividadPropia}, para no confundirla con el usuario.
 */
public final class ControlesRobot implements Controles {

    private final Robot robot;

    public ControlesRobot(Robot robot) {
        this.robot = robot;
    }

    private final ActividadPropia actividad = ActividadPropia.global();

    @Override public void mouseMove(int x, int y) {
        actividad.movimiento(System.nanoTime());
        robot.mouseMove(x, y);
    }

    @Override public void mousePress(int mascara) {
        actividad.boton(System.nanoTime());
        robot.mousePress(mascara);
    }

    @Override public void mouseRelease(int mascara) {
        actividad.boton(System.nanoTime());
        robot.mouseRelease(mascara);
    }

    @Override public void mouseWheel(int giro) {
        actividad.boton(System.nanoTime());
        robot.mouseWheel(giro);
    }

    @Override public void keyPress(int codigo) {
        actividad.tecla(codigo, System.nanoTime());
        robot.keyPress(codigo);
    }

    @Override public java.awt.Point posicionMouse() {
        try {
            java.awt.PointerInfo info = java.awt.MouseInfo.getPointerInfo();
            return (info == null) ? null : info.getLocation();
        } catch (RuntimeException e) {
            return null;
        }
    }

    @Override public void keyRelease(int codigo) {
        actividad.tecla(codigo, System.nanoTime());
        robot.keyRelease(codigo);
    }

    @Override
    public int colorEn(int x, int y) {
        return robot.getPixelColor(x, y).getRGB() & 0xFFFFFF;
    }
}
