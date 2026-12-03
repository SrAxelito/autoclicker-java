package autoclicker.servicio;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Prueba la espera con un reloj falso: no hace falta dormir de verdad. */
class EsperaTest {

    /**
     * Reloj falso que avanza lo que se le pide dormir. Si se indica un atraso,
     * se aplica solo al primer sueño (negativo = el sistema despierta antes).
     */
    private static final class RelojFalso {
        final AtomicLong ahora = new AtomicLong(1_000_000_000L);
        final List<Long> suenos = new ArrayList<>();
        long atrasoAlDespertar = 0;

        void dormir(long nanos) {
            if (suenos.size() > 100) throw new AssertionError("espera activa: demasiados sueños");
            long atraso = suenos.isEmpty() ? atrasoAlDespertar : 0;
            suenos.add(nanos);
            ahora.addAndGet(nanos + atraso);
        }
    }

    @Test
    void duermeDeUnaSolaVezTodoLoQueFalta() throws InterruptedException {
        RelojFalso reloj = new RelojFalso();
        long objetivo = reloj.ahora.get() + 7_500_000L;

        Espera.hasta(objetivo, () -> true, reloj.ahora::get, reloj::dormir);

        assertEquals(List.of(7_500_000L), reloj.suenos, "debe dormir una vez, sin espera activa");
        assertEquals(objetivo, reloj.ahora.get());
    }

    @Test
    void siDespiertaAntesVuelveADormirSoloLoQueFalta() throws InterruptedException {
        RelojFalso reloj = new RelojFalso();
        reloj.atrasoAlDespertar = -2_000_000L;   // el sistema la despierta 2 ms antes
        long objetivo = reloj.ahora.get() + 5_000_000L;

        Espera.hasta(objetivo, () -> true, reloj.ahora::get, reloj::dormir);

        assertEquals(List.of(5_000_000L, 2_000_000L), reloj.suenos, "duerme lo que falta, sin espera activa");
        assertTrue(reloj.suenos.stream().allMatch(n -> n > 0), "nunca duerme 0 ni negativo: " + reloj.suenos);
        assertTrue(reloj.ahora.get() >= objetivo);
    }

    @Test
    void siElInstanteYaPasoNoDuerme() throws InterruptedException {
        RelojFalso reloj = new RelojFalso();
        Espera.hasta(reloj.ahora.get() - 1, () -> true, reloj.ahora::get, reloj::dormir);
        Espera.hasta(reloj.ahora.get(), () -> true, reloj.ahora::get, reloj::dormir);
        assertTrue(reloj.suenos.isEmpty());
    }

    @Test
    void siSePideDetenerNoEspera() throws InterruptedException {
        RelojFalso reloj = new RelojFalso();
        Espera.hasta(reloj.ahora.get() + 1_000_000_000L, () -> false, reloj.ahora::get, reloj::dormir);
        assertTrue(reloj.suenos.isEmpty());
    }

    @Test
    void dejaDeEsperarSiSeDetieneEntreSuenos() throws InterruptedException {
        RelojFalso reloj = new RelojFalso();
        reloj.atrasoAlDespertar = -4_000_000L;
        AtomicBoolean corriendo = new AtomicBoolean(true);
        long objetivo = reloj.ahora.get() + 10_000_000L;

        Espera.hasta(objetivo, corriendo::get, reloj.ahora::get, nanos -> {
            reloj.dormir(nanos);
            corriendo.set(false);   // se pide detener mientras dormía
        });

        assertEquals(1, reloj.suenos.size());
    }

    @Test
    void conElRelojRealEsperaAlMenosLoPedido() throws InterruptedException {
        long inicio = System.nanoTime();
        Espera.hasta(inicio + 20_000_000L, () -> true);
        assertTrue(System.nanoTime() - inicio >= 20_000_000L);
    }
}
