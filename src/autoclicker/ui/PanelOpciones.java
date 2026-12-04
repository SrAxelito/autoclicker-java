package autoclicker.ui;

import autoclicker.RegistroErrores;
import autoclicker.servicio.Variacion;
import autoclicker.servicio.VentanasSistema;
import autoclicker.persistencia.PreferenciasRepository;
import autoclicker.ui.componentes.BotonModerno;
import autoclicker.ui.componentes.CampoNumerico;
import autoclicker.ui.componentes.ControlSegmentado;
import autoclicker.ui.componentes.PanelDesplazable;
import autoclicker.ui.componentes.PanelTarjeta;
import autoclicker.ui.componentes.Animacion;
import autoclicker.ui.componentes.SelectorAcento;
import autoclicker.ui.tema.Acento;
import autoclicker.ui.tema.Tema;
import autoclicker.ui.tema.PreferenciaTema;

import javax.swing.*;
import java.awt.datatransfer.StringSelection;
import java.awt.*;

/**
 * Página de opciones (la última de la barra lateral): tema, parada de
 * emergencia, modo AFK, perfiles, bandeja y ayuda. Se desplaza si no cabe.
 */
// Hereda Serializable de Swing, pero nunca se serializa: el aviso "serial" no aplica.
@SuppressWarnings("serial")
final class PanelOpciones extends JPanel {

