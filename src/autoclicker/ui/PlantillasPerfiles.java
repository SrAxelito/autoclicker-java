package autoclicker.ui;

import autoclicker.modelo.BotonMouse;
import autoclicker.modelo.ConfiguracionClics;
import autoclicker.modelo.ConfiguracionTecleo;
import autoclicker.persistencia.PreferenciasRepository;
import autoclicker.servicio.AtajoService;
import autoclicker.ui.componentes.CampoIntervalo;
import com.github.kwhat.jnativehook.keyboard.NativeKeyEvent;

import java.util.List;
import java.util.function.Consumer;

/**
 * Plantillas: ajustes listos para tipos de juego comunes. Se ponen encima de
 * los ajustes actuales (lo que no tocan se queda como estaba).
 */
final class PlantillasPerfiles {

    /** Una plantilla: nombre, para qué sirve y qué ajustes cambia. */
    record Plantilla(String nombre, String descripcion, Consumer<PreferenciasRepository> aplicar) { }

    private PlantillasPerfiles() { }

    static List<Plantilla> todas() {
        return List.of(
                new Plantilla("Clics rápidos",
                        "Autoclicker a 25 ms, clic izquierdo donde esté el cursor. Para juegos idle o clicker.",
                        p -> {
                            p.guardarConfiguracionClics(new ConfiguracionClics(25, 0, 3, BotonMouse.IZQUIERDO, false));
                            p.guardarUnidad("clics.unidadIntervalo", CampoIntervalo.Unidad.MS.name());
                        }),
                new Plantilla("Mantener clic",
                        "Mantiene el clic izquierdo apretado. Para minar, cargar ataques o pescar.",
                        p -> {
                            p.guardarConfiguracionClics(new ConfiguracionClics(1_000, 0, 3, BotonMouse.IZQUIERDO,
                                    false, ConfiguracionClics.TODOS_LOS_MONITORES, null, true));
                            p.guardarUnidad("clics.unidadIntervalo", CampoIntervalo.Unidad.S.name());
                        }),
                new Plantilla("Farmear con tecla",
                        "Pulsa E cada segundo (recoger, interactuar). Cambia la tecla en Autoteclado.",
                        p -> {
                            p.guardarConfiguracionTecleo(new ConfiguracionTecleo(
                                    AtajoService.tecla(NativeKeyEvent.VC_E), 1_000, 0, 3));
                            p.guardarUnidad("tecleo.unidadIntervalo", CampoIntervalo.Unidad.S.name());
                        }),
                new Plantilla("AFK seguro",
                        "Salta cada 5 min para que no te saquen y se pausa en cuanto usas el PC.",
                        p -> {
                            p.guardarPausaAlVolver(true, 5);
                            p.guardarTexto("antiafk.accion", PanelAntiAfk.Accion.SALTAR.name());
                            p.guardarNumero("antiafk.intervaloMs", 300_000);
                            p.guardarUnidad("antiafk.unidad", CampoIntervalo.Unidad.MIN.name());
                        }));
    }
}
