package autoclicker.servicio;

import java.util.concurrent.TimeUnit;
import java.util.function.BooleanSupplier;
import java.util.function.LongSupplier;

/**
 * Espera hasta un instante límite durmiendo el hilo, sin espera activa
 * (ni bucles vacíos ni Thread.onSpinWait), para no ocupar un núcleo del
 * procesador ni trabar los juegos. La usan el autoclicker, el autoteclado y
 * el reproductor de grabaciones.
 *
 * Cada espera puede pasarse un poco del instante pedido (lo que tarde el
 * sistema en despertar el hilo), pero quien planifica por instantes límite
 * con System.nanoTime() no acumula ese atraso.
 */
final class Espera {

    /** Duerme el hilo la cantidad de nanosegundos indicada. */
    @FunctionalInterface
    interface Durmiente {
        void dormir(long nanos) throws InterruptedException;
    }

    private static final Durmiente DORMIR = TimeUnit.NANOSECONDS::sleep;

    private Espera() { }

    /**
     * Espera hasta el instante indicado (System.nanoTime()), o hasta que
     * {@code seguir} devuelva false.
     */
    static void hasta(long instanteNs, BooleanSupplier seguir) throws InterruptedException {
        hasta(instanteNs, seguir, System::nanoTime, DORMIR);
    }

    /** Igual que {@link #hasta(long, BooleanSupplier)}, con el reloj y el sueño inyectables (para pruebas). */
    static void hasta(long instanteNs, BooleanSupplier seguir, LongSupplier reloj, Durmiente durmiente)
            throws InterruptedException {
        while (seguir.getAsBoolean()) {
            long falta = instanteNs - reloj.getAsLong();
            if (falta <= 0) return;
            durmiente.dormir(falta);
        }
    }
}
