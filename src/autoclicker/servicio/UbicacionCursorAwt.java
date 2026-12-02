package autoclicker.servicio;

import java.awt.GraphicsDevice;
import java.awt.GraphicsEnvironment;
import java.awt.MouseInfo;
import java.awt.PointerInfo;

/**
 * Comprueba si el cursor se encuentra en el dispositivo de pantalla objetivo
 * utilizando la API de AWT.
 *
 * El dispositivo de pantalla se resuelve al instanciar este objeto (al inicio
 * de la sesión) para no consultar el entorno gráfico en cada clic. Solo
 * mientras el cursor está fuera se vuelve a resolver: así se nota si el
 * monitor se desconectó o si se conectó después de iniciar la sesión.
 */
public class UbicacionCursorAwt implements UbicacionCursor {

    /** Índice del monitor objetivo, o -1 si se creó a partir de un dispositivo concreto. */
    private final int monitor;
    private volatile GraphicsDevice dispositivoObjetivo;

    public UbicacionCursorAwt(int monitor) {
        this.monitor = monitor;
        this.dispositivoObjetivo = resolverDispositivo(monitor);
    }

    public UbicacionCursorAwt(GraphicsDevice dispositivoObjetivo) {
        this.monitor = -1;
        this.dispositivoObjetivo = dispositivoObjetivo;
    }

    private static GraphicsDevice resolverDispositivo(int monitor) {
        if (monitor < 0) return null;
        try {
            GraphicsDevice[] pantallas = GraphicsEnvironment
                    .getLocalGraphicsEnvironment()
                    .getScreenDevices();
            if (monitor < pantallas.length) {
                return pantallas[monitor];
            }
        } catch (Exception e) {
            // En entornos headless o errores del subsistema gráfico
        }
        return null;
    }

    @Override
    public boolean estaEnMonitorObjetivo() {
        GraphicsDevice objetivo = dispositivoObjetivo;
        if (objetivo == null) {
            return false;
        }
        try {
            PointerInfo info = MouseInfo.getPointerInfo();
            if (info == null) {
                return false;
            }
            return objetivo.equals(info.getDevice());
        } catch (Exception e) {
            return false;
        }
    }

    @Override
    public boolean monitorConectado() {
        if (monitor < 0) {
            return dispositivoObjetivo != null;
        }
        // Se vuelve a resolver: el monitor pudo desconectarse o conectarse
        // (con otro objeto GraphicsDevice) desde que empezó la sesión.
        dispositivoObjetivo = resolverDispositivo(monitor);
        return dispositivoObjetivo != null;
    }
}