    /**
     * @param selectorParada selector del atajo de la parada de emergencia (lo crea la ventana,
     *                       que es quien registra el atajo)
     */
    PanelOpciones(PreferenciasRepository preferencias, JComponent selectorParada,
                  AjustesAfk afk, GestorPerfiles perfiles, java.util.function.IntConsumer alCambiarVariacion,
                  JComponent controlesAvisos, JComponent controlesProgramar, JComponent controlesSistema) {
        super(new BorderLayout());
        setOpaque(false);
        // LayoutPila y no GridBagLayout: con la ventana angosta, GridBag aplastaba las tarjetas
        JPanel raiz = new JPanel(new LayoutPila());
        raiz.setOpaque(false);

        ControlSegmentado<PreferenciaTema> selectorTema = new ControlSegmentado<>(PreferenciaTema.values());
        selectorTema.setSeleccion(Tema.preferencia());
        selectorTema.alCambiar(tema -> {
            Tema.aplicarPreferencia(tema);
            preferencias.guardarTema(tema.name());
            SwingUtilities.getWindowAncestor(this).repaint();
        });

        PanelTarjeta tarjetaTema = Diseno.tarjeta("Tema", selectorTema,
                "Sistema sigue el modo claro u oscuro del equipo");

        SelectorAcento selectorAcento = new SelectorAcento(Tema.acento());
        autoclicker.ui.componentes.Nota notaAcento = new autoclicker.ui.componentes.Nota(textoAcento(Tema.acento()));
        selectorAcento.setAlCambiar(a -> {
            Tema.aplicarAcento(a);
            preferencias.guardarTexto(CLAVE_ACENTO, a.name());
            notaAcento.setText(textoAcento(a));
            SwingUtilities.getWindowAncestor(this).repaint();
        });
        JPanel contenidoAcento = new JPanel(new BorderLayout(0, 8));
        contenidoAcento.setOpaque(false);
        contenidoAcento.add(selectorAcento, BorderLayout.NORTH);
        PanelTarjeta tarjetaAcento = new PanelTarjeta("Color de acento");
        tarjetaAcento.getContenido().add(contenidoAcento, BorderLayout.NORTH);
        tarjetaAcento.getContenido().add(notaAcento, BorderLayout.CENTER);

        ControlSegmentado<Boolean> selectorAnimaciones = new ControlSegmentado<>(new Boolean[]{true, false},
                new String[]{"Con animaciones", "Sin animaciones"});
        selectorAnimaciones.setSeleccion(Animacion.activas());
        selectorAnimaciones.alCambiar(v -> {
            Animacion.setActivas(v);
            preferencias.guardarBooleano(CLAVE_ANIMACIONES, v);
        });
        PanelTarjeta tarjetaAnimaciones = Diseno.tarjeta("Animaciones", selectorAnimaciones,
                "Movimientos suaves al cambiar de sección, plegar la barra o elegir una opción. "
                        + "Sin animaciones todo cambia al instante");

        PanelTarjeta tarjetaParada = Diseno.tarjeta("Parada de emergencia", selectorParada,
                "Detiene todo desde cualquier pestaña, aunque la ventana no esté activa");

        PanelTarjeta tarjetaAfk = tarjetaAfk(afk);

        Integer[] porcentajes = java.util.Arrays.stream(Variacion.OPCIONES).boxed().toArray(Integer[]::new);
        String[] textos = java.util.Arrays.stream(Variacion.OPCIONES)
                .mapToObj(v -> v == 0 ? "Siempre igual" : "± " + v + " %").toArray(String[]::new);
        ControlSegmentado<Integer> selectorVariacion = new ControlSegmentado<>(porcentajes, textos);
        int actual = preferencias.cargarVariacion();
        selectorVariacion.setSeleccion(java.util.Arrays.stream(Variacion.OPCIONES).anyMatch(v -> v == actual) ? actual : 0);
        selectorVariacion.alCambiar(v -> {
            preferencias.guardarVariacion(v);
            alCambiarVariacion.accept(v);
        });
        PanelTarjeta tarjetaVariacion = Diseno.tarjeta("Variación de tiempos", selectorVariacion,
                "Alarga o acorta un poco cada intervalo y cada espera, para un ritmo menos regular");

        PanelTarjeta tarjetaProgramar = Diseno.tarjeta("Programar", controlesProgramar,
                "Antes de apagar o suspender hay una cuenta atrás de 60 s que se puede cancelar");
        PanelTarjeta tarjetaAvisos = Diseno.tarjeta("Avisos", controlesAvisos,
                "Cuando algo termina solo (repeticiones o límite de tiempo) o pasa algo programado");

        PanelTarjeta tarjetaArchivos = Diseno.tarjeta("Archivos", controlesArchivos(preferencias),
                "Guardar (en las pestañas de grabación) va directo aquí; Guardar como… abre la ventana del sistema");

        PanelTarjeta tarjetaPerfiles = Diseno.tarjeta("Perfiles", perfiles.botones(),
                "Guarda los ajustes por juego, o empieza con una plantilla");

        BotonModerno copiarBtn = new BotonModerno("Copiar información para soporte", BotonModerno.Variante.SECUNDARIO);
        copiarBtn.addActionListener(e -> {
            Toolkit.getDefaultToolkit().getSystemClipboard().setContents(
                    new StringSelection(RegistroErrores.informeParaSoporte(60)), null);
            copiarBtn.setText("Copiado: pégalo al pedir ayuda");
        });
        PanelTarjeta tarjetaSoporte = Diseno.tarjeta("Ayuda (versión " + RegistroErrores.version() + ")",
                copiarBtn, "Versión, sistema y los últimos errores registrados");

        PanelTarjeta tarjetaBandeja = null;
        if (IconoBandeja.esCompatible()) {
            ControlSegmentado<Boolean> selectorBandeja = new ControlSegmentado<>(
                    new Boolean[]{true, false}, new String[]{"A la bandeja", "A la barra de tareas"});
            selectorBandeja.setSeleccion(preferencias.cargarMinimizarABandeja());
            selectorBandeja.alCambiar(preferencias::guardarMinimizarABandeja);
            tarjetaBandeja = Diseno.tarjeta("Al minimizar", selectorBandeja,
                    "En la bandeja los atajos siguen funcionando");
        }

        ControlSegmentado<Boolean> selectorMini = new ControlSegmentado<>(
                new Boolean[]{true, false}, new String[]{"Mostrar", "No mostrar"});
        selectorMini.setSeleccion(preferencias.cargarMiniPanel());
        selectorMini.alCambiar(preferencias::guardarMiniPanel);
        PanelTarjeta tarjetaMini = Diseno.tarjeta("Mini panel flotante", selectorMini,
                "Al minimizar con algo en marcha: un recuadro siempre visible con el estado y Detener");

        PanelTarjeta tarjetaSistema = Diseno.tarjeta("Sistema", controlesSistema,
                "Se mira una vez al día al abrir; nada se descarga sin que lo pidas");

        int fila = 0;
        agregar(raiz, tarjetaTema, fila++, 0);
        agregar(raiz, tarjetaAcento, fila++, 12);
        agregar(raiz, tarjetaAnimaciones, fila++, 12);
        agregar(raiz, tarjetaParada, fila++, 12);
        agregar(raiz, tarjetaAfk, fila++, 12);
        agregar(raiz, tarjetaVariacion, fila++, 12);
        agregar(raiz, tarjetaProgramar, fila++, 12);
        agregar(raiz, tarjetaAvisos, fila++, 12);
        agregar(raiz, tarjetaPerfiles, fila++, 12);
        agregar(raiz, tarjetaArchivos, fila++, 12);
        if (tarjetaBandeja != null) agregar(raiz, tarjetaBandeja, fila++, 12);
        agregar(raiz, tarjetaMini, fila++, 12);
        agregar(raiz, tarjetaSistema, fila++, 12);
        agregar(raiz, tarjetaSoporte, fila, 12);

        add(new PanelDesplazable(raiz), BorderLayout.CENTER);
    }

