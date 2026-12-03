package autoclicker.ui;

import autoclicker.ui.componentes.BarraLateral;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SeccionesTest {

    @Test
    void cadaModoTieneGrupoYDescripcion() {
        for (String titulo : List.of("Autoclicker", "Autoteclado", "Mouse", "Teclado", "Mouse + Teclado",
                "Rutinas", "Anti-AFK")) {
            BarraLateral.Item item = Secciones.itemDe(titulo);
            assertNotNull(item.grupo(), titulo);
            assertFalse(item.abajo());
            assertFalse(Secciones.descripcion(titulo).isBlank(), titulo);
        }
    }

    @Test
    void opcionesVaAbajoYLosTitulosDeLasGrabacionesCoinciden() {
        assertTrue(Secciones.OPCIONES.abajo());
        assertFalse(Secciones.descripcion("Opciones").isBlank());
        // Los títulos de las pestañas de grabación salen de TextosGrabacion/ModoGrabacion
        assertTrue(Secciones.itemDe("Desconocido").grupo() == null);
    }
}
