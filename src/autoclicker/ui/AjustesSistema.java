package autoclicker.ui;

import autoclicker.RegistroErrores;
import autoclicker.persistencia.PreferenciasRepository;
import autoclicker.servicio.Actualizaciones;
import autoclicker.servicio.InicioConSistema;
import autoclicker.ui.componentes.BotonModerno;
import autoclicker.ui.componentes.ControlSegmentado;

import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import java.awt.Desktop;
import java.awt.GridLayout;
import java.net.URI;
import java.time.LocalDate;
import java.util.Optional;

/**
 * Opciones > Sistema: abrir al iniciar Windows y avisar de versiones nuevas
 * (se mira una vez al día, al abrir).
 */
final class AjustesSistema {

    static final String CLAVE_AVISAR = "actualizaciones.avisar";
    static final String CLAVE_ULTIMA_REVISION = "actualizaciones.ultimaRevision";

    private final PreferenciasRepository preferencias;
    private final Avisos avisos;
    private final BotonModerno buscarBtn = new BotonModerno("Buscar actualizaciones", BotonModerno.Variante.SECUNDARIO);
    private Actualizaciones.Version nueva;

    AjustesSistema(PreferenciasRepository preferencias, Avisos avisos) {
        this.preferencias = preferencias;
        this.avisos = avisos;
        buscarBtn.addActionListener(e -> {
            if (nueva != null) abrir(nueva.pagina());
            else buscar(true);
        });
    }

    /** Al abrir el programa: si toca (una vez al día) y está activado, mira si hay versión nueva. */
    void revisarAlAbrir() {
        if (!preferencias.cargarBooleano(CLAVE_AVISAR, true)) return;
        long hoy = LocalDate.now().toEpochDay();
        if (preferencias.cargarNumero(CLAVE_ULTIMA_REVISION, 0) == hoy) return;
        preferencias.guardarNumero(CLAVE_ULTIMA_REVISION, hoy);
        buscar(false);
    }

    private void buscar(boolean aPedido) {
        String actual = RegistroErrores.version();
        if (aPedido) {
            buscarBtn.setText("Buscando…");
            buscarBtn.setEnabled(false);
        }
        Actualizaciones.ultima().thenAccept(v -> SwingUtilities.invokeLater(() -> mostrar(v, actual, aPedido)));
    }

    private void mostrar(Optional<Actualizaciones.Version> v, String actual, boolean aPedido) {
        buscarBtn.setEnabled(true);
        if (v.isPresent() && Actualizaciones.esMasNueva(v.get().numero(), actual)) {
            nueva = v.get();
            buscarBtn.setText("Descargar la versión " + nueva.numero());
            avisos.enviar("Actualización", "hay una versión nueva: " + nueva.numero()
                    + " (Opciones > Sistema para descargarla)");
        } else if (aPedido) {
            buscarBtn.setText(v.isEmpty() ? "No se pudo comprobar: reintentar"
                    : "Tienes la última versión (" + actual + ")");
        }
    }

    private static void abrir(String pagina) {
        try {
            Desktop.getDesktop().browse(URI.create(pagina));
        } catch (Exception e) {
            RegistroErrores.error("No se pudo abrir el navegador", e);
        }
    }

    JComponent controles() {
        JPanel p = new JPanel(new GridLayout(0, 1, 0, 8));
        p.setOpaque(false);
        if (InicioConSistema.disponible()) {
            ControlSegmentado<Boolean> inicio = new ControlSegmentado<>(new Boolean[]{false, true},
                    new String[]{"No abrir solo", "Abrir al iniciar Windows"});
            inicio.setSeleccion(InicioConSistema.activado());
            inicio.alCambiar(v -> {
                if (!InicioConSistema.activar(v)) inicio.setSeleccion(!v);
            });
            p.add(inicio);
        }
        ControlSegmentado<Boolean> avisar = new ControlSegmentado<>(new Boolean[]{true, false},
                new String[]{"Avisar de versiones nuevas", "No avisar"});
        avisar.setSeleccion(preferencias.cargarBooleano(CLAVE_AVISAR, true));
        avisar.alCambiar(v -> preferencias.guardarBooleano(CLAVE_AVISAR, v));
        p.add(avisar);
        p.add(buscarBtn);
        return p;
    }
}
