package autoclicker.persistencia;

import autoclicker.modelo.Atajo;
import autoclicker.modelo.BotonMouse;
import autoclicker.modelo.ConfiguracionClics;
import autoclicker.modelo.ConfiguracionTecleo;
import autoclicker.modelo.Posicion;
import autoclicker.modelo.Velocidad;

import java.util.Optional;
import java.util.prefs.BackingStoreException;
import java.util.prefs.Preferences;

/**
 * Guarda y recupera las preferencias del usuario entre ejecuciones: los
 * atajos, el tema y los parámetros de cada pestaña.
 * Usa java.util.prefs, que en Windows las guarda en el registro del usuario.
 */
public class PreferenciasRepository {

    private static final String NODO = "autoclicker-java";

    private static final String TEMA = "tema";
    private static final String MINIMIZAR_A_BANDEJA = "minimizarABandeja";
    private static final String ULTIMA_CARPETA = "archivos.ultimaCarpeta";

    private static final String CLICS_INTERVALO = "clics.intervaloMs";
    private static final String CLICS_MAXIMO    = "clics.maxClics";
    private static final String CLICS_ESPERA    = "clics.esperaSegundos";
    private static final String CLICS_BOTON     = "clics.boton";
    private static final String CLICS_DOBLE     = "clics.dobleClic";
    private static final String CLICS_MONITOR   = "clics.monitor";
    private static final String CLICS_FIJA      = "clics.posicionFija";
    private static final String CLICS_X         = "clics.posicionX";
    private static final String CLICS_Y         = "clics.posicionY";
    private static final String CLICS_MANTENER  = "clics.mantener";
    private static final String CLICS_LIMITE    = "clics.limiteMinutos";

    private static final String TECLEO_INTERVALO    = "tecleo.intervaloMs";
    private static final String TECLEO_REPETICIONES = "tecleo.repeticiones";
    private static final String TECLEO_ESPERA       = "tecleo.esperaSegundos";
    private static final String TECLEO_TECLA        = "tecleo.tecla";
    private static final String TECLEO_MONITOR      = "tecleo.monitor";
    private static final String TECLEO_LIMITE       = "tecleo.limiteMinutos";

    private final Preferences prefs;

    public PreferenciasRepository() {
        this(Preferences.userRoot().node(NODO));
    }

    /** Permite usar otro nodo (útil para pruebas). */
    public PreferenciasRepository(Preferences prefs) {
        this.prefs = prefs;
    }

    /**
     * Carga un atajo guardado.
     * @param clave prefijo con el que se guardó, por ejemplo "atajo.mouse.grabar"
     */
    public Optional<Atajo> cargarAtajo(String clave) {
        String tipo = prefs.get(clave + ".tipo", null);
        String nombre = prefs.get(clave + ".nombre", null);
        if (tipo == null || nombre == null) return Optional.empty();
        try {
            return Optional.of(new Atajo(
                    Atajo.Tipo.valueOf(tipo),
                    prefs.getInt(clave + ".codigo", -1),
                    prefs.getInt(clave + ".modificadores", 0),
                    nombre));
        } catch (IllegalArgumentException e) {
            return Optional.empty(); // datos guardados corruptos: se usa el predeterminado
        }
    }

    public void guardarAtajo(String clave, Atajo atajo) {
        prefs.put(clave + ".tipo", atajo.tipo().name());
        prefs.putInt(clave + ".codigo", atajo.codigo());
        prefs.putInt(clave + ".modificadores", atajo.modificadores());
        prefs.put(clave + ".nombre", atajo.nombre());
        guardar();
    }

    public Optional<String> cargarTema() {
        return Optional.ofNullable(prefs.get(TEMA, null));
    }

    public void guardarTema(String tema) {
        prefs.put(TEMA, tema);
        guardar();
    }

    /** Si al minimizar la ventana se esconde en la bandeja del sistema (activado por defecto). */
    public boolean cargarMinimizarABandeja() {
        return prefs.getBoolean(MINIMIZAR_A_BANDEJA, true);
    }

