# Cambios

Todas las versiones de AutoClicker Java, de la más nueva a la más vieja.
Las descargas están en [Releases](https://github.com/SrAxelito/autoclicker-java/releases).

## Planeado para v3.0.0
- Extensión propia para las grabaciones (`.acgrab`), registrada por el
  instalador: con doble clic se abre AutoClicker con la grabación cargada.
  Los `.json` se seguirán cargando.

## v2.3.0 — Guardar sin vueltas

### Nuevo
- **Ventana nativa** para abrir y guardar (en Windows, la del Explorador, con
  búsqueda y accesos rápidos) en lugar del selector antiguo.
- **Carpeta de grabaciones** en Opciones > Archivos (por defecto
  `Documentos\AutoClicker\Grabaciones`), con *Cambiar…*, *Abrir carpeta* y
  *Restablecer*.
- **Guardar** va directo a esa carpeta con un nombre útil, como
  `Mouse y teclado 2026-12-03 22.03.json`; **Guardar como…** abre la ventana.
- **Recientes**: *Cargar* muestra las últimas 10 grabaciones que sirven en la
  pestaña, con duración y fecha.
- **Aviso al sobrescribir**: *Reemplazar*, *Guardar como copia* o *Cancelar*.

### Cambiado
- La última carpeta se recuerda por tipo (grabaciones y perfiles), y se
  puede elegir si *Guardar como…* abre ahí o en la carpeta de grabaciones.
- Exportar e importar perfiles también usa la ventana nativa.

## v2.2.0 — Diseño nuevo

### Nuevo
- **Nueve colores de acento** a elegir en Opciones: Plata (predeterminado),
  Lavanda, Ámbar, Coral, Lima, Celeste hielo, Rosa, Índigo y Arena, cada uno
  con su tono para el tema claro y el oscuro.
- **Temas nuevos**: oscuro "Medianoche" (casi negro, las tarjetas se separan
  por luz) y claro "Porcelana".
- **Fuente Inter** incluida: se ve igual en Windows, macOS y Linux.
- **Barra lateral plegable**: botón o <kbd>Ctrl</kbd>+<kbd>B</kbd> para dejar
  solo los iconos; se pliega sola con la ventana angosta.
- **Animaciones suaves**: la barra al plegarse, el resaltado de la sección que
  se desliza, los segmentos, los botones, el cambio de sección, la barra de
  progreso, el mini panel y los puntos de "en marcha" que laten. Se pueden
  desactivar en Opciones.

### Corregido
- Opciones ya no aplasta las tarjetas ni corta los controles con la ventana
  angosta o con escalado de Windows.
- Las notas de las tarjetas pasan a la línea siguiente en vez de cortarse con "…".
- La ventana se puede achicar hasta 640 px de ancho; las tarjetas en dos
  columnas se apilan cuando no caben.

## v2.1.0 — Dejarlo solo de noche

### Nuevo
- **Esperar color** (Rutinas): un paso que espera a que un punto de la
  pantalla tenga un color, o a que cambie (por ejemplo, a que se hunda el
  corcho al pescar), con tolerancia y tiempo máximo.
- **Variación de tiempos** (Opciones): ±10 % o ±25 % en cada intervalo y
  cada espera, para un ritmo menos regular. Desactivada por defecto.
- **Programar** (Opciones): iniciar una sección a una hora y detener todo a
  otra. Después, o cuando todo termina solo, **suspender o apagar el PC** con
  una cuenta atrás de 60 s que se puede cancelar.
- **Avisos**: notificación del sistema cuando algo termina solo y, si se
  configura, un mensaje a un canal de **Discord** (webhook).
- **Editor de grabaciones**: ver cada acción con su momento, quitar trozos,
  quedarse con uno, acortar pausas largas, quitar los movimientos del mouse y
  deshacer.
- **Abrir al iniciar Windows** (minimizado en la bandeja) y **aviso de
  versiones nuevas** una vez al día.
- **Bandeja**: "Detener todo" en el menú del icono.

### Cambiado
- Al detener una grabación con su atajo, la tecla del atajo ya no queda
  grabada al final.
- Los archivos de grabación guardan de qué pestaña son (formato versión 2);
  los anteriores se siguen cargando.

## v2.0.0 — Modo AFK

La versión pensada para juegos AFK: dejar el juego funcionando sin que te
saquen, sin que se vuelva loco cuando vuelves al PC y con ajustes por juego.

### Nuevo
- **Anti-AFK:** un gesto pequeño cada cierto tiempo (mover la cámara y volver,
  saltar, un paso adelante y atrás u otra tecla) para que el juego no te saque
  por inactividad. Muestra cuánto falta para el próximo gesto.
- **Rutinas:** secuencias de pasos armadas a mano — clic (simple, doble, en un
  punto), mantener clic, pulsar o mantener una tecla, esperar y mover el mouse
  (a un punto o relativo, para girar la cámara). Con nombre, repeticiones y
  guardado automático. Trae tres rutinas de ejemplo.
- **Pausar al usar el PC:** al mover el mouse o tocar el teclado todo se pausa,
  y sigue solo tras unos segundos sin tocar nada. Los clics y teclas del
  propio programa no cuentan.
- **Solo con el juego al frente (Windows):** se elige la ventana del juego y
  todo se pausa si otra ventana pasa al frente.
- **Varias cosas a la vez:** por ejemplo el Anti-AFK y una rutina, o el
  autoclicker y el autoteclado. La bandeja dice "2 en marcha".
- **Autoteclado con modos:** *Mantener* (deja la tecla apretada, para caminar o
  cargar) y *Alternar* (hasta 10 teclas que se turnan: A, D, A, D…).
- **Perfiles:** guardar todos los ajustes con un nombre (uno por juego),
  cargarlos, exportarlos a un archivo `.perfil` para pasárselos a otra
  persona e importarlos. Cuatro plantillas: *Clics rápidos*, *Mantener clic*,
  *Farmear con tecla* y *AFK seguro*. Al cargar, el programa se reinicia solo.
- **Mini panel flotante:** al minimizar con algo en marcha aparece un recuadro
  siempre visible con el estado, *Detener* y *Abrir*. Se puede arrastrar y
  desactivar en Opciones.
- **Instalador para Windows** (`.exe`): sin permisos de administrador, con
  accesos en el menú Inicio y el escritorio; cada versión nueva reemplaza a
  la anterior.

### Cambiado
- **Diseño 2.0:** barra lateral con iconos y grupos (Automático, Grabar y
  repetir, Juegos AFK), un punto verde o rojo en lo que está en marcha o
  grabando, y una frase que explica cada sección.
- **Opciones** es ahora una sección más (abajo en la barra), con
  desplazamiento, y se puede usar con cosas en marcha.
- **Teclado:** <kbd>Ctrl</kbd>+<kbd>1</kbd>…<kbd>8</kbd> cambia de sección,
  <kbd>Ctrl</kbd>+<kbd>,</kbd> abre Opciones y las flechas recorren la barra.

### Estabilidad
- **Una sola copia abierta:** si se abre otra vez, se trae al frente la que ya
  estaba en vez de abrir una segunda que pelee por los atajos.
- **Registro de errores** en la carpeta de datos y botón *Copiar información
  para soporte* en Opciones.
- **Menos memoria:** el ejecutable usa un recolector de basura más ligero y un
  límite de 128 MB.

## v1.11.0 — Parada de emergencia y puntos en rotación
- **Parada de emergencia:** <kbd>Ctrl</kbd>+<kbd>Alt</kbd>+<kbd>S</kbd> detiene
  todo lo que esté en marcha en cualquier pestaña. Se cambia en Opciones.
- **Varios puntos fijos:** el Autoclicker rota entre hasta 20 puntos (1 → 2 → 3 → 1…).
- **Pruebas de los servicios:** el autoclicker, el autoteclado y el reproductor
  se prueban ejecutando sesiones completas con controles simulados.

## v1.10.1 — Corrección
- Las tarjetas ya no se ven aplastadas cuando la ventana es más baja que las
  opciones (por ejemplo con dos monitores); ahora se desplazan.

## v1.10.0 — Grabaciones que no se pierden, mantener presionado y progreso
- *Cargar* y *Guardar* en todas las pestañas de grabación; cada una recuerda su
  última grabación al cerrar. La tarjeta muestra duración, acciones y origen.
- Velocidad de reproducción ×0.5, ×1, ×2 y ×4.
- Intervalo en ms, s o min en Autoclicker y Autoteclado.
- *Mantener presionado* en el Autoclicker.
- *Detener después de N minutos* en Autoclicker y Autoteclado.
- Barra de progreso y "faltan 8 s" en la barra de estado.
- Bandeja con estado y tema *Sistema*.
- Publicación automática del Release al llegar una versión nueva a `main`.

## v1.9.0 — Punto fijo, bandeja del sistema y reproducción más ligera
- Clics en un punto de la pantalla en vez de en el cursor (*Elegir punto*).
- Al minimizar se esconde en la bandeja y los atajos siguen funcionando.
- Aviso si el monitor activo se desconecta; sigue cuando vuelve.
- Las grabaciones se reproducen sin espera activa.

## v1.8.0 — Autoteclado, monitor activo y optimización para juegos
- Pestaña *Autoteclado*: una tecla o combinación de forma repetida.
- *Monitor activo*: la sesión se pausa mientras el cursor está en otra pantalla.
- Intervalo mínimo de 10 ms (20 ms con doble clic) y presión mínima de 5 ms.

## v1.7.0 — Grabaciones en archivo
- Exportar e importar grabaciones a archivos JSON.
- Límite mínimo de 10 ms entre clics para no saturar la cola de eventos.

## v1.6.1 / v1.6.0 — Interfaz adaptable
- Las opciones se desplazan en pantallas pequeñas; el estado y los botones
  siempre se ven.
- Atajos con <kbd>Ctrl</kbd>, <kbd>Alt</kbd>, <kbd>Shift</kbd>, <kbd>Win</kbd>
  y botones laterales del mouse.
- Temas claro y oscuro.
