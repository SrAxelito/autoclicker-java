package autoclicker.ui;

import autoclicker.ui.componentes.BarraLateral;
import autoclicker.ui.componentes.BarraLateral.Icono;

import java.util.Map;

/** Cómo se muestra cada sección en la barra lateral: icono, grupo y una frase que la explica. */
final class Secciones {

    static final String GRUPO_AUTOMATICO = "Automático";
    static final String GRUPO_GRABAR = "Grabar y repetir";
    static final String GRUPO_AFK = "Juegos AFK";

    static final BarraLateral.Item OPCIONES = new BarraLateral.Item("Opciones", Icono.OPCIONES, null, true);

    private record Datos(Icono icono, String grupo, String descripcion) { }

    private static final Map<String, Datos> DATOS = Map.of(
            "Autoclicker", new Datos(Icono.CURSOR, GRUPO_AUTOMATICO,
                    "Clics automáticos donde esté el cursor o en puntos fijos"),
            "Autoteclado", new Datos(Icono.TECLADO, GRUPO_AUTOMATICO,
                    "Pulsa, mantiene o alterna teclas por ti"),
            "Mouse", new Datos(Icono.MOUSE, GRUPO_GRABAR,
                    "Graba lo que haces con el mouse y lo repite igual"),
            "Teclado", new Datos(Icono.GRABAR_TECLADO, GRUPO_GRABAR,
                    "Graba lo que escribes y lo repite igual"),
            "Mouse + Teclado", new Datos(Icono.GRABAR_TODO, GRUPO_GRABAR,
                    "Graba mouse y teclado juntos y los repite"),
            "Rutinas", new Datos(Icono.RUTINA, GRUPO_AFK,
                    "Secuencias de pasos hechas a mano: clic, tecla, esperar, mover…"),
            "Anti-AFK", new Datos(Icono.ANTI_AFK, GRUPO_AFK,
                    "Un gesto pequeño cada cierto tiempo para que no te saquen"),
            "Opciones", new Datos(Icono.OPCIONES, null,
                    "Tema, parada de emergencia, modo AFK, perfiles y más"));

    private Secciones() { }

    static BarraLateral.Item itemDe(String titulo) {
        Datos d = DATOS.get(titulo);
        if (d == null) return new BarraLateral.Item(titulo, Icono.CURSOR, null, false);
        return new BarraLateral.Item(titulo, d.icono(), d.grupo(), false);
    }

    static String descripcion(String titulo) {
        Datos d = DATOS.get(titulo);
        return (d == null) ? "" : d.descripcion();
    }
}
