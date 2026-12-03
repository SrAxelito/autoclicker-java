package autoclicker.servicio;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ActualizacionesTest {

    @Test
    void leeLaVersionYLaPaginaDeLaRespuestaDeGitHub() {
        String json = "{\"url\":\"x\",\"html_url\":\"https://github.com/SrAxelito/autoclicker-java/releases/tag/v2.1.0\","
                + "\"tag_name\": \"v2.1.0\",\"name\":\"v2.1.0\"}";
        Actualizaciones.Version v = Actualizaciones.leer(json).orElseThrow();
        assertEquals("2.1.0", v.numero());
        assertEquals("https://github.com/SrAxelito/autoclicker-java/releases/tag/v2.1.0", v.pagina());
        assertEquals(Optional.empty(), Actualizaciones.leer("{\"message\":\"API rate limit exceeded\"}"));
    }

    @Test
    void comparaVersionesPorPartes() {
        assertTrue(Actualizaciones.esMasNueva("2.1.0", "2.0.0"));
        assertTrue(Actualizaciones.esMasNueva("2.0.10", "2.0.9"), "10 es más que 9 aunque como texto no");
        assertTrue(Actualizaciones.esMasNueva("v3.0.0", "2.9.9"));
        assertFalse(Actualizaciones.esMasNueva("2.0.0", "2.0.0"));
        assertFalse(Actualizaciones.esMasNueva("1.11.0", "2.0.0"));
        assertFalse(Actualizaciones.esMasNueva("9.9.9", "desarrollo"), "la versión de desarrollo no avisa");
    }

    @Test
    void soloRegistraElLanzadorInstalado() {
        assertTrue(InicioConSistema.esLanzador("C:\\Users\\Alex\\AppData\\Local\\AutoClicker\\AutoClicker.exe"));
        assertFalse(InicioConSistema.esLanzador("C:\\Program Files\\Java\\bin\\javaw.exe"));
        assertEquals(List.of("reg", "add", InicioConSistema.CLAVE, "/v", "AutoClicker", "/t", "REG_SZ", "/d",
                        "\"C:\\A\\AutoClicker.exe\" --minimizado", "/f"),
                InicioConSistema.comandoActivar("C:\\A\\AutoClicker.exe"));
        assertFalse(InicioConSistema.disponible(), "en Linux no se ofrece");
    }
}
