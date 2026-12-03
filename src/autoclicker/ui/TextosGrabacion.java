package autoclicker.ui;

import autoclicker.modelo.Grabacion;
import autoclicker.modelo.TipoGrabacion;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/**
 * Textos con los que la pestaña de grabación describe lo grabado.
 * Funciones puras, para poder probarlas sin interfaz.
 */
final class TextosGrabacion {

    private static final Locale ES = Locale.forLanguageTag("es");
    private static final DateTimeFormatter HORA = DateTimeFormatter.ofPattern("HH:mm", ES);
    private static final DateTimeFormatter DIA = DateTimeFormatter.ofPattern("d MMM", ES);

    private TextosGrabacion() { }

    /** Por ejemplo "12.3 s  ·  4 clics  ·  10 teclas". */
    static String resumen(Grabacion g, TipoGrabacion tipo) {
        StringBuilder sb = new StringBuilder(duracion(g.duracionMs()));
        if (tipo.incluyeMouse()) {
            sb.append("  ·  ").append(plural(g.cantidadClics(), "clic", "clics"));
        }
        if (tipo.incluyeTeclado()) {
            sb.append("  ·  ").append(plural(g.cantidadTeclas(), "tecla", "teclas"));
        }
        return sb.toString();
    }

    /**
     * Por ejemplo "523 acciones  ·  grabada hoy a las 20:15" o
     * "523 acciones  ·  cargada de rutina.json ayer a las 09:02".
     *
     * @param archivo nombre del archivo del que se cargó, o null si se grabó
     */
    static String detalle(Grabacion g, String archivo, Instant fecha, ZonedDateTime ahora) {
        String acciones = plural(g.cantidadAcciones(), "acción", "acciones");
        String origen = (archivo != null) ? "cargada de " + archivo : "grabada";
        return acciones + "  ·  " + origen + " " + cuando(fecha, ahora);
    }

    /** "hoy a las 20:15", "ayer a las 09:02" o "el 2 dic. a las 18:40". */
    static String cuando(Instant fecha, ZonedDateTime ahora) {
        ZoneId zona = ahora.getZone();
        ZonedDateTime momento = fecha.atZone(zona);
        LocalDate dia = momento.toLocalDate();
        LocalDate hoy = ahora.toLocalDate();
        String hora = " a las " + HORA.format(momento);
        if (dia.equals(hoy)) return "hoy" + hora;
        if (dia.equals(hoy.minusDays(1))) return "ayer" + hora;
        return "el " + DIA.format(momento) + hora;
    }

    /** "12.3 s" hasta un minuto; después "1 min 05 s" o "1 h 02 min". */
    static String duracion(long ms) {
        if (ms < 60_000) return String.format(ES, "%.1f s", ms / 1000.0);
        long segundos = ms / 1000;
        long horas = segundos / 3600;
        long minutos = (segundos % 3600) / 60;
        if (horas > 0) return String.format(ES, "%d h %02d min", horas, minutos);
        return String.format(ES, "%d min %02d s", minutos, segundos % 60);
    }

    static String plural(long n, String singular, String plural) {
        return n + " " + (n == 1 ? singular : plural);
    }
}
