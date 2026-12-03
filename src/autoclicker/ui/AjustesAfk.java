package autoclicker.ui;

import autoclicker.persistencia.PreferenciasRepository;
import autoclicker.servicio.AtajoService;
import autoclicker.servicio.CondicionPausa;
import autoclicker.servicio.VentanaJuego;
import autoclicker.servicio.VentanasSistema;
import autoclicker.servicio.VigilanteUsuario;

import java.util.List;

/**
 * Las pausas del modo AFK, comunes a todas las pestañas: "pausar al volver"
 * (cuando usas el mouse o el teclado) y "solo con el juego al frente".
 * Las crea la ventana, las carga de las preferencias y las entrega a los
 * servicios; Opciones las cambia.
 */
final class AjustesAfk {

    private final PreferenciasRepository preferencias;
    private final VigilanteUsuario vigilante = new VigilanteUsuario();
    private final VentanaJuego ventanaJuego = new VentanaJuego(VentanasSistema::tituloAlFrente);

    AjustesAfk(AtajoService atajos, PreferenciasRepository preferencias) {
        this.preferencias = preferencias;
        atajos.agregarOyente(vigilante);
        vigilante.configurar(preferencias.cargarPausaAlVolver(), preferencias.cargarSegundosParaReanudar());
        ventanaJuego.setBuscado(preferencias.cargarVentanaJuego().orElse(null));
    }

    /** Las condiciones para los servicios (se revisan en cada momento, así que valen los cambios). */
    List<CondicionPausa> condiciones() {
        return List.of(vigilante, ventanaJuego);
    }

    boolean pausaAlVolver() {
        return vigilante.estaActivo();
    }

    int segundosParaReanudar() {
        return preferencias.cargarSegundosParaReanudar();
    }

    void setPausaAlVolver(boolean activa, int segundos) {
        vigilante.configurar(activa, segundos);
        preferencias.guardarPausaAlVolver(activa, segundos);
    }

    /** true si se puede saber qué ventana está al frente (solo Windows). */
    boolean ventanaDisponible() {
        return VentanasSistema.disponible();
    }

    String ventanaJuego() {
        return ventanaJuego.buscado();
    }

    void setVentanaJuego(String texto) {
        ventanaJuego.setBuscado(texto);
        preferencias.guardarVentanaJuego(texto);
    }
}