    /** Unidad en la que se escribió un intervalo (ms, s, min), guardada con esa clave. */
    public Optional<String> cargarUnidad(String clave) {
        return Optional.ofNullable(prefs.get(clave, null));
    }

    public void guardarUnidad(String clave, String unidad) {
        prefs.put(clave, unidad);
        guardar();
    }

    public void guardarMinimizarABandeja(boolean minimizar) {
        prefs.putBoolean(MINIMIZAR_A_BANDEJA, minimizar);
        guardar();
    }

    /**
     * Carga los parámetros del autoclicker de la última vez.
     * @param predeterminada valores que se usan para lo que no esté guardado;
     *                       también se devuelve completa si lo guardado no es válido
     */
    public ConfiguracionClics cargarConfiguracionClics(ConfiguracionClics predeterminada) {
        try {
            BotonMouse boton = BotonMouse.valueOf(prefs.get(CLICS_BOTON, predeterminada.boton().name()));
            boolean dobleClic = prefs.getBoolean(CLICS_DOBLE, predeterminada.dobleClic());
            long minimo = dobleClic ? ConfiguracionClics.INTERVALO_MINIMO_DOBLE_MS : ConfiguracionClics.INTERVALO_MINIMO_MS;
            long intervalo = Math.max(minimo, prefs.getLong(CLICS_INTERVALO, predeterminada.intervaloMs()));
            int monitorGuardado = prefs.getInt(CLICS_MONITOR, predeterminada.monitor());
            int monitor = (monitorGuardado >= ConfiguracionClics.TODOS_LOS_MONITORES)
                    ? monitorGuardado : predeterminada.monitor();
            return new ConfiguracionClics(
                    intervalo,
                    prefs.getInt(CLICS_MAXIMO, predeterminada.maxClics()),
                    prefs.getInt(CLICS_ESPERA, predeterminada.esperaSegundos()),
                    boton,
                    dobleClic,
                    monitor,
                    prefs.getBoolean(CLICS_FIJA, predeterminada.usaPosicionFija())
                            ? cargarUltimaPosicion().orElse(predeterminada.posicion())
                            : null,
                    !dobleClic && prefs.getBoolean(CLICS_MANTENER, predeterminada.mantener()),
                    limiteValido(prefs.getInt(CLICS_LIMITE, predeterminada.limiteMinutos())));
        } catch (IllegalArgumentException e) {
            return predeterminada; // datos guardados corruptos: se usan los predeterminados
        }
    }

    /**
     * Último punto fijo elegido para los clics, aunque ahora estén configurados
     * para ir al cursor (así la pestaña lo recuerda al volver a "Punto fijo").
     */
    public Optional<Posicion> cargarUltimaPosicion() {
        String x = prefs.get(CLICS_X, null);
        String y = prefs.get(CLICS_Y, null);
        if (x == null || y == null) return Optional.empty();
        try {
            return Optional.of(new Posicion(Integer.parseInt(x), Integer.parseInt(y)));
        } catch (NumberFormatException e) {
            return Optional.empty();
        }
    }

    public void guardarConfiguracionClics(ConfiguracionClics config) {
        prefs.putLong(CLICS_INTERVALO, config.intervaloMs());
        prefs.putInt(CLICS_MAXIMO, config.maxClics());
        prefs.putInt(CLICS_ESPERA, config.esperaSegundos());
        prefs.put(CLICS_BOTON, config.boton().name());
        prefs.putBoolean(CLICS_DOBLE, config.dobleClic());
        prefs.putInt(CLICS_MONITOR, config.monitor());
        prefs.putBoolean(CLICS_FIJA, config.usaPosicionFija());
        prefs.putBoolean(CLICS_MANTENER, config.mantener());
        prefs.putInt(CLICS_LIMITE, config.limiteMinutos());
        // El punto se conserva aunque ahora se use el cursor, para no perderlo.
        if (config.usaPosicionFija()) {
            prefs.putInt(CLICS_X, config.posicion().x());
            prefs.putInt(CLICS_Y, config.posicion().y());
        }
        guardar();
    }

