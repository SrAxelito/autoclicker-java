@echo off
setlocal
rem Uso: construir.bat [version]      Ejemplo: construir.bat 1.11.0
rem Sin version se usa la del archivo VERSION.

rem Trabaja siempre desde la carpeta de este archivo, se ejecute desde donde se ejecute.
cd /d "%~dp0"

set VERSION=%~1
if "%VERSION%"=="" set /p VERSION=<VERSION
set JNH=jnativehook-2.2.2.jar
set JNA=jna-5.18.1.jar
set NOMBRE=AutoClicker-%VERSION%

echo Limpiando versiones anteriores...
if exist build rmdir /s /q build
if exist dist rmdir /s /q dist
mkdir build\clases build\app build\portable dist

echo Compilando...
javac --release 21 -encoding UTF-8 -cp "lib\%JNH%;lib\%JNA%" -d build\clases -sourcepath src src\autoclicker\Main.java || goto error

rem JNativeHook (LGPL) va como archivo aparte, sin mezclarlo con el codigo de
rem AutoClicker, para que cualquiera pueda reemplazarlo. Class-Path le dice a
rem Java que lo busque junto a AutoClicker.jar.
echo Armando AutoClicker.jar...
> build\MANIFEST.MF echo Main-Class: autoclicker.Main
>> build\MANIFEST.MF echo Class-Path: %JNH% %JNA%
>> build\MANIFEST.MF echo Implementation-Version: %VERSION%
rem La fuente Inter (licencia OFL) va dentro del jar, junto al codigo del tema
xcopy /i /q recursos\fuentes\*.ttf build\clases\autoclicker\ui\tema\fuentes\ >nul || goto error
jar cfm build\app\AutoClicker.jar build\MANIFEST.MF -C build\clases . || goto error
copy /y lib\%JNH% build\app\ >nul || goto error
copy /y lib\%JNA% build\app\ >nul || goto error
copy /y LICENSE build\app\ >nul || goto error
xcopy /e /i /q licencias build\app\licencias >nul || goto error

echo Armando la version portable...
xcopy /e /i /q build\app build\portable\%NOMBRE%-portable >nul || goto error
jar cMf dist\%NOMBRE%-portable.zip -C build\portable %NOMBRE%-portable || goto error

echo Generando la aplicacion para Windows (incluye Java)...
jpackage --type app-image --input build\app --main-jar AutoClicker.jar --main-class autoclicker.Main ^
    --name AutoClicker --app-version %VERSION% --vendor "AutoClicker Java" ^
    --description "Autoclicker y grabador de acciones" --icon recursos\icono.ico ^
    --add-modules "java.desktop,java.prefs,java.logging,java.net.http,jdk.localedata,jdk.unsupported" ^
    --java-options "-XX:+UseSerialGC -Xmx128m" ^
    --jlink-options "--strip-debug --no-man-pages --no-header-files --strip-native-commands --include-locales=en,es" ^
    --dest build\salida || goto error

rem Instalador .exe: necesita WiX Toolset 3 (candle y light en el PATH). Si no
rem esta, se salta: el zip de arriba sigue sirviendo sin instalar nada.
where candle >nul 2>nul
if errorlevel 1 (
    echo WiX Toolset no esta instalado: se omite el instalador .exe
) else (
    echo Generando el instalador...
    jpackage --type exe --app-image build\salida\AutoClicker ^
        --name AutoClicker --app-version %VERSION% --vendor "AutoClicker Java" ^
        --description "Autoclicker y grabador de acciones" --license-file LICENSE ^
        --win-per-user-install --win-dir-chooser --win-menu --win-menu-group AutoClicker --win-shortcut ^
        --win-upgrade-uuid 6f4c3e2a-8b1d-4f7e-9a3c-2d5b7e1f0a64 ^
        --dest build\instalador || goto error
    copy /y build\instalador\AutoClicker-%VERSION%.exe dist\%NOMBRE%-windows-instalador.exe >nul || goto error
)

echo Comprimiendo...
powershell -NoProfile -Command "Compress-Archive -Path 'build\salida\AutoClicker' -DestinationPath 'dist\%NOMBRE%-windows-x64.zip' -Force" || goto error

echo.
echo Listo. En la carpeta dist:
echo   %NOMBRE%-windows-instalador.exe   (si estaba WiX: instala con acceso en el menu Inicio)
echo   %NOMBRE%-windows-x64.zip   (descomprimir y abrir AutoClicker.exe, no necesita Java)
echo   %NOMBRE%-portable.zip      (descomprimir y abrir AutoClicker.jar; necesita Java 21 o superior)
echo Para probar sin comprimir: build\salida\AutoClicker\AutoClicker.exe
if not defined CI pause
exit /b 0

:error
echo.
echo Hubo un error, revisa el mensaje de arriba.
if not defined CI pause
exit /b 1