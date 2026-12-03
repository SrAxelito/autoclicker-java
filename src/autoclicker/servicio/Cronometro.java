package autoclicker.servicio;

import java.util.concurrent.TimeUnit;

/**
 * Lleva el tiempo de una sesión (autoclicker o autoteclado) desde que termina
 * la cuenta regresiva y, si tiene límite de tiempo, cuándo se cumple.
 *
 * Lo escribe el hilo de la sesión y lo puede leer la interfaz (para mostrar
 * cuánto lleva), por eso los campos que se leen desde fuera son volatile.
 */
final class Cronometro {

    private volatile boolean enMarcha;
    private volatile long inicioNs;
    private volatile boolean limiteCumplido;
    private boolean conLimite;
    private long finNs;

    /** Antes de cada sesión: todavía no empezó (está en la cuenta regresiva). */
    void reiniciar() {
        enMarcha = false;
        limiteCumplido = false;
        conLimite = false;
    }

    /** Al terminar la cuenta regresiva. */
    void empezar(int limiteMinutos, long ahoraNs) {
        inicioNs = ahoraNs;
        conLimite = limiteMinutos > 0;
        finNs = ahoraNs + TimeUnit.MINUTES.toNanos(limiteMinutos);
        enMarcha = true;
    }

    /** Milisegundos desde que empezó; -1 si todavía está en la cuenta regresiva. */
    long milisegundos(long ahoraNs) {
        return enMarcha ? TimeUnit.NANOSECONDS.toMillis(ahoraNs - inicioNs) : -1;
    }

    /** true (y queda marcado) si la sesión tiene límite y ya se cumplió. */
    boolean seCumplio(long ahoraNs) {
        if (conLimite && ahoraNs - finNs >= 0) limiteCumplido = true;
        return limiteCumplido;
    }

    /** El instante hasta el que conviene esperar: el pedido, o el límite si llega antes. */
    long sinPasarDelLimite(long instanteNs) {
        return (conLimite && finNs - instanteNs < 0) ? finNs : instanteNs;
    }

    /** true si la sesión terminó porque se cumplió el límite de tiempo. */
    boolean terminoPorTiempo() {
        return limiteCumplido;
    }
}