    /**
     * Carga los parámetros del autoteclado de la última vez.
     * @param predeterminada valores que se usan para lo que no esté guardado;
     *                       también se devuelve si lo guardado no es válido
     */
    public ConfiguracionTecleo cargarConfiguracionTecleo(ConfiguracionTecleo predeterminada) {
        try {
            Atajo tecla = cargarAtajo(TECLEO_TECLA).orElse(predeterminada.tecla());
            long intervaloGuardado = prefs.getLong(TECLEO_INTERVALO, predeterminada.intervaloMs());
            long intervalo = Math.max(ConfiguracionTecleo.INTERVALO_MINIMO_MS, intervaloGuardado);
            int repeticiones = prefs.getInt(TECLEO_REPETICIONES, predeterminada.repeticiones());
            int espera = prefs.getInt(TECLEO_ESPERA, predeterminada.esperaSegundos());
            int monitorGuardado = prefs.getInt(TECLEO_MONITOR, predeterminada.monitor());
            int monitor = (monitorGuardado >= ConfiguracionClics.TODOS_LOS_MONITORES)
                    ? monitorGuardado : predeterminada.monitor();
            int limite = limiteValido(prefs.getInt(TECLEO_LIMITE, predeterminada.limiteMinutos()));
            return new ConfiguracionTecleo(tecla, intervalo, repeticiones, espera, monitor, limite);
        } catch (IllegalArgumentException e) {
            return predeterminada; // datos guardados corruptos: se usan los predeterminados
        }
    }

    public void guardarConfiguracionTecleo(ConfiguracionTecleo config) {
        guardarAtajo(TECLEO_TECLA, config.tecla());
        prefs.putLong(TECLEO_INTERVALO, config.intervaloMs());
        prefs.putInt(TECLEO_REPETICIONES, config.repeticiones());
        prefs.putInt(TECLEO_ESPERA, config.esperaSegundos());
        prefs.putInt(TECLEO_MONITOR, config.monitor());
        prefs.putInt(TECLEO_LIMITE, config.limiteMinutos());
        guardar();
    }

    /**
     * Carga las repeticiones de una pestaña de grabación.
     * @param clave           con la que se guardaron, por ejemplo "repeticiones.mouse"
     * @param predeterminadas valor que se devuelve si no hay nada guardado o no es válido
     */
    /** Carpeta donde se guardó o se cargó la última grabación, para abrir ahí el diálogo. */
    public Optional<String> cargarUltimaCarpeta() {
        return Optional.ofNullable(prefs.get(ULTIMA_CARPETA, null));
    }

    public void guardarUltimaCarpeta(String carpeta) {
        if (carpeta == null || carpeta.isBlank()) return;
        prefs.put(ULTIMA_CARPETA, carpeta);
        guardar();
    }

    /** Velocidad de reproducción guardada con esa clave, o NORMAL. */
    public Velocidad cargarVelocidad(String clave) {
        return Velocidad.desde(prefs.get(clave, null));
    }

    public void guardarVelocidad(String clave, Velocidad velocidad) {
        prefs.put(clave, velocidad.name());
        guardar();
    }

    public int cargarRepeticiones(String clave, int predeterminadas) {
        int guardadas = prefs.getInt(clave, predeterminadas);
        return (guardadas >= 0) ? guardadas : predeterminadas;
    }

    public void guardarRepeticiones(String clave, int repeticiones) {
        prefs.putInt(clave, repeticiones);
        guardar();
    }

    /** Un límite guardado fuera de rango no invalida lo demás: se toma como "sin límite". */
    private static int limiteValido(int minutos) {
        return (minutos >= 0 && minutos <= ConfiguracionClics.LIMITE_MAXIMO_MINUTOS) ? minutos : 0;
    }

    private void guardar() {
        try {
            prefs.flush();
        } catch (BackingStoreException ignored) {
            // Si no se puede guardar, la app sigue funcionando con los valores en memoria.
        }
    }
}