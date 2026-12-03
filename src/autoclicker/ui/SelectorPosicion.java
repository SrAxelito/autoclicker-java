package autoclicker.ui;

import autoclicker.modelo.ConfiguracionClics;
import autoclicker.modelo.Posicion;
import autoclicker.ui.componentes.BotonModerno;
import autoclicker.ui.componentes.ControlSegmentado;
import autoclicker.ui.componentes.Etiqueta;
import autoclicker.ui.tema.Tema;

import javax.swing.JPanel;
import javax.swing.Timer;
import java.awt.BorderLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.MouseInfo;
import java.awt.PointerInfo;
import java.util.ArrayList;
import java.util.List;

/**
 * Elige dónde caen los clics: donde esté el cursor o en uno o varios puntos
 * fijos. Con varios puntos, cada clic va al siguiente (1 → 2 → 3 → 1…).
 *
 * Cada punto se toma con una cuenta regresiva: el usuario pulsa "Agregar
 * punto", lleva el mouse al lugar deseado y a los 3 segundos se guarda esa
 * posición. Se lee con MouseInfo, que usa las mismas coordenadas que Robot
 * (también con la escala de pantalla de Windows y con varios monitores).
 */
// Hereda Serializable de Swing, pero nunca se serializa: el aviso "serial" no aplica.
@SuppressWarnings("serial")
final class SelectorPosicion extends JPanel {

    private static final int SEGUNDOS_PARA_ELEGIR = 3;

    private final ControlSegmentado<Boolean> modo =
            new ControlSegmentado<>(new Boolean[]{false, true}, new String[]{"Cursor", "Puntos fijos"});
    private final Etiqueta texto = new Etiqueta("", Etiqueta.Rol.SUAVE, Tema.fuente(Font.PLAIN, 12f));
    private final BotonModerno agregarBtn = new BotonModerno("Agregar punto", BotonModerno.Variante.SECUNDARIO);
    private final BotonModerno quitarBtn = new BotonModerno("Quitar último", BotonModerno.Variante.SECUNDARIO);
    private final Timer cuentaRegresiva;

    /** Puntos elegidos; se recuerdan aunque ahora se use el cursor. */
    private final List<Posicion> puntos = new ArrayList<>();
    private int segundosRestantes;
    private Runnable alCambiar = () -> { };
    private Runnable alCambiarPuntos = () -> { };

    SelectorPosicion() {
        super(new BorderLayout(0, 8));
        setOpaque(false);

        JPanel botones = new JPanel(new GridLayout(1, 2, 8, 0));
        botones.setOpaque(false);
        botones.add(agregarBtn);
        botones.add(quitarBtn);

        JPanel fila = new JPanel(new BorderLayout(12, 0));
        fila.setOpaque(false);
        fila.add(texto, BorderLayout.CENTER);
        fila.add(botones, BorderLayout.EAST);

        add(modo, BorderLayout.NORTH);
        add(fila, BorderLayout.CENTER);

        cuentaRegresiva = new Timer(1000, e -> avanzarCuenta());
        agregarBtn.addActionListener(e -> empezarAElegir());
        quitarBtn.addActionListener(e -> quitarUltimo());
        modo.alCambiar(fijo -> {
            // Al pasar a "Puntos fijos" sin ningún punto, se pide el primero.
            if (Boolean.TRUE.equals(fijo) && puntos.isEmpty() && !eligiendo()) empezarAElegir();
            mostrar();
            alCambiar.run();
        });
        mostrar();
    }

    /** Se ejecuta cuando cambia el modo o los puntos. */
    void setAlCambiar(Runnable accion) {
        this.alCambiar = (accion != null) ? accion : () -> { };
    }

    /** Se ejecuta cuando se agrega o quita un punto (para recordarlos). */
    void setAlCambiarPuntos(Runnable accion) {
        this.alCambiarPuntos = (accion != null) ? accion : () -> { };
    }

