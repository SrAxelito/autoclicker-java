package autoclicker.servicio;

import autoclicker.modelo.BotonMouse;
import autoclicker.modelo.Paso;
import autoclicker.modelo.Rutina;

import java.awt.AWTException;
import java.awt.Point;
import java.awt.Robot;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Ejecuta una {@link Rutina} paso a paso en un hilo aparte, las veces indicadas.
 * También la usa el Anti-AFK, que es una rutina corta con una espera larga.
 *
 * Respeta las pausas del modo AFK (y el monitor no aplica: siempre "todos").
 * Una pausa a mitad de una espera la alarga (la espera cuenta solo el tiempo
 * sin pausa), y a mitad de un "mantener" suelta y vuelve a presionar al seguir.
 * Al terminar, por cualquier motivo, no queda nada presionado.
 */
public class RutinaService {

    /** Cada cuánto se mira el color de un paso "Esperar color". */
    static final long PASO_COLOR_MS = 50;

    private static final long PASO_REVISION_MS = 50;
    private static final long PAUSA_PRESION_MS = 15;
    private static final long PAUSA_DOBLE_CLIC_MS = 40;
    private static final long ESPERA_HILO_ANTERIOR_MS = 200;

    private final Controles controles;
    private final AtomicBoolean corriendo = new AtomicBoolean(false);
    private final AtomicBoolean pausado = new AtomicBoolean(false);
    private volatile EstadoListener listener = EstadoListener.NINGUNO;
    private volatile List<CondicionPausa> condiciones = List.of();
    private Thread hilo;

    // Lo que está haciendo, para la interfaz
    private volatile int pasoActual = -1;
    private volatile int vueltasHechas;
    private volatile long finDeLaEsperaNs;
    private volatile boolean esperando;

    // Solo los usa el hilo de la rutina
    private final Set<Integer> teclasSostenidas = ConcurrentHashMap.newKeySet();
    private final Set<Integer> botonesSostenidos = new HashSet<>();

    public RutinaService() throws AWTException {
        this(new ControlesRobot(new Robot()));
    }

    public RutinaService(Controles controles) {
        this.controles = controles;
    }

    public void setListener(EstadoListener listener) {
        this.listener = (listener != null) ? listener : EstadoListener.NINGUNO;
    }

    /** Porcentaje de variación aleatoria de los pasos "Esperar" (0 = siempre igual). */
    private volatile int variacion;

    public void setVariacion(int porcentaje) {
        this.variacion = Math.max(0, Math.min(Variacion.MAXIMO, porcentaje));
    }

    public void setCondiciones(List<CondicionPausa> nuevas) {
        this.condiciones = (nuevas != null) ? List.copyOf(nuevas) : List.of();
    }

    public boolean estaCorriendo() {
        return corriendo.get();
    }

    public boolean estaPausado() {
        return pausado.get();
    }

    /** Índice del paso que se está haciendo (0, 1...), o -1 si no hay rutina en marcha. */
    public int pasoActual() {
        return pasoActual;
    }

    public int vueltasHechas() {
        return vueltasHechas;
    }

    /** Milisegundos que faltan para que termine la espera en curso; -1 si no está esperando. */
    public long milisegundosDeEsperaRestantes() {
        if (!esperando) return -1;
        return Math.max(0, TimeUnit.NANOSECONDS.toMillis(finDeLaEsperaNs - System.nanoTime()));
    }

