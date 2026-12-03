package autoclicker.servicio;

import java.awt.Robot;

/** Controles de verdad: delega en java.awt.Robot. */
public final class ControlesRobot implements Controles {

    private final Robot robot;

    public ControlesRobot(Robot robot) {
        this.robot = robot;
    }

    @Override public void mouseMove(int x, int y)        { robot.mouseMove(x, y); }
    @Override public void mousePress(int mascara)       { robot.mousePress(mascara); }
    @Override public void mouseRelease(int mascara)     { robot.mouseRelease(mascara); }
    @Override public void mouseWheel(int giro)          { robot.mouseWheel(giro); }
    @Override public void keyPress(int codigo)          { robot.keyPress(codigo); }
    @Override public void keyRelease(int codigo)        { robot.keyRelease(codigo); }
}
