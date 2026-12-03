package autoclicker;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertTrue;

class RegistroErroresTest {

    @Test
    void elInformeTraeVersionSistemaYErrores(@TempDir Path carpeta) {
        RegistroErrores.iniciar(carpeta);
        // Sin pila: la de JUnit es tan larga que dejaría el mensaje fuera de las últimas líneas
        IllegalStateException error = new IllegalStateException("detalle");
        error.setStackTrace(new StackTraceElement[0]);
        RegistroErrores.error("Algo falló en la prueba", error);

        String informe = RegistroErrores.informeParaSoporte(40);
        assertTrue(informe.startsWith("AutoClicker "), informe);
        assertTrue(informe.contains("Java "), informe);
        assertTrue(informe.contains("Algo falló en la prueba"), informe);
        assertTrue(informe.contains("IllegalStateException"), informe);
    }
}
