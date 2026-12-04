<div align="center">

# 🖱️ AutoClicker Java

### Automatización de escritorio multiplataforma de alta precisión para clics, mouse y teclado

[![Versión](https://img.shields.io/badge/versión-v2.3.0-0969da?style=flat-square)](https://github.com/SrAxelito/autoclicker-java/releases/latest)
[![Java](https://img.shields.io/badge/Java-21%2B-ED8B00?style=flat-square&logo=openjdk&logoColor=white)](https://adoptium.net/)
[![GUI](https://img.shields.io/badge/GUI-Swing%20%2F%20AWT-5382a1?style=flat-square&logo=java&logoColor=white)](https://docs.oracle.com/en/java/javase/21/docs/api/java.desktop/javax/swing/package-summary.html)
[![JNativeHook](https://img.shields.io/badge/JNativeHook-2.2.2-2ea44f?style=flat-square)](https://github.com/kwhat/jnativehook)
[![Modo AFK](https://img.shields.io/badge/modo-AFK-8957e5?style=flat-square)](#-guía-para-juegos-afk)
[![Plataformas](https://img.shields.io/badge/plataformas-Windows%20%7C%20macOS%20%7C%20Linux-lightgrey?style=flat-square)](https://github.com/SrAxelito/autoclicker-java/releases/latest)
[![Pruebas](https://img.shields.io/badge/pruebas-325%20pasadas-success?style=flat-square&logo=junit5&logoColor=white)](https://github.com/SrAxelito/autoclicker-java/actions)
[![Build](https://img.shields.io/github/actions/workflow/status/SrAxelito/autoclicker-java/compilar.yml?branch=main&style=flat-square&label=build)](https://github.com/SrAxelito/autoclicker-java/actions/workflows/compilar.yml)
[![Licencia](https://img.shields.io/badge/licencia-MIT-green?style=flat-square)](LICENSE)

<p align="center">
  <b>AutoClicker Java</b> es una solución moderna y ligera diseñada para la automatización cinemática y de entrada en sistemas de escritorio. Combina la potencia del subsistema nativo de <code>java.awt.Robot</code> con la captura global no bloqueante de <code>JNativeHook</code>, ofreciendo clics de cadencia ultra-estable, grabación/reproducción fiel de macros, rutinas y anti-AFK para juegos, perfiles por juego y una interfaz ergonómica con soporte de temas claro y oscuro.
</p>

---

### ⚡ Acceso Rápido para Todos (Cero Fricción, Sin Comandos)

<p align="center">
  <a href="https://github.com/SrAxelito/autoclicker-java/releases/latest">
    <img src="https://img.shields.io/badge/Descargar%20para-Windows%20(x64)-0078D6?style=for-the-badge&logo=windows&logoColor=white" alt="Descargar para Windows">
  </a>
  &nbsp;
  <a href="https://github.com/SrAxelito/autoclicker-java/releases/latest">
    <img src="https://img.shields.io/badge/Descargar%20para-macOS%20(Apple%20Silicon)-000000?style=for-the-badge&logo=apple&logoColor=white" alt="Descargar para macOS">
  </a>
  &nbsp;
  <a href="https://github.com/SrAxelito/autoclicker-java/releases/latest">
    <img src="https://img.shields.io/badge/Descargar%20para-Linux%20(x64%20X11)-FCC624?style=for-the-badge&logo=linux&logoColor=black" alt="Descargar para Linux">
  </a>
  &nbsp;
  <a href="https://github.com/SrAxelito/autoclicker-java/releases/latest">
    <img src="https://img.shields.io/badge/Descargar-Portable%20(.jar)-512BD4?style=for-the-badge&logo=java&logoColor=white" alt="Descargar Versión Portable">
  </a>
</p>

</div>

<br>

| Plataforma | Paquete de Distribución | Runtime Java | Características Principales | Descarga |
| :--- | :--- | :---: | :--- | :---: |
| **Windows (instalador)** | `AutoClicker-*-windows-instalador.exe` | **Integrado** (No requiere Java) | Se instala sin permisos de administrador, con accesos en el menú Inicio y el escritorio. Recomendado. | [Obtener](https://github.com/SrAxelito/autoclicker-java/releases/latest) |
| **Windows (zip)** | `AutoClicker-*-windows-x64.zip` | **Integrado** (No requiere Java) | La misma aplicación sin instalar: se descomprime y se abre `AutoClicker.exe`. | [Obtener](https://github.com/SrAxelito/autoclicker-java/releases/latest) |
| **macOS** | `AutoClicker-*-macos-arm64.zip` | **Integrado** (No requiere Java) | Aplicación nativa `.app` compilada para procesadores Apple Silicon (M1/M2/M3/M4). | [Obtener](https://github.com/SrAxelito/autoclicker-java/releases/latest) |
| **Linux** | `AutoClicker-*-linux-x64.tar.gz` | **Integrado** (No requiere Java) | Paquete binario portable optimizado para sesiones X11 / Xorg. | [Obtener](https://github.com/SrAxelito/autoclicker-java/releases/latest) |
| **Universal (Portable)** | `AutoClicker-*-portable.zip` | Requiere **Java 21+** | Compatible con cualquier arquitectura y SO, incluyendo Mac Intel (x86_64). | [Obtener](https://github.com/SrAxelito/autoclicker-java/releases/latest) |

<br>

### 🚀 Guía de Inicio Rápido en 3 Pasos

```mermaid
flowchart LR
    A["1. Descargar paquete"] --> B["2. Descomprimir y abrir"] --> C["3. Automatizar con atajos"]
```

1. **Paso 1: Descargar**  
   Dirígete a la sección de [Releases](https://github.com/SrAxelito/autoclicker-java/releases/latest) y descarga el archivo comprimido correspondiente a tu sistema operativo.
2. **Paso 2: Descomprimir y Abrir**  
   Extrae el archivo en el directorio de tu preferencia (Escritorio, Documentos o almacenamiento portátil) y ejecuta la aplicación directamente:
   - **Windows:** Abre el instalador `AutoClicker-*-windows-instalador.exe` y sigue los pasos (o descomprime el zip y ejecuta `AutoClicker.exe`).  
     *(Si aparece la advertencia de SmartScreen, pulsa en "Más información" → "Ejecutar de todas formas").*
   - **macOS:** Mueve `AutoClicker.app` a tu carpeta de *Aplicaciones*. La primera vez, haz clic derecho sobre la app y selecciona **Abrir**. Concede los permisos en `Configuración del Sistema → Privacidad y seguridad` en **Accesibilidad** y **Monitoreo de entrada**.
   - **Linux:** Descomprime con `tar -xzf AutoClicker-*-linux-x64.tar.gz` y ejecuta `./AutoClicker/bin/AutoClicker` dentro de una sesión de escritorio **X11** (*Ubuntu en Xorg*).
   - **Portable:** Ejecuta con doble clic sobre `AutoClicker.jar` o mediante `java -jar AutoClicker.jar` (manteniendo `jnativehook-2.2.2.jar` y `jna-5.18.1.jar` en la misma carpeta).
3. **Paso 3: Configurar Atajos y Automatizar**  
   Elige la sección en la barra de la izquierda, ajusta el intervalo o las repeticiones y utiliza los atajos globales de teclado o botones laterales de mouse para iniciar y detener las tareas sin necesidad de tener la ventana en primer plano.

---

## 🎛️ Visión General y Modos de Operación

<p align="center">
  <img src="docs/capturas/autoclicker.png" alt="Ventana de AutoClicker 2.0 con la barra lateral" width="520">
</p>

La ventana tiene una **barra lateral** con siete secciones en tres grupos y **Opciones** abajo. Se puede **plegar** para ver solo los iconos (botón arriba o <kbd>Ctrl</kbd> + <kbd>B</kbd>), y se pliega sola si la ventana es angosta. Un punto verde marca lo que está en marcha (rojo si está grabando), y se pueden tener **varias cosas en marcha a la vez**. Los atajos de cada sección responden cuando está visible o en marcha; la **parada de emergencia** (<kbd>Ctrl</kbd> + <kbd>Alt</kbd> + <kbd>S</kbd>) detiene todo desde cualquier lado.

| Sección | Para qué sirve | Atajos predeterminados |
| :--- | :--- | :---: |
| **Autoclicker** | Clics continuos (simple, doble o **mantener presionado**) donde esté el cursor o en **hasta 20 puntos fijos** en rotación. Intervalo desde 10 ms (100 clics por segundo), en ms, s o min; espera inicial, repeticiones, límite de tiempo y **monitor activo**. | <kbd>F6</kbd> Iniciar / Detener |
| **Autoteclado** | Una tecla o combinación (<kbd>Ctrl</kbd>, <kbd>Alt</kbd>, <kbd>Shift</kbd>) en tres modos: **Pulsar** repetidamente, **Mantener** apretada (caminar, cargar) o **Alternar** hasta 10 teclas (A, D, A, D…). | <kbd>F6</kbd> Iniciar / Detener |
| **Mouse** | Graba lo que haces con el mouse (movimientos, clics, rueda) y lo repite igual, a ×0.5, ×1, ×2 o ×4. Las grabaciones se pueden **editar** (quitar trozos, acortar pausas), **guardar con un clic** en tu carpeta de grabaciones y volver a **cargar desde las recientes**. | <kbd>F7</kbd> Grabar · <kbd>F8</kbd> Reproducir |
| **Teclado** | Graba teclas, modificadores sostenidos y combinaciones, y los repite. | <kbd>F9</kbd> Grabar · <kbd>F10</kbd> Reproducir |
| **Mouse + Teclado** | Graba ambos juntos para macros completas. | <kbd>F11</kbd> Grabar · <kbd>F12</kbd> Reproducir |
| **Rutinas** | Secuencias armadas a mano: clic, doble clic, mantener clic, pulsar o mantener tecla, esperar, mover el mouse a un punto o relativo y **esperar un color** en pantalla. Se guardan solas con nombre. | <kbd>F6</kbd> Iniciar / Detener |
| **Anti-AFK** | Un gesto pequeño cada cierto tiempo (mover cámara y volver, saltar, paso adelante y atrás u otra tecla) para que el juego no te saque. | <kbd>F6</kbd> Iniciar / Detener |
| **Opciones** | Tema, color de acento, animaciones, parada de emergencia, modo AFK, variación de tiempos, programar, avisos, perfiles, archivos (carpeta de grabaciones), bandeja, mini panel, sistema y ayuda. | <kbd>Ctrl</kbd> + <kbd>,</kbd> |

Con el teclado: <kbd>Ctrl</kbd> + <kbd>1</kbd>…<kbd>8</kbd> cambia de sección, <kbd>Ctrl</kbd> + <kbd>B</kbd> pliega la barra y las flechas la recorren cuando tiene el foco.

### 🎨 Temas y colores

<p align="center">
  <img src="docs/capturas/acentos.png" alt="AutoClicker con acento Lavanda, Ámbar y Plata en tema claro" width="900">
</p>

Tema **oscuro** ("Medianoche"), **claro** ("Porcelana") o el del **sistema**, y **nueve colores de acento**: Plata, Lavanda, Ámbar, Coral, Lima, Celeste hielo, Rosa, Índigo y Arena. Cada acento tiene su tono para cada tema y el texto encima siempre se lee (contraste mínimo 4.5:1, comprobado en las pruebas). La interfaz usa la fuente **Inter**, incluida, y tiene **animaciones suaves** que se pueden desactivar en Opciones.

---

## 🎮 Guía para Juegos AFK

<table>
<tr>
<td width="50%"><img src="docs/capturas/rutinas.png" alt="Sección Rutinas"></td>
<td width="50%"><img src="docs/capturas/anti-afk.png" alt="Sección Anti-AFK"></td>
</tr>
</table>

**1. Que no te saquen por inactividad.** En **Anti-AFK** elige el gesto (*Mover cámara* es el más discreto; *Saltar* sirve en casi todos) y cada cuánto (2–5 min suele bastar). Pulsa *Iniciar* y cambia al juego durante la cuenta regresiva.

**2. Que se pause cuando vuelves.** En **Opciones → Modo AFK** elige *Pausar al usar el PC*: en cuanto mueves el mouse o tocas una tecla, todo se pausa y sigue solo tras unos segundos sin tocar nada. Los clics y teclas del propio programa no cuentan.

**3. Que solo actúe en el juego (Windows).** En la misma tarjeta, *Solo con el juego al frente → elegir ventana*. Si pasas a otra ventana (el navegador, Discord), se pausa; al volver al juego, sigue. Puedes acortar el título a lo que no cambia (por ejemplo sin el nivel o los FPS).

**4. Algo más que un gesto.** En **Rutinas** arma la secuencia que necesita tu juego: por ejemplo *Mantener clic derecho 1 s → Esperar 8 s* para pescar, o *Clic → Esperar 0,5 s → Pulsar E* para farmear. Hay tres de ejemplo para empezar. Las rutinas y el Anti-AFK pueden ir a la vez.

**5. Ajustes por juego.** En **Opciones → Perfiles**, *Guardar actual…* guarda todo con el nombre del juego; *Cargar* lo trae de vuelta (el programa se reinicia solo). *Exportar…* crea un archivo `.perfil` para pasárselo a un amigo. Las **plantillas** (*Clics rápidos*, *Mantener clic*, *Farmear con tecla*, *AFK seguro*) son un buen punto de partida.

**6. Dejarlo de noche.** En **Opciones → Programar** elige a qué hora detener todo y si después **suspender o apagar el PC** (con una cuenta atrás de 60 s que puedes cancelar). En **Avisos** puedes recibir un mensaje en **Discord** cuando algo termine. Para pescar, el paso **Esperar color** de Rutinas espera a que cambie el color del corcho.

**7. Vigilar sin la ventana.** Al minimizar con algo en marcha aparece el **mini panel flotante** con el estado y *Detener*. Y si algo se descontrola, <kbd>Ctrl</kbd> + <kbd>Alt</kbd> + <kbd>S</kbd> lo para todo.

> ⚠️ Algunos juegos en línea prohíben automatizar en sus términos de uso. Revisa las reglas del juego antes de usarlo.

### ✨ Novedades de la v2.3

- **Ventana nativa** de Windows para abrir y guardar.
- **Carpeta de grabaciones** propia, **Guardar** con un clic y nombres con la fecha.
- **Recientes** al cargar y **aviso antes de sobrescribir**.

### ✨ Novedades de la v2.2

- **Diseño nuevo**: temas oscuro y claro renovados, **nueve colores de acento** y la fuente **Inter**.
- **Barra lateral plegable** y **animaciones suaves** (desactivables).
- **Opciones** ya no aplasta las tarjetas con la ventana angosta o con escalado en Windows.

### ✨ Novedades de la v2.1

- **Esperar color** en Rutinas y **variación de tiempos** opcional.
- **Programar** inicio y parada, y **suspender o apagar** el PC después.
- **Avisos** del sistema y por **Discord**.
- **Editor de grabaciones** y la tecla del atajo de parada ya no queda grabada.
- **Abrir al iniciar Windows** y **aviso de versiones nuevas**.

### ✨ Novedades de la v2.0

- **Anti-AFK** y **Rutinas**, nuevas secciones para juegos AFK.
- **Pausar al usar el PC** y **solo con el juego al frente** (Windows).
- **Varias cosas a la vez**, con su punto verde en la barra.
- **Autoteclado** con modos *Mantener* y *Alternar*.
- **Perfiles** con plantillas, exportar e importar.
- **Diseño 2.0** con barra lateral, Opciones como sección y **mini panel flotante**.
- **Instalador** para Windows, **una sola copia abierta** y **registro de errores**.

El historial completo está en **[CHANGELOG.md](CHANGELOG.md)**.

---

## 🛠️ Ejecución y Compilación Local (Scripts en un Solo Clic)

El proyecto incluye scripts autónomos diseñados para compilar, empaquetar y validar toda la suite sin necesidad de configurar entornos de compilación complejos como Maven o Gradle.

### Requisitos Previos:
- **Java Development Kit (JDK) 21** o superior instalado con `javac`, `jar` y `jpackage` accesibles en el `PATH` del sistema.

### Compilación y Empaquetado:

```bash
# En Windows (o doble clic sobre el archivo):
construir.bat [version]       # Ejemplo: construir.bat 1.11.0

# En macOS y Linux:
chmod +x construir.sh
./construir.sh [version]      # Ejemplo: ./construir.sh 1.11.0
```

> **Versión:** si no se indica, los scripts usan la del archivo `VERSION` de la raíz (es el único lugar donde hay que cambiarla).

> **Publicar una versión:** basta con subir el número en `VERSION` y llevar ese cambio a `main` con un Pull Request. Al llegar a `main`, GitHub Actions ve que la etiqueta `vX.Y.Z` todavía no existe, la crea, compila en Windows, macOS y Linux y publica el Release con los ejecutables y las notas de los PRs. También se puede publicar subiendo a mano una etiqueta `vX.Y.Z`.

> **Resultado:** Los artefactos generados se sitúan en el directorio `dist/` (comprimidos listos para distribución) y en `build/salida/` (aplicación desempaquetada para validación inmediata).

### Ejecución de Pruebas Automatizadas:

```bash
# En Windows (o doble clic sobre el archivo):
probar.bat

# En macOS y Linux:
chmod +x probar.sh
./probar.sh
```

> Los scripts compilan con `-Xlint:all -Werror`: cualquier advertencia nueva de `javac` hace fallar las pruebas (y la integración continua).

> El script descarga de forma transparente y bajo demanda la consola independiente de **JUnit 5** (`junit-platform-console-standalone`) en `lib/pruebas/`, ejecuta la suite completa en modo *headless* y muestra el árbol de resultados con codificación visual en la terminal.

---

<details>
<summary>🔬 <b>Fundamentos Técnicos y Mecánica de Entrada</b></summary>
<br>

### 1. Simulación a Bajo Nivel con `java.awt.Robot`
La generación sintética de eventos de usuario en `AutoClicker Java` se implementa a través de la API `java.awt.Robot`, interactuando directamente con las capas nativas de entrada del sistema anfitrión:
- **Windows (Win32 Subsystem):** Las llamadas a `mousePress`, `mouseRelease`, `keyPress` y `keyRelease` delegan en la capa C++ del AWT de Java, emitiendo mensajes de bajo nivel `WM_LBUTTONDOWN`, `WM_LBUTTONUP`, `WM_KEYDOWN` y `WM_KEYUP` o inyectando paquetes sintéticos a través de `SendInput` hacia la cola global de hardware.
- **macOS (Quartz Event Services / Cocoa):** Los eventos se canalizan al subsistema de ventanas mediante llamadas nativas de CoreGraphics (`CGEventCreateMouseEvent`, `CGEventPost`), interactuando con el Window Server.
- **Linux (X11 / XTest Extension):** En entornos gráficos X11, la simulación invoca la extensión `XTest` (`XTestFakeButtonEvent`, `XTestFakeKeyEvent`).  
  *Nota sobre Wayland:* Por diseño arquitectónico y aislamiento de seguridad, Wayland no permite que aplicaciones de espacio de usuario capturen o inyecten eventos globales en ventanas ajenas sin privilegios de compositor. Por ello, se requiere una sesión X11 (Xorg).

### 2. Estabilidad y Prevención de Congelamientos (Message Pump Saturation)
En aplicaciones de alta demanda gráfica y videojuegos (DirectX, Vulkan, OpenGL), el procesamiento de entrada depende de un bucle de despacho de mensajes (`GetMessage` / `PeekMessage` en Win32).
- **El problema de las ráfagas a <10ms:** Si un autoclicker emite secuencias de presión y liberación con 0 o 1 milisegundo de diferencia, la cola de eventos del sistema operativo se satura antes de que el motor de renderizado complete su frame. Esto provoca acumulación de buffers, pérdida de eventos o el congelamiento total de la entrada del usuario (*input lock*).
- **Protección de doble capa:**
  1. `INTERVALO_MINIMO_MS = 10 ms` (y `20 ms` con doble clic): Previene que la configuración solicite frecuencias nocivas para el message pump (hasta 100 clics por segundo).
  2. Presión mínima de `5 ms` garantizada: Todo clic físico ejecuta un `robot.mousePress()`, entra en una pausa mínima de al menos 5 ms y luego en un bloque `finally` ejecuta `robot.mouseRelease()`. Esto asegura que el sistema operativo registre con nitidez tanto el flanco de bajada como el flanco de subida del evento sin perder pulsaciones.
- **Planificación por instantes sin espera activa:**  
  A diferencia de esquemas con espera activa que consumen el 100% de un núcleo del procesador, el programa espera durmiendo (`Thread.sleep`) hasta cada instante programado, sin ocupar un núcleo. La regularidad y el promedio exacto del intervalo se mantienen porque cada iteración se planifica calculando el siguiente instante objetivo con `System.nanoTime()`. Si un ciclo excede el tiempo previsto por retrasos del sistema operativo, se descarta la deuda acumulada para evitar ráfagas compensatorias descontroladas.

### 3. Captura Nativa Global No Bloqueante
La interceptación de periféricos en segundo plano se gestiona con `JNativeHook 2.2.2`, que instala ganchos globales a nivel de sistema operativo (`WH_KEYBOARD_LL` y `WH_MOUSE_LL` en Win32, `CGEventTap` en macOS).
- **Despacho desacoplado (`DespachoConHora`):** `AtajoService` implementa un despachador personalizado (`AbstractExecutorService`). Cuando se produce un evento en el hilo del hook nativo, se obtiene de inmediato la marca de tiempo en nanosegundos con `reloj.getAsLong()` y se delega la ejecución al Event Dispatch Thread (EDT) de Swing mediante `SwingUtilities.invokeLater`.
- **Beneficio:** Se preserva la fidelidad temporal de la captura sin importar la carga gráfica de la interfaz, previniendo condiciones de carrera y manteniendo la seguridad de hilos en Swing.

### 4. Persistencia Desacoplada y Aislamiento de Entorno
- **Preferencias de usuario:** Se gestionan a través de `java.util.prefs.Preferences` en un nodo dedicado de la aplicación, traduciéndose de forma transparente al Registro de Windows (`HKCU\Software\JavaSoft\Prefs\autoclicker`) y a archivos XML/plist en Linux y macOS.
- **Aislamiento de la biblioteca nativa JNI:** Al arrancar, `prepararCarpetaNativa()` detecta la plataforma y configura la extracción de las librerías dinámicas (`.dll`, `.dylib`, `.so`) en directorios con permisos de escritura garantizados para el usuario:
  - Windows: `%LOCALAPPDATA%\AutoClicker\nativo`
  - macOS: `~/Library/Application Support/AutoClicker/nativo`
  - Linux: `~/.local/share/autoclicker/nativo` o `$XDG_DATA_HOME`  
  Esto garantiza que la aplicación funcione a la perfección incluso cuando el binario principal se instale en directorios de solo lectura como `C:\Program Files` o `/opt`.
- **Repositorio de grabaciones en JSON (`GrabacionRepository`):** Motor de serialización declarativa en formato UTF-8 puro que valida tipos, timestamps relativos, coordenadas y códigos de tecla sin requerir dependencias externas pesadas.

</details>

---

<details>
<summary>🏛️ <b>Arquitectura de Software y Código Fuente</b></summary>
<br>

El diseño del software aplica una separación estricta de responsabilidades entre el modelo de datos de dominio, los servicios de automatización en segundo plano, la capa de persistencia y los componentes gráficos de presentación.

```
src/autoclicker/
├── Main.java                                # Punto de entrada: arma preferencias, servicios y ventana
├── InstanciaUnica.java                      # Una sola copia abierta (candado + puerto local)
├── RegistroErrores.java                     # Registro en archivo e informe para soporte
├── Reinicio.java                            # Cierra y vuelve a abrir el programa (al cargar un perfil)
├── modelo/                                  # Records inmutables y objetos de valor
│   ├── Atajo.java · BotonMouse.java · Posicion.java · Velocidad.java
│   ├── ConfiguracionClics.java              # Parámetros del autoclicker (puntos fijos, mantener, límite)
│   ├── ConfiguracionTecleo.java             # Parámetros del autoteclado (modos Pulsar, Mantener, Alternar)
│   ├── EventoMacro.java · Grabacion.java · TipoGrabacion.java
│   ├── EdicionGrabacion.java                # Quitar trozos, acortar pausas… (siempre equilibrada)
│   ├── Horario.java                         # Hora programada para iniciar o detener
│   ├── Paso.java                            # Pasos de una rutina (interfaz sellada)
│   └── Rutina.java                          # Secuencia de pasos con nombre y repeticiones
├── persistencia/
│   ├── CarpetaDatos.java                    # Carpeta de datos del usuario según el sistema
│   ├── PreferenciasRepository.java          # Ajustes vía java.util.prefs (y exportar/reemplazar para perfiles)
│   ├── GrabacionRepository.java             # Grabaciones en JSON
│   ├── UltimaGrabacionRepository.java       # La última grabación de cada pestaña
│   ├── ArchivosGrabacion.java               # Carpeta, nombres sugeridos y grabaciones recientes
│   ├── RutinaRepository.java                # Rutinas en archivos .rutina
│   └── PerfilRepository.java                # Perfiles en archivos .perfil
├── servicio/                                # Motores en segundo plano (sin Swing)
│   ├── ClickerService.java · TecleadorService.java · RutinaService.java
│   ├── GrabadoraService.java · ReproductorService.java
│   ├── AtajoService.java                    # Ganchos globales (JNativeHook) y atajos
│   ├── Controles.java · ControlesRobot.java # Acciones de mouse y teclado (Robot o simuladas en pruebas)
│   ├── Teclas.java · ConversorTeclas.java   # Presionar y soltar combinaciones; códigos nativos → Java
│   ├── FiltroMonitor.java · CondicionPausa.java
│   ├── VigilanteUsuario.java · ActividadPropia.java   # Pausar al usar el PC (sin contar lo propio)
│   ├── VentanaJuego.java · VentanasSistema.java       # Solo con el juego al frente (JNA, Windows)
│   ├── Variacion.java                       # Variación aleatoria opcional de los tiempos
│   ├── Energia.java · Discord.java          # Suspender/apagar; avisos por webhook
│   ├── Actualizaciones.java · InicioConSistema.java
│   └── Espera.java · Cronometro.java · UbicacionCursor*.java
└── ui/
    ├── VentanaPrincipal.java                # Barra lateral, cabecera y secciones
    ├── Secciones.java                       # Icono, grupo y descripción de cada sección
    ├── PanelAutoclicker.java · PanelAutoteclado.java · PanelMacro.java
    ├── PanelRutinas.java · PanelAntiAfk.java · PanelOpciones.java
    ├── MiniPanel.java                       # Recuadro flotante al minimizar
    ├── GestorPerfiles.java · PlantillasPerfiles.java · PlantillasRutinas.java
    ├── Programador.java · CuentaRegresiva.java · Avisos.java · AjustesSistema.java
    ├── EditorGrabacion.java                 # Editor de grabaciones
    ├── Archivos.java                        # Ventanas nativas de abrir/guardar y carpetas
    ├── AjustesAfk.java · AtajoConfigurable.java · IconoBandeja.java
    ├── tema/                                # Temas claro/oscuro, Acento (9 colores) y fuente Inter
    └── componentes/                         # BarraLateral, Animacion, Nota, SelectorAcento, BotonModerno…
```

### Principios de Diseño Implementados:
- **Desacoplamiento Estricto UI/Servicios:** Los servicios (`ClickerService`, `TecleadorService`, `RutinaService`, `GrabadoraService`, `ReproductorService`) no contienen ninguna dependencia hacia paquetes de `javax.swing`. La comunicación hacia la interfaz se realiza exclusivamente mediante listeners desacoplados (`EstadoListener`, `EntradaListener`).
- **Inmutabilidad y Thread-Safety:** Se aprovechan los `record` de Java 21 (`ConfiguracionClics`, `EventoMacro`, `Atajo`) para asegurar estados predecibles que pueden compartirse con total seguridad entre los hilos de trabajo y el EDT de Swing.
- **Limpieza de Recursos y Teclas Atrapadas:** El método `equilibrar()` en la grabadora y los bloques de finalización en el reproductor garantizan que si una macro o sesión de clics se detiene prematuramente, cualquier tecla o botón presionado sea liberado de inmediato en el sistema.

</details>

---

<details>
<summary>🧪 <b>Suite de Pruebas Automatizadas</b></summary>
<br>

El proyecto cuenta con una exhaustiva suite de pruebas unitarias y de integración construida sobre **JUnit 5**, que valida el comportamiento matemático de tiempos, la integridad de serialización y la robustez ante entradas anómalas.

### Resumen de pruebas por paquete:

| Paquete | Clases Probadas | Tests Activos | Foco de las Pruebas |
| :--- | :--- | :---: | :--- |
| `autoclicker` | `InstanciaUnica`, `RegistroErrores`, `Reinicio` | 6 | Una sola copia abierta, informe para soporte y comando de reinicio. |
| `autoclicker.modelo` | `Atajo`, `ConfiguracionClics`, `ConfiguracionTecleo`, `EdicionGrabacion`, `Horario`, `Rutina`… | 64 | Inmutabilidad, intervalos seguros (≥10 ms, ≥20 ms con doble clic), modos del autoteclado y descripción de los pasos. |
| `autoclicker.persistencia` | `PreferenciasRepository`, `GrabacionRepository`, `ArchivosGrabacion`, `RutinaRepository`, `PerfilRepository` | 76 | JSON de grabaciones, rutinas y perfiles de ida y vuelta, archivos dañados y ajustes que no viajan. |
| `autoclicker.servicio` | `AtajoService`, `ClickerService`, `RutinaService`, `Variacion`, `Discord`, `Actualizaciones`, pausas AFK… | 121 | Sesiones completas con controles simulados, teclas nunca atrapadas, pausas al usar el PC y con el juego al frente. |
| `autoclicker.ui` | `BarraLateral`, `LayoutPila`, diseño angosto, `Acento` (contraste), `Animacion`, `Programador`… | 58 | Navegación con teclado, disposición, plantillas válidas y textos. |
| **Total Suite** | **Proyecto Completo** | **325 tests** | **Validación integral sin fallos ni regresiones.** |

### Aislamiento Absoluto de Pruebas:
- **Ejecución Headless (`-Djava.awt.headless=true`):** Las pruebas no instancian ventanas visibles en la pantalla ni toman el control del cursor físico del desarrollador, lo que permite ejecutarlas de forma segura y desatendida en cualquier entorno de Integración Continua (GitHub Actions).
- **Inyección de Dependencias para Pruebas:**
  - `ClickerService`, `TecleadorService` y `RutinaService` aceptan `Controles` simulados que anotan cada acción.
  - `ClickerService` y `TecleadorService` aceptan una `UbicacionCursor` simulada.
  - `AtajoService` admite proveedores de reloj personalizados (`LongSupplier reloj`) para emular el paso del tiempo en nanosegundos sin retardos artificiales.
  - `PreferenciasRepository` se apoya en `PreferenciasEnMemoria` para aislar los tests de lectura/escritura en el Registro del sistema anfitrión.

</details>

---

## 📜 Licenciamiento y Terceros

Este proyecto se publica y distribuye de forma abierta bajo los términos de la **[Licencia MIT](LICENSE)**.

### Componentes de Terceros y Cumplimiento LGPL:
- **[JNativeHook 2.2.2](https://github.com/kwhat/jnativehook):** Proporciona la infraestructura de ganchos globales de teclado y mouse. Se distribuye bajo los términos de la **GNU Lesser General Public License v3.0 (LGPL-3.0)**.
- **[Inter 4.1](https://github.com/rsms/inter):** Tipografía de la interfaz, bajo la **SIL Open Font License 1.1** (recortada a caracteres latinos, dentro de `AutoClicker.jar`).
- **[JNA 5.18.1](https://github.com/java-native-access/jna):** Permite saber qué ventana está al frente en Windows. Tiene doble licencia (Apache 2.0 o LGPL-2.1); AutoClicker la usa bajo la **Apache License 2.0**.
- **Modularidad y Derecho de Reemplazo:** En estricto cumplimiento con la licencia LGPL, la librería se distribuye como un artefacto binario independiente y desacoplado (`jnativehook-2.2.2.jar`) sin alteración alguna de su código fuente original. El usuario tiene total libertad de sustituir esta biblioteca por cualquier otra versión compatible.
- Para consultar el texto íntegro de las licencias de terceros y la guía detallada paso a paso para reemplazar la librería, revisa el documento **[`licencias/TERCEROS.md`](licencias/TERCEROS.md)**.

<div align="center">
  <sub>Desarrollado con pasión para la comunidad de código abierto · AutoClicker Java</sub>
</div>