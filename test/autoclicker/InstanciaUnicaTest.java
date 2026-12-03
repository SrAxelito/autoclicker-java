package autoclicker;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class InstanciaUnicaTest {

    @Test
    void laSegundaNoSeAbreYLePideALaPrimeraQueSeMuestre(@TempDir Path carpeta) throws Exception {
        CountDownLatch pidioMostrar = new CountDownLatch(1);
        InstanciaUnica primera = new InstanciaUnica(carpeta);
        assertTrue(primera.adquirir(pidioMostrar::countDown));

        InstanciaUnica segunda = new InstanciaUnica(carpeta);
        assertFalse(segunda.adquirir(() -> { }));
        assertTrue(pidioMostrar.await(3, TimeUnit.SECONDS), "la primera debía recibir el aviso");

        primera.liberar();
        InstanciaUnica tercera = new InstanciaUnica(carpeta);
        assertTrue(tercera.adquirir(() -> { }), "al cerrarse la primera, se puede abrir otra");
        tercera.liberar();
    }
}
