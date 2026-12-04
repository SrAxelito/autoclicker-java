package autoclicker.persistencia;

import autoclicker.modelo.Atajo;
import autoclicker.modelo.BotonMouse;
import autoclicker.modelo.ConfiguracionClics;
import autoclicker.modelo.ConfiguracionTecleo;
import autoclicker.modelo.Horario;
import autoclicker.modelo.Posicion;
import autoclicker.modelo.Velocidad;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Properties;
import java.util.Set;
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
    private static final String CARPETA_GRABACIONES = "archivos.carpetaGrabaciones";

    private static final String CLICS_INTERVALO = "clics.intervaloMs";
    private static final String CLICS_MAXIMO    = "clics.maxClics";
    private static final String CLICS_ESPERA    = "clics.esperaSegundos";
    private static final String CLICS_BOTON     = "clics.boton";
    private static final String CLICS_DOBLE     = "clics.dobleClic";
    private static final String CLICS_MONITOR   = "clics.monitor";
    private static final String CLICS_FIJA      = "clics.posicionFija";
    private static final String CLICS_X         = "clics.posicionX";
    private static final String CLICS_Y         = "clics.posicionY";
    /** Todos los puntos fijos, como "x,y;x,y;..." (posicionX/Y guardan el primero, de versiones anteriores). */
    private static final String CLICS_PUNTOS    = "clics.puntos";
    private static final String CLICS_MANTENER  = "clics.mantener";
    private static final String CLICS_LIMITE    = "clics.limiteMinutos";

    private static final String TECLEO_INTERVALO    = "tecleo.intervaloMs";
    private static final String TECLEO_REPETICIONES = "tecleo.repeticiones";
    private static final String TECLEO_ESPERA       = "tecleo.esperaSegundos";
    private static final String TECLEO_TECLA        = "tecleo.tecla";
    private static final String TECLEO_MONITOR      = "tecleo.monitor";
    private static final String TECLEO_LIMITE       = "tecleo.limiteMinutos";
    private static final String TECLEO_MODO         = "tecleo.modo";
    private static final String TECLEO_ALTERNAS     = "tecleo.alternas";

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

    /** Porcentaje de variación aleatoria de los tiempos (0 = desactivada). */
    public int cargarVariacion() {
        int v = prefs.getInt("variacion", 0);
        return (v >= 0 && v <= 50) ? v : 0;
    }

    public void guardarVariacion(int porcentaje) {
        prefs.putInt("variacion", porcentaje);
        guardar();
    }

    /** Una hora programada (iniciar o detener), guardada con su prefijo. */
    public Horario cargarHorario(String prefijo) {
        try {
            return new Horario(prefs.getBoolean(prefijo + ".activo", false),
                    prefs.getInt(prefijo + ".hora", 0), prefs.getInt(prefijo + ".minuto", 0));
        } catch (IllegalArgumentException e) {
            return Horario.NINGUNO;
        }
    }

    public void guardarHorario(String prefijo, Horario horario) {
        prefs.putBoolean(prefijo + ".activo", horario.activo());
        prefs.putInt(prefijo + ".hora", horario.hora());
        prefs.putInt(prefijo + ".minuto", horario.minuto());
        guardar();
    }

    public boolean cargarBooleano(String clave, boolean predeterminado) {
        return prefs.getBoolean(clave, predeterminado);
    }

    public void guardarBooleano(String clave, boolean valor) {
        prefs.putBoolean(clave, valor);
        guardar();
    }

    /** Si al minimizar con algo en marcha se muestra el mini panel flotante. */
    public boolean cargarMiniPanel() {
        return prefs.getBoolean("miniPanel", true);
    }

    public void guardarMiniPanel(boolean mostrar) {
        prefs.putBoolean("miniPanel", mostrar);
        guardar();
    }

    // ---- Modo AFK ----

    /** Si se pausa al usar el mouse o el teclado (desactivado por defecto). */
    public boolean cargarPausaAlVolver() {
        return prefs.getBoolean("afk.pausaAlVolver", false);
    }

    /** Segundos sin tocar nada antes de reanudar (5 por defecto, entre 1 y 600). */
    public int cargarSegundosParaReanudar() {
        int s = prefs.getInt("afk.segundosParaReanudar", 5);
        return (s >= 1 && s <= 600) ? s : 5;
    }

    public void guardarPausaAlVolver(boolean activa, int segundos) {
        prefs.putBoolean("afk.pausaAlVolver", activa);
        prefs.putInt("afk.segundosParaReanudar", segundos);
        guardar();
    }

    /** Claves que dependen de este PC y no viajan en un perfil. */
    private static final Set<String> SOLO_DE_ESTE_PC = Set.of(ULTIMA_CARPETA, ULTIMA_CARPETA + ".grabaciones",
            ULTIMA_CARPETA + ".perfiles", CARPETA_GRABACIONES);

    /** Todos los ajustes, como texto, para guardarlos en un perfil (sin lo que es solo de este PC). */
    public Properties exportar() {
        Properties p = new Properties();
        try {
            for (String clave : prefs.keys()) {
                if (SOLO_DE_ESTE_PC.contains(clave)) continue;
                String valor = prefs.get(clave, null);
                if (valor != null) p.setProperty(clave, valor);
            }
        } catch (BackingStoreException e) {
            // Sin acceso a los ajustes: el perfil sale vacío
        }
        return p;
    }

    /** Cambia todos los ajustes por los del perfil (lo que es solo de este PC se queda). */
    public void reemplazarCon(Properties perfil) {
        try {
            for (String clave : prefs.keys()) {
                if (!SOLO_DE_ESTE_PC.contains(clave)) prefs.remove(clave);
            }
        } catch (BackingStoreException e) {
            // Se ponen encima los del perfil igualmente
        }
        aplicar(perfil);
    }

    /** Pone encima los ajustes dados, sin tocar los demás (para las plantillas). */
    public void aplicar(Properties ajustes) {
        for (String clave : ajustes.stringPropertyNames()) {
            if (!SOLO_DE_ESTE_PC.contains(clave)) prefs.put(clave, ajustes.getProperty(clave));
        }
        guardar();
    }

    /** Un texto cualquiera guardado con su clave; vacío si no hay. */
    public Optional<String> cargarTexto(String clave) {
        String t = prefs.get(clave, null);
        return (t == null || t.isBlank()) ? Optional.empty() : Optional.of(t);
    }

    public void guardarTexto(String clave, String texto) {
        if (texto == null || texto.isBlank()) {
            prefs.remove(clave);
        } else {
            prefs.put(clave, texto);
        }
        guardar();
    }

    public long cargarNumero(String clave, long predeterminado) {
        return prefs.getLong(clave, predeterminado);
    }

    public void guardarNumero(String clave, long valor) {
        prefs.putLong(clave, valor);
        guardar();
    }

    /** Texto del título de la ventana del juego; vacío si no se usa. */
    public Optional<String> cargarVentanaJuego() {
        String t = prefs.get("afk.ventanaJuego", null);
        return (t == null || t.isBlank()) ? Optional.empty() : Optional.of(t);
    }

    public void guardarVentanaJuego(String texto) {
        if (texto == null || texto.isBlank()) {
            prefs.remove("afk.ventanaJuego");
        } else {
            prefs.put("afk.ventanaJuego", texto.trim());
        }
        guardar();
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
                            ? cargarUltimosPuntos(predeterminada.puntos())
                            : List.of(),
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
        List<Posicion> puntos = cargarUltimosPuntos(List.of());
        return puntos.isEmpty() ? Optional.empty() : Optional.of(puntos.get(0));
    }

    /**
     * Últimos puntos fijos elegidos, aunque ahora los clics vayan al cursor.
     * Si se guardaron con una versión anterior (un solo punto), lo devuelve solo.
     *
     * @param siNoHay lo que se devuelve si no hay ninguno guardado o no se pueden leer
     */
    public List<Posicion> cargarUltimosPuntos(List<Posicion> siNoHay) {
        String lista = prefs.get(CLICS_PUNTOS, null);
        if (lista != null) {
            List<Posicion> puntos = leerPuntos(lista);
            if (!puntos.isEmpty()) return puntos;
        }
        return cargarPuntoAntiguo().map(List::of).orElse(siNoHay);
    }

    /** "x,y;x,y" → puntos; una lista mal escrita no devuelve ninguno. */
    static List<Posicion> leerPuntos(String lista) {
        List<Posicion> puntos = new ArrayList<>();
        try {
            for (String par : lista.split(";")) {
                if (par.isBlank()) continue;
                String[] xy = par.split(",");
                if (xy.length != 2) return List.of();
                puntos.add(new Posicion(Integer.parseInt(xy[0].trim()), Integer.parseInt(xy[1].trim())));
            }
        } catch (NumberFormatException e) {
            return List.of();
        }
        return (puntos.size() <= ConfiguracionClics.MAXIMO_PUNTOS) ? puntos : puntos.subList(0, ConfiguracionClics.MAXIMO_PUNTOS);
    }

    static String escribirPuntos(List<Posicion> puntos) {
        StringBuilder sb = new StringBuilder();
        for (Posicion p : puntos) {
            if (sb.length() > 0) sb.append(';');
            sb.append(p.x()).append(',').append(p.y());
        }
        return sb.toString();
    }

    private Optional<Posicion> cargarPuntoAntiguo() {
        String x = prefs.get(CLICS_X, null);
        String y = prefs.get(CLICS_Y, null);
        if (x == null || y == null) return Optional.empty();
        try {
            return Optional.of(new Posicion(Integer.parseInt(x), Integer.parseInt(y)));
        } catch (NumberFormatException e) {
            return Optional.empty();
        }
    }

    /** Recuerda los puntos fijos (también se llama al elegirlos, aunque no se inicie). */
    public void guardarUltimosPuntos(List<Posicion> puntos) {
        if (puntos.isEmpty()) {
            prefs.remove(CLICS_PUNTOS);
            prefs.remove(CLICS_X);
            prefs.remove(CLICS_Y);
        } else {
            prefs.put(CLICS_PUNTOS, escribirPuntos(puntos));
            // El primero también donde lo buscan las versiones anteriores
            prefs.putInt(CLICS_X, puntos.get(0).x());
            prefs.putInt(CLICS_Y, puntos.get(0).y());
        }
        guardar();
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
        // Los puntos se conservan aunque ahora se use el cursor, para no perderlos.
        if (config.usaPosicionFija()) {
            guardarUltimosPuntos(config.puntos());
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
            ConfiguracionTecleo.Modo modo;
            try {
                modo = ConfiguracionTecleo.Modo.valueOf(prefs.get(TECLEO_MODO, predeterminada.modo().name()));
            } catch (IllegalArgumentException e) {
                modo = ConfiguracionTecleo.Modo.PULSAR;
            }
            return new ConfiguracionTecleo(tecla, intervalo, repeticiones, espera, monitor, limite,
                    modo, cargarTeclasAlternas());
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
        prefs.put(TECLEO_MODO, config.modo().name());
        guardarTeclasAlternas(config.alternas());
        guardar();
    }

    /** Carpeta donde se guardó o se cargó la última grabación, para abrir ahí el diálogo. */
    public Optional<String> cargarUltimaCarpeta() {
        return cargarUltimaCarpeta("grabaciones");
    }

    public void guardarUltimaCarpeta(String carpeta) {
        guardarUltimaCarpeta("grabaciones", carpeta);
    }

    /**
     * La última carpeta usada para un tipo de archivo ("grabaciones", "perfiles"…).
     * Las grabaciones usan además la clave de versiones anteriores.
     */
    public Optional<String> cargarUltimaCarpeta(String tipo) {
        String c = prefs.get(ULTIMA_CARPETA + "." + tipo, null);
        if (c == null && tipo.equals("grabaciones")) c = prefs.get(ULTIMA_CARPETA, null);
        return Optional.ofNullable(c).filter(x -> !x.isBlank());
    }

    public void guardarUltimaCarpeta(String tipo, String carpeta) {
        if (carpeta == null || carpeta.isBlank()) return;
        prefs.put(ULTIMA_CARPETA + "." + tipo, carpeta);
        guardar();
    }

    /** La carpeta de grabaciones elegida en Opciones; vacío = la predeterminada. */
    public Optional<String> cargarCarpetaGrabaciones() {
        return Optional.ofNullable(prefs.get(CARPETA_GRABACIONES, null)).filter(x -> !x.isBlank());
    }

    public void guardarCarpetaGrabaciones(String carpeta) {
        if (carpeta == null || carpeta.isBlank()) prefs.remove(CARPETA_GRABACIONES);
        else prefs.put(CARPETA_GRABACIONES, carpeta);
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

    /** Teclas que se alternan después de la principal (se recuerdan aunque el modo no sea "Alternar"). */
    public List<Atajo> cargarTeclasAlternas() {
        int cantidad = Math.min(prefs.getInt(TECLEO_ALTERNAS + ".cantidad", 0), ConfiguracionTecleo.MAXIMO_TECLAS - 1);
        List<Atajo> teclas = new ArrayList<>();
        for (int i = 0; i < cantidad; i++) {
            cargarAtajo(TECLEO_ALTERNAS + "." + i)
                    .filter(a -> a.tipo() == Atajo.Tipo.TECLA)
                    .ifPresent(teclas::add);
        }
        return teclas;
    }

    private void guardarTeclasAlternas(List<Atajo> teclas) {
        prefs.putInt(TECLEO_ALTERNAS + ".cantidad", teclas.size());
        for (int i = 0; i < teclas.size(); i++) {
            Atajo a = teclas.get(i);
            String clave = TECLEO_ALTERNAS + "." + i;
            prefs.put(clave + ".tipo", a.tipo().name());
            prefs.putInt(clave + ".codigo", a.codigo());
            prefs.putInt(clave + ".modificadores", a.modificadores());
            prefs.put(clave + ".nombre", a.nombre());
        }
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