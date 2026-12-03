package autoclicker.modelo;

import autoclicker.modelo.EventoMacro.MovimientoMouse;
import autoclicker.modelo.EventoMacro.PresionBoton;
import autoclicker.modelo.EventoMacro.PresionTecla;
import autoclicker.modelo.EventoMacro.RuedaMouse;
import autoclicker.modelo.EventoMacro.SueltaBoton;
import autoclicker.modelo.EventoMacro.SueltaTecla;

import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Cambios a una grabación: quitar partes, acortar las pausas largas, quitar
 * los movimientos del mouse o la tecla con la que se detuvo. Cada cambio
 * devuelve una grabación nueva, siempre "equilibrada" (nunca deja una tecla
 * o un botón presionado sin soltar).
 */
public final class EdicionGrabacion {

    private EdicionGrabacion() { }

    /**
     * Una fila del editor: un evento, o varios movimientos seguidos del mouse
     * juntos (en una grabación hay cientos).
     *
     * @param desde índice del primer evento de la fila
     * @param hasta índice siguiente al último (exclusivo)
     */
    public record Fila(int desde, int hasta, long tiempoMs, String texto) { }

    public static List<Fila> filas(Grabacion g) {
        List<Fila> filas = new ArrayList<>();
        List<EventoMacro> e = g.eventos();
        int i = 0;
        while (i < e.size()) {
            if (e.get(i) instanceof MovimientoMouse) {
                int j = i;
                while (j < e.size() && e.get(j) instanceof MovimientoMouse) j++;
                MovimientoMouse ultimo = (MovimientoMouse) e.get(j - 1);
                String texto = (j - i == 1)
                        ? "Mover el mouse a X: " + ultimo.x() + ", Y: " + ultimo.y()
                        : "Mover el mouse hasta X: " + ultimo.x() + ", Y: " + ultimo.y() + "  (" + (j - i) + " puntos)";
                filas.add(new Fila(i, j, e.get(i).tiempoMs(), texto));
                i = j;
            } else {
                filas.add(new Fila(i, i + 1, e.get(i).tiempoMs(), describir(e.get(i))));
                i++;
            }
        }
        return filas;
    }

    static String describir(EventoMacro e) {
        return switch (e) {
            case MovimientoMouse m -> "Mover el mouse a X: " + m.x() + ", Y: " + m.y();
            case PresionBoton p -> "Presionar " + boton(p.boton()) + " en X: " + p.x() + ", Y: " + p.y();
            case SueltaBoton s -> "Soltar " + boton(s.boton());
            case RuedaMouse r -> "Rueda " + (r.giro() > 0 ? "abajo" : "arriba") + " (" + Math.abs(r.giro()) + ")";
            case PresionTecla t -> "Presionar " + KeyEvent.getKeyText(t.codigoTecla());
            case SueltaTecla t -> "Soltar " + KeyEvent.getKeyText(t.codigoTecla());
        };
    }

    private static String boton(int mascara) {
        if (mascara == InputEvent.BUTTON1_DOWN_MASK) return "clic izquierdo";
        if (mascara == InputEvent.BUTTON3_DOWN_MASK) return "clic derecho";
        if (mascara == InputEvent.BUTTON2_DOWN_MASK) return "clic central";
        return "botón " + mascara;
    }

    /** "1,25 s" para la columna de tiempo. */
    public static String tiempo(long ms) {
        return String.format(Locale.forLanguageTag("es"), "%.2f s", ms / 1000.0);
    }

    /**
     * Quita los eventos [desde, hasta) y adelanta los siguientes lo que duraba
     * ese trozo, para que no quede un hueco.
     */
    public static Grabacion quitar(Grabacion g, int desde, int hasta) {
        List<EventoMacro> e = g.eventos();
        validar(e, desde, hasta);
        long inicio = e.get(desde).tiempoMs();
        long fin = (hasta < e.size()) ? e.get(hasta).tiempoMs() : g.duracionMs();
        long corrimiento = Math.max(0, fin - inicio);
        List<EventoMacro> nuevos = new ArrayList<>(e.subList(0, desde));
        for (EventoMacro ev : e.subList(hasta, e.size())) nuevos.add(conTiempo(ev, ev.tiempoMs() - corrimiento));
        return equilibrada(nuevos, g.duracionMs() - corrimiento);
    }

    /** Se queda solo con los eventos [desde, hasta), empezando en 0. */
    public static Grabacion quedarse(Grabacion g, int desde, int hasta) {
        List<EventoMacro> e = g.eventos();
        validar(e, desde, hasta);
        long inicio = e.get(desde).tiempoMs();
        List<EventoMacro> nuevos = new ArrayList<>();
        for (EventoMacro ev : e.subList(desde, hasta)) nuevos.add(conTiempo(ev, ev.tiempoMs() - inicio));
        long fin = e.get(hasta - 1).tiempoMs() - inicio;
        return equilibrada(nuevos, fin);
    }

