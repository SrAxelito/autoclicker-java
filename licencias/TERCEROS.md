# Software de terceros

AutoClicker se publica bajo la licencia MIT (archivo `LICENSE`). Además usa
el software de terceros que se detalla aquí, cada uno bajo su propia licencia.

## JNativeHook 2.2.2

- **Qué hace:** permite escuchar el teclado y el mouse aunque la ventana de
  AutoClicker no esté activa. Se usa para los atajos globales y la grabación.
- **Copyright:** (C) 2006-2021 Alexander Barker.
- **Licencia:** GNU Lesser General Public License, versión 3 (LGPL-3.0). La
  LGPL son permisos adicionales sobre la GNU General Public License, versión
  3, así que se incluyen los dos textos: `LGPL-3.0.md` y `GPL-3.0.md`, en
  esta misma carpeta.
- **Código fuente de esta versión:** <https://github.com/kwhat/jnativehook/tree/2.2.2>
- **Modificaciones:** ninguna. Se distribuye el archivo original,
  `jnativehook-2.2.2.jar`, separado del código de AutoClicker.

### Cómo usar otra versión de JNativeHook

La licencia te da derecho a reemplazar la librería por una versión modificada
o más reciente que sea compatible. Como va en un archivo aparte, basta con
cambiar ese archivo por el tuyo conservando el nombre `jnativehook-2.2.2.jar`:

| Dónde usas AutoClicker | Carpeta donde está el archivo |
|---|---|
| Paquete de Windows | `AutoClicker\app\` |
| Paquete de macOS | `AutoClicker.app/Contents/app/` |
| Paquete de Linux | `AutoClicker/lib/app/` |
| Versión portable | la carpeta donde descomprimiste el `.zip` |

También puedes cambiar `lib/jnativehook-2.2.2.jar` en el código fuente y
volver a compilar con `construir.bat` o `construir.sh`.

## Entorno de Java (OpenJDK)

Los paquetes para Windows, macOS y Linux incluyen un entorno de ejecución de
Java creado con `jlink` a partir de OpenJDK, para que no haga falta instalar
Java. OpenJDK se distribuye bajo la GNU General Public License, versión 2,
con la excepción "Classpath". Sus avisos legales completos están en la
carpeta `legal` del entorno de Java incluido en cada paquete. La versión
portable no incluye Java.

## JUnit 5 (solo para desarrollo)

Las pruebas usan JUnit 5, bajo la Eclipse Public License 2.0. No forma parte
de AutoClicker ni se distribuye con él: `probar.bat` y `probar.sh` lo
descargan al ejecutar las pruebas.
## JNA (Java Native Access) 5.18.1

- **Qué hace:** permite leer qué ventana está al frente en Windows, para la
  opción "Solo con la ventana del juego al frente".
- **Copyright:** (c) 2007-2025 Timothy Wall y los colaboradores de JNA.
- **Licencia:** doble licencia, a elegir: Apache License 2.0 o GNU LGPL 2.1
  o posterior. AutoClicker la usa bajo la **Apache License 2.0**, cuyo texto
  está en `Apache-2.0.txt`, en esta misma carpeta.
- **Código fuente de esta versión:** <https://github.com/java-native-access/jna/tree/5.18.1>
- **Modificaciones:** ninguna. Se distribuye el archivo original como
  `jna-5.18.1.jar`, separado del código de AutoClicker.

## Inter 4.1 (fuente)

- **Qué hace:** es la tipografía de la interfaz, igual en Windows, macOS y Linux.
- **Copyright:** (c) 2016 The Inter Project Authors (<https://github.com/rsms/inter>).
- **Licencia:** SIL Open Font License 1.1, cuyo texto está en `OFL-1.1-Inter.txt`,
  en esta misma carpeta.
- **Modificaciones:** se usan los estilos Regular y SemiBold recortados a los
  caracteres latinos (para que pesen unos 60 KB cada uno), sin otros cambios.
  Van dentro de `AutoClicker.jar`, en `autoclicker/ui/tema/fuentes/`.