    /**
     * @param esperaSegundos cuenta regresiva antes de empezar
     * @return false si no se inició (rutina sin pasos o ya hay una en marcha)
     */
    public synchronized boolean iniciar(Rutina rutina, int esperaSegundos) {
        if (rutina.pasos().isEmpty()) return false;
        if (hilo != null && hilo.isAlive()) {
            if (corriendo.get()) return false;
            try {
                hilo.join(ESPERA_HILO_ANTERIOR_MS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            if (hilo.isAlive()) return false;
        }
        vueltasHechas = 0;
        pasoActual = -1;
        pausado.set(false);
        corriendo.set(true);
        hilo = new Thread(() -> ejecutar(rutina, esperaSegundos), "hilo-rutina");
        hilo.setDaemon(true);
        hilo.start();
        return true;
    }

    public synchronized void detener() {
        corriendo.set(false);
        if (hilo != null) hilo.interrupt();
    }

    // ---- Lógica interna ----

    private void ejecutar(Rutina rutina, int esperaSegundos) {
        String mensajeFinal = "Detenido";
        try {
            for (int s = esperaSegundos; s > 0 && corriendo.get(); s--) {
                listener.alCambiarEstado("Empieza en " + s + "...");
                Thread.sleep(1000);
            }
            FiltroMonitor filtro = new FiltroMonitor(-1, () -> true, FiltroMonitor.ESPERA_REANUDACION_NS, condiciones);
            List<Paso> pasos = rutina.pasos();
            while (corriendo.get() && (rutina.esInfinita() || vueltasHechas < rutina.repeticiones())) {
                for (int i = 0; i < pasos.size() && corriendo.get(); i++) {
                    pasoActual = i;
                    listener.alCambiarEstado(mensajePaso(rutina, i));
                    hacer(pasos.get(i), filtro, rutina, i);
                }
                if (!corriendo.get()) break;
                vueltasHechas++;
            }
            int v = vueltasHechas;
            boolean completa = !rutina.esInfinita() && v >= rutina.repeticiones();
            mensajeFinal = (completa ? "Terminado — " : "Detenido — ") + v + (v == 1 ? " vuelta" : " vueltas");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            int v = vueltasHechas;
            mensajeFinal = "Detenido — " + v + (v == 1 ? " vuelta" : " vueltas");
        } finally {
            soltarTodo();
            esperando = false;
            pasoActual = -1;
            pausado.set(false);
            corriendo.set(false);
            listener.alTerminar(mensajeFinal);
        }
    }

    private String mensajePaso(Rutina rutina, int i) {
        String vuelta = rutina.esInfinita()
                ? "vuelta " + (vueltasHechas + 1)
                : "vuelta " + (vueltasHechas + 1) + " de " + rutina.repeticiones();
        return "Paso " + (i + 1) + " de " + rutina.pasos().size() + ": "
                + rutina.pasos().get(i).descripcion() + "  ·  " + vuelta;
    }

    private void hacer(Paso paso, FiltroMonitor filtro, Rutina rutina, int indice) throws InterruptedException {
        switch (paso) {
            case Paso.Esperar e -> esperar(Variacion.aplicar(e.ms(), variacion, 0), filtro, null, rutina, indice);
            case Paso.Tecla t -> {
                esperarSinPausa(filtro, rutina, indice);
                Deque<Integer> pulsadas = Teclas.presionar(controles, t.tecla(), teclasSostenidas);
                try {
                    Thread.sleep(PAUSA_PRESION_MS);
                } finally {
                    Teclas.soltar(controles, pulsadas, teclasSostenidas);
                }
            }
            case Paso.MantenerTecla m -> {
                esperarSinPausa(filtro, rutina, indice);
                Sostenido sostenido = new Sostenido() {
                    private Deque<Integer> pulsadas;
                    @Override public void presionar() { pulsadas = Teclas.presionar(controles, m.tecla(), teclasSostenidas); }
                    @Override public void soltar() { if (pulsadas != null) Teclas.soltar(controles, pulsadas, teclasSostenidas); pulsadas = null; }
                };
                sostenido.presionar();
                try {
                    esperar(m.ms(), filtro, sostenido, rutina, indice);
                } finally {
                    sostenido.soltar();
                }
            }
            case Paso.Clic c -> {
                esperarSinPausa(filtro, rutina, indice);
                if (c.punto() != null) controles.mouseMove(c.punto().x(), c.punto().y());
                int mascara = mascara(c.boton());
                clic(mascara);
                if (c.doble()) {
                    Thread.sleep(PAUSA_DOBLE_CLIC_MS);
                    clic(mascara);
                }
            }
            case Paso.MantenerClic m -> {
                esperarSinPausa(filtro, rutina, indice);
                int mascara = mascara(m.boton());
                Sostenido sostenido = new Sostenido() {
                    @Override public void presionar() { controles.mousePress(mascara); botonesSostenidos.add(mascara); }
                    @Override public void soltar() {
                        if (botonesSostenidos.remove(mascara)) controles.mouseRelease(mascara);
                    }
                };
                sostenido.presionar();
                try {
                    esperar(m.ms(), filtro, sostenido, rutina, indice);
                } finally {
                    sostenido.soltar();
                }
            }
            case Paso.EsperarColor c -> esperarColor(c, filtro, rutina, indice);
            case Paso.MoverMouse m -> {
                esperarSinPausa(filtro, rutina, indice);
                if (m.relativo()) {
                    Point actual = controles.posicionMouse();
                    if (actual != null) controles.mouseMove(actual.x + m.x(), actual.y + m.y());
                } else {
                    controles.mouseMove(m.x(), m.y());
                }
            }
        }
    }

    /**
     * Mira el punto cada {@link #PASO_COLOR_MS} hasta que tenga (o deje de tener)
     * el color, o hasta el máximo. El tiempo en pausa no cuenta para el máximo.
     */
    private void esperarColor(Paso.EsperarColor c, FiltroMonitor filtro, Rutina rutina, int indice)
            throws InterruptedException {
        long restanteNs = (c.maximoMs() > 0) ? TimeUnit.MILLISECONDS.toNanos(c.maximoMs()) : Long.MAX_VALUE;
        while (corriendo.get()) {
            esperarSinPausa(filtro, rutina, indice);
            if (!corriendo.get() || c.listo(controles.colorEn(c.x(), c.y()))) return;
            if (restanteNs <= 0) return;
            long antes = System.nanoTime();
            Espera.hasta(antes + TimeUnit.MILLISECONDS.toNanos(PASO_COLOR_MS), corriendo::get);
            if (restanteNs != Long.MAX_VALUE) restanteNs -= System.nanoTime() - antes;
        }
    }

    /** Algo que se mantiene presionado y se suelta durante las pausas. */
    private interface Sostenido {
        void presionar();
        void soltar();
    }

    /**
     * Espera {@code ms} contando solo el tiempo sin pausa. Si hay algo
     * sostenido, lo suelta durante las pausas y lo vuelve a presionar al seguir.
     */
    private void esperar(long ms, FiltroMonitor filtro, Sostenido sostenido, Rutina rutina, int indice)
            throws InterruptedException {
        long restanteNs = TimeUnit.MILLISECONDS.toNanos(ms);
        esperando = true;
        try {
            while (corriendo.get() && restanteNs > 0) {
                if (!revisar(filtro, rutina, indice).puedeActuar()) {
                    if (sostenido != null) sostenido.soltar();
                    esperarSinPausa(filtro, rutina, indice);
                    if (sostenido != null && corriendo.get()) sostenido.presionar();
                }
                long tramo = Math.min(restanteNs, TimeUnit.MILLISECONDS.toNanos(PASO_REVISION_MS));
                finDeLaEsperaNs = System.nanoTime() + restanteNs;
                long antes = System.nanoTime();
                Espera.hasta(antes + tramo, corriendo::get);
                restanteNs -= System.nanoTime() - antes;
            }
        } finally {
            esperando = false;
        }
    }

    /** Si hay una pausa, espera a que termine. */
    private void esperarSinPausa(FiltroMonitor filtro, Rutina rutina, int indice) throws InterruptedException {
        while (corriendo.get() && !revisar(filtro, rutina, indice).puedeActuar()) {
            Thread.sleep(PASO_REVISION_MS);
        }
    }

    private FiltroMonitor.Decision revisar(FiltroMonitor filtro, Rutina rutina, int indice) {
        FiltroMonitor.Decision d = filtro.evaluar(System.nanoTime());
        if (d.cambio() == FiltroMonitor.CambioEstado.PAUSADO) {
            pausado.set(true);
            listener.alCambiarEstado(filtro.mensajePausa());
        } else if (d.cambio() == FiltroMonitor.CambioEstado.REANUDADO) {
            pausado.set(false);
            listener.alCambiarEstado(mensajePaso(rutina, indice));
        }
        return d;
    }

    private void clic(int mascara) throws InterruptedException {
        controles.mousePress(mascara);
        try {
            Thread.sleep(PAUSA_PRESION_MS);
        } finally {
            controles.mouseRelease(mascara);
        }
    }

    private void soltarTodo() {
        Teclas.soltarTodo(controles, teclasSostenidas);
        for (int mascara : botonesSostenidos) controles.mouseRelease(mascara);
        botonesSostenidos.clear();
    }

    private static int mascara(BotonMouse boton) {
        return ClickerService.mascaraDe(boton);
    }
}