    /** Los puntos fijos para la sesión; vacío si los clics van al cursor. */
    List<Posicion> getPuntos() {
        return Boolean.TRUE.equals(modo.getSeleccion()) ? List.copyOf(puntos) : List.of();
    }

    /** Todos los puntos elegidos, se usen ahora o no. */
    List<Posicion> getPuntosElegidos() {
        return List.copyOf(puntos);
    }

    /** true si los clics irán a puntos fijos. */
    boolean usaPuntoFijo() {
        return !getPuntos().isEmpty();
    }

    /**
     * @param actuales los puntos configurados; vacío para usar el cursor
     * @param ultimos  los últimos puntos elegidos (se muestran aunque se use el cursor)
     */
    void setPuntos(List<Posicion> actuales, List<Posicion> ultimos) {
        puntos.clear();
        puntos.addAll(actuales.isEmpty() ? ultimos : actuales);
        modo.setSeleccion(!actuales.isEmpty());
        mostrar();
    }

    /** Si estaba contando para tomar un punto, lo deja como estaba. */
    void cancelarEleccion() {
        if (!eligiendo()) return;
        cuentaRegresiva.stop();
        if (puntos.isEmpty()) modo.setSeleccion(false);
        mostrar();
    }

    @Override
    public void setEnabled(boolean habilitado) {
        super.setEnabled(habilitado);
        if (!habilitado) cancelarEleccion();
        modo.setEnabled(habilitado);
        mostrar();
    }

    /** Texto que describe los puntos, por ejemplo "3 puntos en rotación: 1 (150, 300) → 2 (400, 220) → …". */
    static String describir(List<Posicion> puntos, boolean enUso) {
        if (puntos.isEmpty()) return "Clic donde esté el cursor";
        if (!enUso) {
            return "Clic donde esté el cursor · " + (puntos.size() == 1
                    ? "último punto: " + puntos.get(0)
                    : puntos.size() + " puntos guardados");
        }
        if (puntos.size() == 1) return "Clic en " + puntos.get(0);
        StringBuilder sb = new StringBuilder(puntos.size() + " puntos en rotación: ");
        for (int i = 0; i < puntos.size(); i++) {
            if (i > 0) sb.append(" → ");
            Posicion p = puntos.get(i);
            sb.append(i + 1).append(" (").append(p.x()).append(", ").append(p.y()).append(')');
        }
        return sb.toString();
    }

    // ---- Lógica interna ----

    private boolean eligiendo() {
        return cuentaRegresiva.isRunning();
    }

    private void empezarAElegir() {
        if (puntos.size() >= ConfiguracionClics.MAXIMO_PUNTOS) return;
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
            puntos.add(tomada);
            modo.setSeleccion(true);
            alCambiarPuntos.run();
        } else if (puntos.isEmpty()) {
            modo.setSeleccion(false);
        }
        mostrar();
        alCambiar.run();
    }

    private void quitarUltimo() {
        if (puntos.isEmpty()) return;
        puntos.remove(puntos.size() - 1);
        if (puntos.isEmpty()) modo.setSeleccion(false);
        alCambiarPuntos.run();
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
        String descripcion = describir(puntos, fijo);
        if (eligiendo()) {
            texto.setText("Lleva el mouse al punto " + (puntos.size() + 1) + "… " + segundosRestantes);
            agregarBtn.setText("En " + segundosRestantes + " s");
        } else {
            texto.setText(descripcion);
            agregarBtn.setText(puntos.isEmpty() ? "Elegir punto" : "Agregar punto");
        }
        // Con varios puntos el texto puede no caber: completo al pasar el mouse
        texto.setToolTipText(puntos.size() > 1 ? descripcion : null);
        boolean libre = isEnabled() && !eligiendo();
        agregarBtn.setEnabled(libre && puntos.size() < ConfiguracionClics.MAXIMO_PUNTOS);
        quitarBtn.setEnabled(libre && !puntos.isEmpty());
        texto.setAtenuada(!isEnabled());
    }
}