    /** Carpeta de grabaciones (Cambiar…, Abrir, Restablecer) y dónde abre Guardar como…. */
    private JComponent controlesArchivos(PreferenciasRepository preferencias) {
        autoclicker.ui.componentes.Nota ruta = new autoclicker.ui.componentes.Nota(
                "Carpeta de grabaciones: " + Archivos.carpetaGrabaciones(preferencias));
        BotonModerno cambiar = new BotonModerno("Cambiar…", BotonModerno.Variante.SECUNDARIO);
        BotonModerno abrir = new BotonModerno("Abrir carpeta", BotonModerno.Variante.SECUNDARIO);
        BotonModerno restablecer = new BotonModerno("Restablecer", BotonModerno.Variante.SECUNDARIO);
        Runnable mostrar = () -> {
            ruta.setText("Carpeta de grabaciones: " + Archivos.carpetaGrabaciones(preferencias));
            restablecer.setEnabled(preferencias.cargarCarpetaGrabaciones().isPresent());
            ruta.revalidate();
        };
        cambiar.addActionListener(e -> Archivos.elegirCarpeta(this, "Carpeta de grabaciones",
                Archivos.carpetaGrabaciones(preferencias)).ifPresent(c -> {
                    preferencias.guardarCarpetaGrabaciones(c.toString());
                    mostrar.run();
                }));
        abrir.addActionListener(e -> Archivos.mostrarEnExplorador(this, Archivos.carpetaGrabaciones(preferencias)));
        restablecer.addActionListener(e -> {
            preferencias.guardarCarpetaGrabaciones(null);
            mostrar.run();
        });
        restablecer.setToolTipText("Volver a Documentos/AutoClicker/Grabaciones");
        mostrar.run();

        JPanel botones = new JPanel(new java.awt.GridLayout(1, 3, 8, 0));
        botones.setOpaque(false);
        botones.add(cambiar);
        botones.add(abrir);
        botones.add(restablecer);

        ControlSegmentado<Boolean> abreEn = new ControlSegmentado<>(new Boolean[]{true, false},
                new String[]{"Última carpeta usada", "Carpeta de grabaciones"});
        abreEn.setSeleccion(preferencias.cargarBooleano(Archivos.ABRIR_EN_ULTIMA, true));
        abreEn.alCambiar(v -> preferencias.guardarBooleano(Archivos.ABRIR_EN_ULTIMA, v));
        JPanel filaAbre = new JPanel(new BorderLayout(0, 6));
        filaAbre.setOpaque(false);
        filaAbre.add(new autoclicker.ui.componentes.Nota("Guardar como… y Buscar otro archivo… abren en:"),
                BorderLayout.NORTH);
        filaAbre.add(abreEn, BorderLayout.CENTER);

        JPanel p = new JPanel(new LayoutPila());
        p.setOpaque(false);
        p.add(ruta, new LayoutPila.Lugar(0, 0));
        p.add(botones, new LayoutPila.Lugar(8, 0));
        p.add(filaAbre, new LayoutPila.Lugar(14, 0));
        return p;
    }