    /** Toda pausa más larga que {@code maximoMs} (también al principio y al final) queda en {@code maximoMs}. */
    public static Grabacion acortarPausas(Grabacion g, long maximoMs) {
        if (maximoMs < 0) throw new IllegalArgumentException("El máximo no puede ser negativo.");
        List<EventoMacro> nuevos = new ArrayList<>();
        long anteriorOriginal = 0;
        long anteriorNuevo = 0;
        for (EventoMacro ev : g.eventos()) {
            long pausa = ev.tiempoMs() - anteriorOriginal;
            long nuevo = anteriorNuevo + Math.min(pausa, maximoMs);
            nuevos.add(conTiempo(ev, nuevo));
            anteriorOriginal = ev.tiempoMs();
            anteriorNuevo = nuevo;
        }
        long finNuevo = anteriorNuevo + Math.min(g.duracionMs() - anteriorOriginal, maximoMs);
        return equilibrada(nuevos, finNuevo);
    }

    /** Sin los movimientos del mouse (los clics conservan su posición). */
    public static Grabacion sinMovimientos(Grabacion g) {
        List<EventoMacro> nuevos = g.eventos().stream().filter(e -> !(e instanceof MovimientoMouse)).toList();
        return equilibrada(new ArrayList<>(nuevos), g.duracionMs());
    }

    /**
     * Quita del final las pulsaciones de esas teclas (la del atajo con que se
     * detuvo la grabación y sus modificadores) y lo que dura la grabación después.
     *
     * @param codigos códigos de KeyEvent
     * @param ventanaMs solo se miran los últimos milisegundos
     */
    public static Grabacion sinTeclasAlFinal(Grabacion g, Set<Integer> codigos, long ventanaMs) {
        List<EventoMacro> nuevos = new ArrayList<>(g.eventos());
        long desde = g.duracionMs() - ventanaMs;
        boolean cambio = nuevos.removeIf(e -> e.tiempoMs() >= desde
                && ((e instanceof PresionTecla p && codigos.contains(p.codigoTecla()))
                    || (e instanceof SueltaTecla s && codigos.contains(s.codigoTecla()))));
        if (!cambio) return g;
        long fin = nuevos.isEmpty() ? 0 : nuevos.get(nuevos.size() - 1).tiempoMs();
        return equilibrada(nuevos, fin);
    }

    /**
     * Quita las sueltas sin su presión y agrega al final las sueltas que faltan,
     * para que la reproducción nunca deje teclas ni botones pegados.
     */
    public static void equilibrar(List<EventoMacro> lista, long fin) {
        Map<Integer, Integer> teclas = new HashMap<>();
        Map<Integer, Integer> botones = new HashMap<>();
        int x = 0;
        int y = 0;
        Iterator<EventoMacro> it = lista.iterator();
        while (it.hasNext()) {
            EventoMacro e = it.next();
            switch (e) {
                case MovimientoMouse m -> { x = m.x(); y = m.y(); }
                case PresionTecla t -> teclas.merge(t.codigoTecla(), 1, Integer::sum);
                case SueltaTecla t -> { if (!quitarUno(teclas, t.codigoTecla())) it.remove(); }
                case PresionBoton b -> { botones.merge(b.boton(), 1, Integer::sum); x = b.x(); y = b.y(); }
                case SueltaBoton b -> { if (!quitarUno(botones, b.boton())) it.remove(); }
                case RuedaMouse r -> { }
            }
        }
        for (int codigo : teclas.keySet()) lista.add(new SueltaTecla(fin, codigo));
        for (int boton : botones.keySet()) lista.add(new SueltaBoton(fin, boton, x, y));
    }

    private static boolean quitarUno(Map<Integer, Integer> presionados, int codigo) {
        Integer n = presionados.get(codigo);
        if (n == null) return false;
        if (n == 1) presionados.remove(codigo); else presionados.put(codigo, n - 1);
        return true;
    }

    private static Grabacion equilibrada(List<EventoMacro> eventos, long duracion) {
        long fin = Math.max(0, duracion);
        for (EventoMacro e : eventos) fin = Math.max(fin, e.tiempoMs());
        equilibrar(eventos, fin);
        return new Grabacion(eventos, fin);
    }

    private static void validar(List<EventoMacro> e, int desde, int hasta) {
        if (desde < 0 || hasta > e.size() || desde >= hasta) {
            throw new IllegalArgumentException("Selección fuera de la grabación.");
        }
    }

    private static EventoMacro conTiempo(EventoMacro e, long t) {
        long tiempo = Math.max(0, t);
        return switch (e) {
            case MovimientoMouse m -> new MovimientoMouse(tiempo, m.x(), m.y());
            case PresionBoton p -> new PresionBoton(tiempo, p.boton(), p.x(), p.y());
            case SueltaBoton s -> new SueltaBoton(tiempo, s.boton(), s.x(), s.y());
            case RuedaMouse r -> new RuedaMouse(tiempo, r.giro());
            case PresionTecla p -> new PresionTecla(tiempo, p.codigoTecla());
            case SueltaTecla s -> new SueltaTecla(tiempo, s.codigoTecla());
        };
    }
}
