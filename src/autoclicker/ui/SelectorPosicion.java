package autoclicker.ui;

import autoclicker.modelo.Posicion;
import autoclicker.ui.componentes.BotonModerno;
import autoclicker.ui.componentes.ControlSegmentado;
import autoclicker.ui.componentes.Etiqueta;
import autoclicker.ui.tema.Tema;

import javax.swing.JPanel;
import javax.swing.Timer;
import java.awt.BorderLayout;
import java.awt.Font;
import java.awt.MouseInfo;
import java.awt.PointerInfo;

/**
 * Elige dónde caen los clics: donde esté el cursor o en un punto fijo.
 *
 * El punto se toma con una cuenta regresiva: el usuario pulsa "Elegir punto",
 * lleva el mouse al lugar deseado y a los 3 segundos se guarda esa posición.
 * Se lee con MouseInfo, que usa las mismas coordenadas que Robot (también con
 * la escala de pantalla de Windows y con varios monitores).
 */
// Hereda Serializable de Swing, pero nunca se serializa: el aviso "serial" no aplica.
@SuppressWarnings("serial")
final class SelectorPosicion extends JPanel {

    private static final int SEGUNDOS_PARA_ELEGIR = 3;

    private final ControlSegmentado<Boolean> modo =
            new ControlSegmentado<>(new Boolean[]{false, true}, new String[]{"Cursor", "Punto fijo"});
    private final Etiqueta punto = new Etiqueta("", Etiqueta.Rol.SUAVE, Tema.fuente(Font.PLAIN, 12f));
    private final BotonModerno elegirBtn = new BotonModerno("Elegir punto", BotonModerno.Variante.SECUNDARIO);
    private final Timer cuentaRegresiva;

    /** Último punto elegido; se recuerda aunque ahora se use el cursor. */
    private Posicion ultimo;
    private int segundosRestantes;
    private Runnable alCambiar = () -> { };

    SelectorPosicion() {
        super(new BorderLayout(0, 8));
        setOpaque(false);

        JPanel fila = new JPanel(new BorderLayout(12, 0));
        fila.setOpaque(false);
        fila.add(punto, BorderLayout.CENTER);
        fila.add(elegirBtn, BorderLayout.EAST);

        add(modo, BorderLayout.NORTH);
        add(fila, BorderLayout.CENTER);

        cuentaRegresiva = new Timer(1000, e -> avanzarCuenta());
        elegirBtn.addActionListener(e -> empezarAElegir());
        modo.alCambiar(fijo -> {
            // Al pasar a "Punto fijo" sin ningún punto elegido, se pide elegirlo.
            if (Boolean.TRUE.equals(fijo) && ultimo == null && !eligiendo()) empezarAElegir();
            mostrar();
            alCambiar.run();
        });
        mostrar();
    }

    /** Se ejecuta cuando cambia el modo o el punto elegido. */
    void setAlCambiar(Runnable accion) {
        this.alCambiar = (accion != null) ? accion : () -> { };
    }

    /** El punto fijo para la sesión, o null si los clics van al cursor. */
    Posicion getPosicion() {
        return (Boolean.TRUE.equals(modo.getSeleccion()) && ultimo != null) ? ultimo : null;
    }

    /** true si los clics irán a un punto fijo. */
    boolean usaPuntoFijo() {
        return getPosicion() != null;
    }

    /**
     * @param actual el punto fijo configurado, o null para usar el cursor
     * @param ultimo el último punto elegido (se muestra aunque se use el cursor); puede ser null
     */
    void setPosicion(Posicion actual, Posicion ultimo) {
        this.ultimo = (actual != null) ? actual : ultimo;
        modo.setSeleccion(actual != null);
        mostrar();
    }

    /** Si estaba contando para tomar el punto, lo deja como estaba. */
    void cancelarEleccion() {
        if (!eligiendo()) return;
        cuentaRegresiva.stop();
        if (ultimo == null) modo.setSeleccion(false);
        mostrar();
    }

    @Override
    public void setEnabled(boolean habilitado) {
        super.setEnabled(habilitado);
        if (!habilitado) cancelarEleccion();
        modo.setEnabled(habilitado);
        mostrar();
    }

    // ---- Lógica interna ----

    private boolean eligiendo() {
        return cuentaRegresiva.isRunning();
    }

    private void empezarAElegir() {
        segundosRestantes = SEGUNDOS_PARA_ELEGIR;
        cuentaRegresiva.restart();
        mostrar();
    }

    private void avanzarCuenta() {
        segundosRestantes--;
        if (segundosRestantes > 0) {
            mostrar();
            return;
        }
        cuentaRegresiva.stop();
        Posicion tomada = posicionDelMouse();
        if (tomada != null) {
            ultimo = tomada;
            modo.setSeleccion(true);
        } else if (ultimo == null) {
            modo.setSeleccion(false);
        }
        mostrar();
        alCambiar.run();
    }

    private static Posicion posicionDelMouse() {
        try {
            PointerInfo info = MouseInfo.getPointerInfo();
            return (info == null) ? null : new Posicion(info.getLocation().x, info.getLocation().y);
        } catch (RuntimeException e) {
            return null;   // sin pantalla (headless) o sin mouse
        }
    }

    private void mostrar() {
        boolean fijo = Boolean.TRUE.equals(modo.getSeleccion());
        if (eligiendo()) {
            punto.setText("Lleva el mouse al punto deseado… " + segundosRestantes);
            elegirBtn.setText("Tomando en " + segundosRestantes + " s");
        } else {
            elegirBtn.setText("Elegir punto");
            if (fijo && ultimo != null) {
                punto.setText("Clic en " + ultimo);
            } else if (ultimo != null) {
                punto.setText("Clic donde esté el cursor · último punto: " + ultimo);
            } else {
                punto.setText("Clic donde esté el cursor");
            }
        }
        elegirBtn.setEnabled(isEnabled() && !eligiendo());
        punto.setAtenuada(!isEnabled());
    }
}
