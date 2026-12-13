@echo off
@rem ---------------------------------------------------------------------------------------------------
@rem Build the Windows installer of Midi Preset Manager with jpackage.
@rem
@rem Prerequisites:
@rem   - a JDK 25 with jpackage, referenced by JAVA_HOME (or MPM_JAVA_HOME)
@rem   - WiX Toolset v3 installed (3.14 tested): jpackage finds candle.exe and light.exe in the registry
@rem
@rem Usage:   mpm-msi.cmd [version]
@rem Output:  target\installer\MidiPresetManager-<version>.msi
@rem
@rem The MSI installs the application for all users in %ProgramFiles%\MidiPresetManager, so the program
@rem folder stays read-only and the writable files live in %LOCALAPPDATA%\MidiPresetManager.
@rem The device library shipped in target is copied in the MSI and becomes the seed of that writable
@rem library: %LOCALAPPDATA%\MidiPresetManager\devices-library.
@rem ---------------------------------------------------------------------------------------------------
setlocal

set "APP_NAME=MidiPresetManager"
set "APP_VERSION=%~1"
if not defined APP_VERSION set "APP_VERSION=1.0.0"
set "APP_VENDOR=hypercube"
@rem Keep this UUID forever: the MSI uses it to upgrade an installed version instead of installing
@rem a second copy side by side.
set "UPGRADE_UUID=8E9C4A16-5C2B-4F80-9F6E-2C0B7A5D41E3"
set "MAIN_JAR=mpm-win.jar"
@rem The classes of the Spring Boot archive are nested in BOOT-INF, its own launcher is mandatory.
set "MAIN_CLASS=org.springframework.boot.loader.launch.JarLauncher"
@rem The runtime of the application: all of Java SE plus the modules used by Spring Boot, JavaFX and
@rem the MIDI stack.
set "RUNTIME_MODULES=java.se,jdk.unsupported,jdk.crypto.ec,jdk.crypto.cryptoki,jdk.charsets,jdk.net,jdk.naming.dns,jdk.zipfs,jdk.localedata,jdk.management,jdk.xml.dom"

set "MODULE_DIR=%~dp0..\.."
for %%I in ("%MODULE_DIR%") do set "MODULE_DIR=%%~fI"
for %%I in ("%MODULE_DIR%\..\..") do set "REPO_DIR=%%~fI"
set "DEST=%MODULE_DIR%\target\installer"
set "STAGE=%DEST%\input"
@rem Register ".mpm" as an MPM project: the launcher then receives the file as its first argument,
@rem which loads that project and restores the devices of the song.
set "FILE_ASSOCIATION=%MODULE_DIR%\packaging\associations\mpm.properties"

@rem --- 1. Locate the JDK ------------------------------------------------------------------
if defined MPM_JAVA_HOME set "JAVA_HOME=%MPM_JAVA_HOME%"
if not defined JAVA_HOME (
    echo ERROR: JAVA_HOME is not set. Install a JDK 25 with jpackage and set JAVA_HOME.
    exit /b 1
)
set "JPACKAGE=%JAVA_HOME%\bin\jpackage.exe"
if not exist "%JPACKAGE%" (
    echo ERROR: jpackage not found in %JAVA_HOME%\bin
    exit /b 1
)

@rem --- 2. Build the JAR when it is missing --------------------------------------------------
if not exist "%MODULE_DIR%\target\%MAIN_JAR%" (
    echo Building %MAIN_JAR%...
    call "%REPO_DIR%\mvnw.cmd" -B -ntp -f "%REPO_DIR%\pom.xml" -pl apps/midi-preset-manager -am -DskipTests package
    if errorlevel 1 exit /b 1
)

@rem --- 3. Stage the files copied to the app folder of the installation ---------------------
if exist "%STAGE%" rmdir /s /q "%STAGE%"
mkdir "%STAGE%"
copy /y "%MODULE_DIR%\target\%MAIN_JAR%" "%STAGE%" >nul
copy /y "%MODULE_DIR%\doc\readme.txt" "%STAGE%" >nul
@rem The library of the repository is the seed of the user library: its patches and its -user.yml
@rem files are the ones of the end user, they are never shipped.
robocopy "%REPO_DIR%\devices-library" "%STAGE%\devices-library" /E /XF *-user.yml *-user.yaml *.syx /NFL /NDL /NJH /NJS /NP >nul
if errorlevel 8 (
    echo ERROR: unable to copy the device library to %STAGE%
    exit /b 1
)

set "ICON_OPTION="
if exist "%~dp0MidiPresetManager.ico" set "ICON_OPTION=--icon %~dp0MidiPresetManager.ico"

@rem --- 4. Build the MSI -------------------------------------------------------------------
"%JPACKAGE%" ^
    --type msi ^
    --name %APP_NAME% ^
    --app-version %APP_VERSION% ^
    --vendor "%APP_VENDOR%" ^
    --description "MIDI Preset Manager" ^
    --dest "%DEST%" ^
    --input "%STAGE%" ^
    --main-jar %MAIN_JAR% ^
    --main-class %MAIN_CLASS% ^
    %ICON_OPTION% ^
    --file-associations "%FILE_ASSOCIATION%" ^
    --java-options "-Dmpm-packaged=true" ^
    --java-options "-Dfile.encoding=UTF-8" ^
    --java-options "--enable-native-access=ALL-UNNAMED" ^
    --add-modules %RUNTIME_MODULES% ^
    --win-menu ^
    --win-shortcut ^
    --win-upgrade-uuid %UPGRADE_UUID%
if errorlevel 1 (
    echo ERROR: jpackage failed.
    exit /b 1
)

echo.
echo Installer written to %DEST%\%APP_NAME%-%APP_VERSION%.msi
endlocal
