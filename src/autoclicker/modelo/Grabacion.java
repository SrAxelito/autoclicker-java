package autoclicker.modelo;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Secuencia de acciones grabadas y cuánto duró la grabación.
 * Es inmutable: grabar de nuevo crea otra Grabacion.
 */
public record Grabacion(List<EventoMacro> eventos, long duracionMs) {

    public static final Grabacion VACIA = new Grabacion(List.of(), 0);

    public Grabacion {
        eventos = List.copyOf(eventos);
        if (duracionMs < 0) throw new IllegalArgumentException("La duración no puede ser negativa.");
    }

    public boolean estaVacia() {
        return eventos.isEmpty();
    }

    /** Total de acciones grabadas (movimientos, clics, rueda y teclas). */
    public int cantidadAcciones() {
        return eventos.size();
    }

    /**
     * Solo las acciones que corresponden a ese tipo de grabación: por ejemplo,
     * al cargar en la pestaña "Mouse" un archivo grabado con mouse y teclado.
     * La duración se conserva.
     *
     * @return esta misma grabación si no hay nada que quitar
     */
    public Grabacion soloDe(TipoGrabacion tipo) {
        List<EventoMacro> filtrados = eventos.stream()
                .filter(e -> esDeTeclado(e) ? tipo.incluyeTeclado() : tipo.incluyeMouse())
                .toList();
        return (filtrados.size() == eventos.size()) ? this : new Grabacion(filtrados, duracionMs);
    }

    private static boolean esDeTeclado(EventoMacro evento) {
        return evento instanceof EventoMacro.PresionTecla || evento instanceof EventoMacro.SueltaTecla;
    }

    public long cantidadClics() {
        return eventos.stream().filter(e -> e instanceof EventoMacro.PresionBoton).count();
    }

    /**
     * Pulsaciones de teclas. Al mantener una tecla, el teclado repite el aviso
     * de "presionada" muchas veces antes de soltarla; todas esas repeticiones
     * cuentan como una sola pulsación.
     */
    public long cantidadTeclas() {
        Set<Integer> sostenidas = new HashSet<>();
        long pulsaciones = 0;
        for (EventoMacro evento : eventos) {
            if (evento instanceof EventoMacro.PresionTecla presion) {
                if (sostenidas.add(presion.codigoTecla())) pulsaciones++;
            } else if (evento instanceof EventoMacro.SueltaTecla suelta) {
                sostenidas.remove(suelta.codigoTecla());
            }
        }
        return pulsaciones;
    }
}