package autoclicker.ui;

import autoclicker.modelo.BotonMouse;
import autoclicker.modelo.Paso;
import autoclicker.modelo.Rutina;
import autoclicker.persistencia.RutinaRepository;
import autoclicker.servicio.AtajoService;
import com.github.kwhat.jnativehook.keyboard.NativeKeyEvent;

import java.io.IOException;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

/** Rutinas de ejemplo que se crean la primera vez, para ver cómo se arman. */
final class PlantillasRutinas {

    private static final Logger LOG = Logger.getLogger(PlantillasRutinas.class.getName());

    private PlantillasRutinas() { }

    static List<Rutina> ejemplos() {
        return List.of(
                new Rutina("Ejemplo - Farmear (clic y recoger)", List.of(
                        new Paso.Clic(BotonMouse.IZQUIERDO, null, false),
                        new Paso.Esperar(500),
                        new Paso.Tecla(AtajoService.tecla(NativeKeyEvent.VC_E)),
                        new Paso.Esperar(1_500)), 0),
                new Rutina("Ejemplo - Pescar (mantener y soltar)", List.of(
                        new Paso.MantenerClic(BotonMouse.DERECHO, 1_000),
                        new Paso.Esperar(8_000)), 0),
                new Rutina("Ejemplo - Dar una vuelta", List.of(
                        new Paso.MantenerTecla(AtajoService.tecla(NativeKeyEvent.VC_W), 800),
                        new Paso.MoverMouse(200, 0, true),
                        new Paso.MantenerTecla(AtajoService.tecla(NativeKeyEvent.VC_W), 800),
                        new Paso.MoverMouse(-200, 0, true),
                        new Paso.Esperar(3_000)), 0));
    }

    /** Si no hay ninguna rutina guardada, guarda los ejemplos. */
    static void crearSiNoHay(RutinaRepository repositorio) {
        if (!repositorio.listar().isEmpty()) return;
        for (Rutina r : ejemplos()) {
            try {
                repositorio.guardar(r);
            } catch (IOException e) {
                LOG.log(Level.WARNING, "No se pudo crear la rutina de ejemplo", e);
                return;
            }
        }
    }
}
