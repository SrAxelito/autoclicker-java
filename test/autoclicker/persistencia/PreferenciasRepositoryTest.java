package autoclicker.persistencia;

import java.util.List;
import autoclicker.modelo.Atajo;
import autoclicker.modelo.BotonMouse;
import autoclicker.modelo.ConfiguracionClics;
import autoclicker.modelo.ConfiguracionTecleo;
import autoclicker.modelo.Posicion;
import autoclicker.modelo.Velocidad;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.prefs.Preferences;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PreferenciasRepositoryTest {

    private static final ConfiguracionClics PREDETERMINADA =
            new ConfiguracionClics(100, 0, 3, BotonMouse.IZQUIERDO, false);
    private static final ConfiguracionTecleo PREDETERMINADA_TECLEO =
            new ConfiguracionTecleo(new Atajo(Atajo.Tipo.TECLA, 57, 0, "Espacio"), 100, 0, 3);

    private Preferences nodo;
    private PreferenciasRepository repositorio;

    @BeforeEach
    void preparar() {
        nodo = new PreferenciasEnMemoria();
        repositorio = new PreferenciasRepository(nodo);
    }

    @Test
    void sinNadaGuardadoNoDevuelveAtajoNiTema() {
        assertTrue(repositorio.cargarAtajo("atajo").isEmpty());
        assertTrue(repositorio.cargarTema().isEmpty());
    }

    @Test
    void unAtajoDeTecladoSeGuardaYSeRecuperaIgual() {
        Atajo guardado = new Atajo(Atajo.Tipo.TECLA, 66, Atajo.CTRL | Atajo.SHIFT, "Ctrl + Shift + F8");

        repositorio.guardarAtajo("atajo.mouse.grabar", guardado);

        assertEquals(Optional.of(guardado), repositorio.cargarAtajo("atajo.mouse.grabar"));
    }

    @Test
    void unAtajoDeMouseSeGuardaYSeRecuperaIgual() {
        Atajo guardado = new Atajo(Atajo.Tipo.MOUSE, 5, 0, "Botón lateral 2");

        repositorio.guardarAtajo("atajo", guardado);

        assertEquals(Optional.of(guardado), repositorio.cargarAtajo("atajo"));
    }

    @Test
    void cadaClaveGuardaSuPropioAtajo() {
        Atajo grabar = new Atajo(Atajo.Tipo.TECLA, 65, 0, "F7");
        Atajo reproducir = new Atajo(Atajo.Tipo.TECLA, 66, 0, "F8");

        repositorio.guardarAtajo("atajo.mouse.grabar", grabar);
        repositorio.guardarAtajo("atajo.mouse.reproducir", reproducir);

        assertEquals(Optional.of(grabar), repositorio.cargarAtajo("atajo.mouse.grabar"));
        assertEquals(Optional.of(reproducir), repositorio.cargarAtajo("atajo.mouse.reproducir"));
        assertTrue(repositorio.cargarAtajo("atajo.teclado.grabar").isEmpty());
    }

    @Test
    void guardarDeNuevoReemplazaElAtajoAnterior() {
        repositorio.guardarAtajo("atajo", new Atajo(Atajo.Tipo.TECLA, 64, Atajo.CTRL, "Ctrl + F6"));
        Atajo nuevo = new Atajo(Atajo.Tipo.MOUSE, 4, 0, "Botón lateral 1");

        repositorio.guardarAtajo("atajo", nuevo);

        assertEquals(Optional.of(nuevo), repositorio.cargarAtajo("atajo"));
    }

    @Test
    void unTipoDesconocidoSeIgnoraEnLugarDeFallar() {
        repositorio.guardarAtajo("atajo", new Atajo(Atajo.Tipo.TECLA, 64, 0, "F6"));
        nodo.put("atajo.tipo", "JOYSTICK");

        assertTrue(repositorio.cargarAtajo("atajo").isEmpty());
    }

    @Test
    void unCodigoInvalidoSeIgnoraEnLugarDeFallar() {
        repositorio.guardarAtajo("atajo", new Atajo(Atajo.Tipo.TECLA, 64, 0, "F6"));
        nodo.putInt("atajo.codigo", 0);

        assertTrue(repositorio.cargarAtajo("atajo").isEmpty());
    }

    @Test
    void unAtajoAMediasSeIgnora() {
        nodo.put("atajo.tipo", "TECLA");
        nodo.putInt("atajo.codigo", 64);
        // falta el nombre

        assertTrue(repositorio.cargarAtajo("atajo").isEmpty());
    }

    @Test
    void elTemaSeGuardaYSeRecupera() {
        repositorio.guardarTema("OSCURO");

        assertEquals(Optional.of("OSCURO"), repositorio.cargarTema());
    }

    // ---- Parámetros del autoclicker ----

    @Test
    void sinNadaGuardadoLaConfiguracionDeClicsEsLaPredeterminada() {
        assertEquals(PREDETERMINADA, repositorio.cargarConfiguracionClics(PREDETERMINADA));
    }

    @Test
    void laConfiguracionDeClicsSeGuardaYSeRecuperaIgual() {
        ConfiguracionClics guardada = new ConfiguracionClics(250, 40, 0, BotonMouse.DERECHO, true);

        repositorio.guardarConfiguracionClics(guardada);

        assertEquals(guardada, repositorio.cargarConfiguracionClics(PREDETERMINADA));
    }

    @Test
    void guardarDeNuevoReemplazaLaConfiguracionDeClicsAnterior() {
        repositorio.guardarConfiguracionClics(new ConfiguracionClics(250, 40, 0, BotonMouse.DERECHO, true));
        ConfiguracionClics nueva = new ConfiguracionClics(15, 0, 10, BotonMouse.CENTRAL, false);

        repositorio.guardarConfiguracionClics(nueva);

        assertEquals(nueva, repositorio.cargarConfiguracionClics(PREDETERMINADA));
    }

    @Test
    void loQueFaltaDeLaConfiguracionDeClicsSeCompletaConLoPredeterminado() {
        nodo.putLong("clics.intervaloMs", 750);

        assertEquals(new ConfiguracionClics(750, 0, 3, BotonMouse.IZQUIERDO, false),
                repositorio.cargarConfiguracionClics(PREDETERMINADA));
    }

    @Test
    void unBotonDesconocidoSeIgnoraEnLugarDeFallar() {
        repositorio.guardarConfiguracionClics(new ConfiguracionClics(250, 40, 0, BotonMouse.DERECHO, true));
        nodo.put("clics.boton", "LATERAL");

        assertEquals(PREDETERMINADA, repositorio.cargarConfiguracionClics(PREDETERMINADA));
    }

    @Test
    void unIntervaloMenorAlMinimoSeSubeAlMinimoConservandoLosDemasParametros() {
        repositorio.guardarConfiguracionClics(new ConfiguracionClics(250, 40, 5, BotonMouse.DERECHO, false));
        nodo.putLong("clics.intervaloMs", 1);

        assertEquals(new ConfiguracionClics(10, 40, 5, BotonMouse.DERECHO, false),
                repositorio.cargarConfiguracionClics(PREDETERMINADA));

        nodo.putBoolean("clics.dobleClic", true);
        assertEquals(new ConfiguracionClics(20, 40, 5, BotonMouse.DERECHO, true),
                repositorio.cargarConfiguracionClics(PREDETERMINADA));

        nodo.putBoolean("clics.dobleClic", false);
        nodo.putLong("clics.intervaloMs", 0);
        assertEquals(new ConfiguracionClics(10, 40, 5, BotonMouse.DERECHO, false),
                repositorio.cargarConfiguracionClics(PREDETERMINADA));
        nodo.putLong("clics.intervaloMs", -15);
        assertEquals(new ConfiguracionClics(10, 40, 5, BotonMouse.DERECHO, false),
                repositorio.cargarConfiguracionClics(PREDETERMINADA));
    }

    @Test
    void unNumeroQueNoSePuedeLeerSeCambiaPorElPredeterminado() {
        repositorio.guardarConfiguracionClics(new ConfiguracionClics(250, 40, 0, BotonMouse.DERECHO, true));
        nodo.put("clics.maxClics", "muchos");

        assertEquals(new ConfiguracionClics(250, 0, 0, BotonMouse.DERECHO, true),
                repositorio.cargarConfiguracionClics(PREDETERMINADA));
    }

    // ---- Repeticiones de las pestañas de grabación ----

    @Test
    void sinNadaGuardadoLasRepeticionesSonLasPredeterminadas() {
        assertEquals(1, repositorio.cargarRepeticiones("repeticiones.mouse", 1));
    }

    @Test
    void lasRepeticionesSeGuardanYSeRecuperan() {
        repositorio.guardarRepeticiones("repeticiones.mouse", 25);

        assertEquals(25, repositorio.cargarRepeticiones("repeticiones.mouse", 1));
    }

    @Test
    void ceroRepeticionesTambienSeRecuerda() {
        repositorio.guardarRepeticiones("repeticiones.teclado", 0);

        assertEquals(0, repositorio.cargarRepeticiones("repeticiones.teclado", 1));
    }

    @Test
    void cadaPestanaGuardaSusPropiasRepeticiones() {
        repositorio.guardarRepeticiones("repeticiones.mouse", 5);
        repositorio.guardarRepeticiones("repeticiones.teclado", 8);

        assertEquals(5, repositorio.cargarRepeticiones("repeticiones.mouse", 1));
        assertEquals(8, repositorio.cargarRepeticiones("repeticiones.teclado", 1));
        assertEquals(1, repositorio.cargarRepeticiones("repeticiones.completo", 1));
    }

    @Test
    void unasRepeticionesNegativasSeIgnoran() {
        nodo.putInt("repeticiones.mouse", -4);

        assertEquals(1, repositorio.cargarRepeticiones("repeticiones.mouse", 1));
    }

    // ---- Parámetros del autoteclado ----

    @Test
    void sinNadaGuardadoLaConfiguracionDeTecleoEsLaPredeterminada() {
        assertEquals(PREDETERMINADA_TECLEO, repositorio.cargarConfiguracionTecleo(PREDETERMINADA_TECLEO));
    }

    @Test
    void laConfiguracionDeTecleoSeGuardaYSeRecupera() {
        Atajo ctrlV = new Atajo(Atajo.Tipo.TECLA, 47, Atajo.CTRL, "Ctrl + V");
        ConfiguracionTecleo guardada = new ConfiguracionTecleo(ctrlV, 50, 10, 1);

        repositorio.guardarConfiguracionTecleo(guardada);

        assertEquals(guardada, repositorio.cargarConfiguracionTecleo(PREDETERMINADA_TECLEO));
    }

    @Test
    void datosCorruptosVuelvenLaConfiguracionPredeterminada() {
        Atajo ctrlV = new Atajo(Atajo.Tipo.TECLA, 47, Atajo.CTRL, "Ctrl + V");
        repositorio.guardarConfiguracionTecleo(new ConfiguracionTecleo(ctrlV, 50, 10, 1));

        // Tecla de tipo MOUSE en tecleo: corrupto
        nodo.put("tecleo.tecla.tipo", "MOUSE");
        assertEquals(PREDETERMINADA_TECLEO, repositorio.cargarConfiguracionTecleo(PREDETERMINADA_TECLEO));

        // Repeticiones negativas: corrupto
        nodo.put("tecleo.tecla.tipo", "TECLA");
        nodo.putInt("tecleo.repeticiones", -5);
        assertEquals(PREDETERMINADA_TECLEO, repositorio.cargarConfiguracionTecleo(PREDETERMINADA_TECLEO));

        // Espera negativa: corrupto
        nodo.putInt("tecleo.repeticiones", 0);
        nodo.putInt("tecleo.esperaSegundos", -1);
        assertEquals(PREDETERMINADA_TECLEO, repositorio.cargarConfiguracionTecleo(PREDETERMINADA_TECLEO));
    }

    @Test
    void unIntervaloDeTecleoMenorAlMinimoSeSubeAlMinimo() {
        Atajo espacio = new Atajo(Atajo.Tipo.TECLA, 57, 0, "Espacio");
        repositorio.guardarConfiguracionTecleo(new ConfiguracionTecleo(espacio, 50, 10, 1));
        nodo.putLong("tecleo.intervaloMs", 1);

        assertEquals(new ConfiguracionTecleo(espacio, 10, 10, 1),
                repositorio.cargarConfiguracionTecleo(PREDETERMINADA_TECLEO));

        nodo.putLong("tecleo.intervaloMs", 0);
        assertEquals(new ConfiguracionTecleo(espacio, 10, 10, 1),
                repositorio.cargarConfiguracionTecleo(PREDETERMINADA_TECLEO));

        nodo.putLong("tecleo.intervaloMs", -10);
        assertEquals(new ConfiguracionTecleo(espacio, 10, 10, 1),
                repositorio.cargarConfiguracionTecleo(PREDETERMINADA_TECLEO));
    }

    // ---- Monitor activo ----

    @Test
    void elMonitorDeCadaConfiguracionSeGuardaYSeRecupera() {
        ConfiguracionClics clics = new ConfiguracionClics(100, 0, 3, BotonMouse.IZQUIERDO, false, 1);
        repositorio.guardarConfiguracionClics(clics);
        assertEquals(1, repositorio.cargarConfiguracionClics(PREDETERMINADA).monitor());

        Atajo espacio = new Atajo(Atajo.Tipo.TECLA, 57, 0, "Espacio");
        ConfiguracionTecleo tecleo = new ConfiguracionTecleo(espacio, 100, 0, 3, 2);
        repositorio.guardarConfiguracionTecleo(tecleo);
        assertEquals(2, repositorio.cargarConfiguracionTecleo(PREDETERMINADA_TECLEO).monitor());
    }

    @Test
    void sinDatoDeMonitorVuelveElPredeterminado() {
        assertEquals(ConfiguracionClics.TODOS_LOS_MONITORES,
                repositorio.cargarConfiguracionClics(PREDETERMINADA).monitor());
        assertEquals(ConfiguracionClics.TODOS_LOS_MONITORES,
                repositorio.cargarConfiguracionTecleo(PREDETERMINADA_TECLEO).monitor());
    }

    @Test
    void unValorMenorQueMenosUnoVuelveElPredeterminado() {
        nodo.putInt("clics.monitor", -2);
        assertEquals(ConfiguracionClics.TODOS_LOS_MONITORES,
                repositorio.cargarConfiguracionClics(PREDETERMINADA).monitor());

        nodo.putInt("tecleo.monitor", -5);
        assertEquals(ConfiguracionClics.TODOS_LOS_MONITORES,
                repositorio.cargarConfiguracionTecleo(PREDETERMINADA_TECLEO).monitor());
    }

    @Test
    void clicsMonitorYTecleoMonitorNoSeMezclan() {
        ConfiguracionClics clics = new ConfiguracionClics(100, 0, 3, BotonMouse.IZQUIERDO, false, 0);
        Atajo espacio = new Atajo(Atajo.Tipo.TECLA, 57, 0, "Espacio");
        ConfiguracionTecleo tecleo = new ConfiguracionTecleo(espacio, 100, 0, 3, 1);

        repositorio.guardarConfiguracionClics(clics);
        repositorio.guardarConfiguracionTecleo(tecleo);

        assertEquals(0, repositorio.cargarConfiguracionClics(PREDETERMINADA).monitor());
        assertEquals(1, repositorio.cargarConfiguracionTecleo(PREDETERMINADA_TECLEO).monitor());
    }

    @Test
    void elPuntoFijoDeLosClicsSeGuardaYSeRecupera() {
        ConfiguracionClics guardada = new ConfiguracionClics(250, 40, 0, BotonMouse.DERECHO, false)
                .conPosicion(new Posicion(-1920, 540));

        repositorio.guardarConfiguracionClics(guardada);

        assertEquals(guardada, repositorio.cargarConfiguracionClics(PREDETERMINADA));
        assertEquals(Optional.of(new Posicion(-1920, 540)), repositorio.cargarUltimaPosicion());
    }

    @Test
    void alVolverAlCursorSeRecuerdaElUltimoPuntoFijo() {
        ConfiguracionClics base = new ConfiguracionClics(250, 40, 0, BotonMouse.DERECHO, false);
        repositorio.guardarConfiguracionClics(base.conPosicion(new Posicion(100, 200)));

        repositorio.guardarConfiguracionClics(base);

        assertEquals(base, repositorio.cargarConfiguracionClics(PREDETERMINADA));
        assertEquals(Optional.of(new Posicion(100, 200)), repositorio.cargarUltimaPosicion());
    }

    @Test
    void sinPuntoGuardadoNoHayUltimaPosicion() {
        assertEquals(Optional.empty(), repositorio.cargarUltimaPosicion());
        nodo.putBoolean("clics.posicionFija", true);
        assertEquals(PREDETERMINADA, repositorio.cargarConfiguracionClics(PREDETERMINADA));
    }

    @Test
    void unPuntoGuardadoCorruptoSeIgnora() {
        nodo.put("clics.posicionX", "abc");
        nodo.put("clics.posicionY", "10");
        assertEquals(Optional.empty(), repositorio.cargarUltimaPosicion());
    }

    @Test
    void porDefectoSeMinimizaALaBandejaYSePuedeCambiar() {
        assertTrue(repositorio.cargarMinimizarABandeja());

        repositorio.guardarMinimizarABandeja(false);
        assertEquals(false, repositorio.cargarMinimizarABandeja());

        repositorio.guardarMinimizarABandeja(true);
        assertTrue(repositorio.cargarMinimizarABandeja());
    }

    @Test
    void laVelocidadSeGuardaPorPestanaYPorDefectoEsNormal() {
        assertEquals(Velocidad.NORMAL, repositorio.cargarVelocidad("velocidad.mouse"));

        repositorio.guardarVelocidad("velocidad.mouse", Velocidad.MUY_RAPIDA);
        repositorio.guardarVelocidad("velocidad.teclado", Velocidad.LENTA);

        assertEquals(Velocidad.MUY_RAPIDA, repositorio.cargarVelocidad("velocidad.mouse"));
        assertEquals(Velocidad.LENTA, repositorio.cargarVelocidad("velocidad.teclado"));
    }

    @Test
    void laUltimaCarpetaSeRecuerda() {
        assertTrue(repositorio.cargarUltimaCarpeta().isEmpty());
        repositorio.guardarUltimaCarpeta("C:\\Users\\alex\\Macros");
        assertEquals(Optional.of("C:\\Users\\alex\\Macros"), repositorio.cargarUltimaCarpeta());
        repositorio.guardarUltimaCarpeta("  ");
        assertEquals(Optional.of("C:\\Users\\alex\\Macros"), repositorio.cargarUltimaCarpeta());
    }

    @Test
    void mantenerPresionadoSeGuardaYSeRecupera() {
        ConfiguracionClics mantenida = new ConfiguracionClics(100, 0, 3, BotonMouse.CENTRAL, false, -1, null, true);
        repositorio.guardarConfiguracionClics(mantenida);
        assertEquals(mantenida, repositorio.cargarConfiguracionClics(PREDETERMINADA));
    }

    @Test
    void siSeGuardoDobleClicYMantenerAlaVezGanaElDobleClic() {
        nodo.putBoolean("clics.dobleClic", true);
        nodo.putBoolean("clics.mantener", true);
        ConfiguracionClics cargada = repositorio.cargarConfiguracionClics(PREDETERMINADA);
        assertTrue(cargada.dobleClic());
        assertFalse(cargada.mantener());
    }

    @Test
    void laUnidadDelIntervaloSeGuardaConSuClave() {
        assertTrue(repositorio.cargarUnidad("clics.unidadIntervalo").isEmpty());
        repositorio.guardarUnidad("clics.unidadIntervalo", "MIN");
        assertEquals(Optional.of("MIN"), repositorio.cargarUnidad("clics.unidadIntervalo"));
    }

    @Test
    void elLimiteDeTiempoSeGuardaEnAutoclickerYAutoteclado() {
        ConfiguracionClics clics = PREDETERMINADA.conLimite(45);
        ConfiguracionTecleo tecleo = new ConfiguracionTecleo(PREDETERMINADA_TECLEO.tecla(), 100, 0, 3, -1, 90);

        repositorio.guardarConfiguracionClics(clics);
        repositorio.guardarConfiguracionTecleo(tecleo);

        assertEquals(45, repositorio.cargarConfiguracionClics(PREDETERMINADA).limiteMinutos());
        assertEquals(90, repositorio.cargarConfiguracionTecleo(PREDETERMINADA_TECLEO).limiteMinutos());
    }

    @Test
    void unLimiteGuardadoFueraDeRangoSeTomaComoSinLimite() {
        nodo.putInt("clics.limiteMinutos", 99_999);
        nodo.putInt("clics.intervaloMs", 250);
        ConfiguracionClics cargada = repositorio.cargarConfiguracionClics(PREDETERMINADA);
        assertEquals(0, cargada.limiteMinutos());
        assertEquals(250, cargada.intervaloMs());
    }

    @Test
    void variosPuntosFijosSeGuardanEnOrden() {
        List<Posicion> puntos = List.of(new Posicion(-1920, 540), new Posicion(10, 20), new Posicion(300, 400));
        ConfiguracionClics guardada = PREDETERMINADA.conPuntos(puntos);

        repositorio.guardarConfiguracionClics(guardada);

        assertEquals(guardada, repositorio.cargarConfiguracionClics(PREDETERMINADA));
        assertEquals(puntos, repositorio.cargarUltimosPuntos(List.of()));
        assertEquals("-1920", nodo.get("clics.posicionX", null), "el primero, para versiones anteriores");
    }

    @Test
    void unPuntoGuardadoConUnaVersionAnteriorSeSigueLeyendo() {
        nodo.putBoolean("clics.posicionFija", true);
        nodo.putInt("clics.posicionX", 150);
        nodo.putInt("clics.posicionY", 300);

        assertEquals(List.of(new Posicion(150, 300)),
                repositorio.cargarConfiguracionClics(PREDETERMINADA).puntos());
    }

    @Test
    void sinPuntosNoQuedaNingunoRecordado() {
        repositorio.guardarUltimosPuntos(List.of(new Posicion(1, 2)));
        repositorio.guardarUltimosPuntos(List.of());
        assertEquals(List.of(), repositorio.cargarUltimosPuntos(List.of()));
    }

    @Test
    void unaListaDePuntosMalEscritaSeIgnora() {
        assertEquals(List.of(), PreferenciasRepository.leerPuntos("1,2;tres,4"));
        assertEquals(List.of(), PreferenciasRepository.leerPuntos("1,2,3"));
        assertEquals(List.of(new Posicion(1, 2), new Posicion(-3, 4)), PreferenciasRepository.leerPuntos("1,2; -3,4;"));
        assertEquals("1,2;-3,4", PreferenciasRepository.escribirPuntos(List.of(new Posicion(1, 2), new Posicion(-3, 4))));
    }

    @Test
    void losAjustesAfkSeGuardanYTienenValoresSeguros() {
        assertFalse(repositorio.cargarPausaAlVolver());
        assertEquals(5, repositorio.cargarSegundosParaReanudar());
        assertTrue(repositorio.cargarVentanaJuego().isEmpty());

        repositorio.guardarPausaAlVolver(true, 12);
        repositorio.guardarVentanaJuego("  Minecraft ");
        assertTrue(repositorio.cargarPausaAlVolver());
        assertEquals(12, repositorio.cargarSegundosParaReanudar());
        assertEquals(Optional.of("Minecraft"), repositorio.cargarVentanaJuego());

        repositorio.guardarVentanaJuego("");
        assertTrue(repositorio.cargarVentanaJuego().isEmpty());
        nodo.putInt("afk.segundosParaReanudar", -4);
        assertEquals(5, repositorio.cargarSegundosParaReanudar());
    }

    @Test
    void elModoYLasTeclasAlternasSeGuardan() {
        Atajo d = new Atajo(Atajo.Tipo.TECLA, 32, 0, "D");
        Atajo ctrlS = new Atajo(Atajo.Tipo.TECLA, 31, Atajo.CTRL, "Ctrl + S");
        ConfiguracionTecleo alternar = PREDETERMINADA_TECLEO.conModo(ConfiguracionTecleo.Modo.ALTERNAR, List.of(d, ctrlS));

        repositorio.guardarConfiguracionTecleo(alternar);

        ConfiguracionTecleo cargada = repositorio.cargarConfiguracionTecleo(PREDETERMINADA_TECLEO);
        assertEquals(ConfiguracionTecleo.Modo.ALTERNAR, cargada.modo());
        assertEquals(List.of(d, ctrlS), cargada.alternas());

        nodo.put("tecleo.modo", "BAILAR");
        assertEquals(ConfiguracionTecleo.Modo.PULSAR, repositorio.cargarConfiguracionTecleo(PREDETERMINADA_TECLEO).modo());
    }
}