    static final String CLAVE_ACENTO = "acento";
    public static final String CLAVE_ANIMACIONES = "animaciones";

    private static String textoAcento(Acento a) {
        return a + " · Botones, selección y logo. Cada color tiene su tono para el tema claro y el oscuro.";
    }

    private static void agregar(JPanel panel, JComponent componente, int fila, int espacioArriba) {
        panel.add(componente, new LayoutPila.Lugar(espacioArriba, 0));
    }

    /**
     * Pausas del modo AFK: al usar el mouse o el teclado, y (en Windows) solo
     * con la ventana del juego al frente.
     */
    private PanelTarjeta tarjetaAfk(AjustesAfk afk) {
        ControlSegmentado<Boolean> alVolver = new ControlSegmentado<>(
                new Boolean[]{false, true}, new String[]{"No pausar", "Pausar al usar el PC"});
        CampoNumerico segundos = new CampoNumerico(afk.segundosParaReanudar(), 1, 600, 1, "s");
        alVolver.setSeleccion(afk.pausaAlVolver());
        segundos.setEnabled(afk.pausaAlVolver());
        Runnable guardar = () -> afk.setPausaAlVolver(Boolean.TRUE.equals(alVolver.getSeleccion()), segundos.getValor());
        alVolver.alCambiar(v -> {
            segundos.setEnabled(Boolean.TRUE.equals(v));
            guardar.run();
        });
        segundos.setAlCambiar(guardar);

        JPanel filaSegundos = new JPanel(new BorderLayout(10, 0));
        filaSegundos.setOpaque(false);
        filaSegundos.add(new autoclicker.ui.componentes.Nota("Reanudar tras no tocar nada durante"), BorderLayout.CENTER);
        segundos.setPreferredSize(new Dimension(150, segundos.getPreferredSize().height));
        filaSegundos.add(segundos, BorderLayout.EAST);

        JPanel contenido = new JPanel(new GridLayout(0, 1, 0, 8));
        contenido.setOpaque(false);
        contenido.add(alVolver);
        contenido.add(filaSegundos);

        if (afk.ventanaDisponible()) {
            BotonModerno elegir = new BotonModerno(textoVentana(afk.ventanaJuego()), BotonModerno.Variante.SECUNDARIO);
            elegir.addActionListener(e -> elegirVentana(afk, elegir));
            contenido.add(elegir);
        }
        return Diseno.tarjeta("Modo AFK", contenido,
                "Al pausar, los clics y teclas se detienen hasta que dejes el mouse y el teclado"
                        + (afk.ventanaDisponible() ? "; con un juego elegido, también si no está al frente" : ""));
    }

    private static String textoVentana(String juego) {
        return (juego == null) ? "Solo con el juego al frente: elegir ventana…" : "Solo con \"" + juego + "\" al frente";
    }

    /** Muestra las ventanas abiertas para elegir la del juego (o "Ninguna"). */
    private void elegirVentana(AjustesAfk afk, BotonModerno boton) {
        JPopupMenu menu = new JPopupMenu();
        JMenuItem ninguna = new JMenuItem("Ninguna (funciona con cualquier ventana)");
        ninguna.addActionListener(e -> {
            afk.setVentanaJuego(null);
            boton.setText(textoVentana(null));
        });
        menu.add(ninguna);
        menu.addSeparator();
        for (String titulo : VentanasSistema.titulosVisibles()) {
            if (titulo.equals("AutoClicker")) continue;
            String corto = titulo.length() > 60 ? titulo.substring(0, 59) + "…" : titulo;
            JMenuItem opcion = new JMenuItem(corto);
            opcion.addActionListener(e -> {
                // El título puede cambiar (nivel, FPS...): se deja acortarlo a lo que no cambia
                String texto = (String) JOptionPane.showInputDialog(this,
                        "Texto que siempre tiene el título del juego (puedes acortarlo):",
                        "Ventana del juego", JOptionPane.PLAIN_MESSAGE, null, null, titulo);
                if (texto != null && !texto.isBlank()) {
                    afk.setVentanaJuego(texto.trim());
                    boton.setText(textoVentana(texto.trim()));
                }
            });
            menu.add(opcion);
        }
        menu.show(boton, 0, boton.getHeight());
    }
}
