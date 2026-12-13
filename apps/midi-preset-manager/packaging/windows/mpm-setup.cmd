@echo off
@rem ---------------------------------------------------------------------------------------------------
@rem Build the Windows setup of Midi Preset Manager.
@rem
@rem Prerequisites:
@rem   - a JDK 25 with jpackage, referenced by JAVA_HOME (or MPM_JAVA_HOME)
@rem   - Inno Setup 6 or 7 (ISCC.exe), in Program Files, in %LOCALAPPDATA%\Programs or on the PATH
@rem
@rem Usage:   mpm-setup.cmd [version]
@rem Output:  target\installer\MidiPresetManager-<version>.exe
@rem
@rem Steps:
@rem   1. jpackage builds an application image (exe + app\ + embedded runtime), without any installer;
@rem   2. Inno Setup compiles setup\mpm.iss around that image: LZMA2 solid archive, standard wizard,
@rem      shortcuts, .mpm file association, setup and uninstaller icons;
@rem   3. the application image is removed, only the setup is kept.
@rem
@rem Without an explicit version the script uses the major and minor of the POM and the next build
@rem number (1.0.1, 1.0.2, ...), so the setup version always grows and can be told apart.
@rem ---------------------------------------------------------------------------------------------------
setlocal

set "APP_NAME=MidiPresetManager"
set "APP_VENDOR=hypercube"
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
set "IMAGE_DIR=%DEST%\app"
@rem Each build gets a version of its own, so two setups are never confused on a machine.
set "COUNTER_FILE=%MODULE_DIR%\packaging\windows\build-number.txt"
set "APP_VERSION=%~1"
if not defined APP_VERSION call :nextVersion
if errorlevel 1 exit /b 1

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
@rem The JVM launcher shows the splash before the application starts: it lives next to the JAR.
@rem The @150pct and @2x variants are picked by the JVM on a scaled display.
copy /y "%~dp0..\splash\splash.png" "%STAGE%" >nul
copy /y "%~dp0..\splash\splash@150pct.png" "%STAGE%" >nul
copy /y "%~dp0..\splash\splash@2x.png" "%STAGE%" >nul
@rem The library of the repository is the seed of the user library: its patches and its -user.yml
@rem files are the ones of the end user, they are never shipped.
robocopy "%REPO_DIR%\devices-library" "%STAGE%\devices-library" /E /XF *-user.yml *-user.yaml *.syx /NFL /NDL /NJH /NJS /NP >nul
if errorlevel 8 (
    echo ERROR: unable to copy the device library to %STAGE%
    exit /b 1
)

set "ICON_OPTION="
if exist "%~dp0MidiPresetManager.ico" set "ICON_OPTION=--icon %~dp0MidiPresetManager.ico"

@rem --- 4. Application image ---------------------------------------------------------------
if exist "%IMAGE_DIR%" rmdir /s /q "%IMAGE_DIR%"
mkdir "%IMAGE_DIR%"
echo Building the application image...
"%JPACKAGE%" ^
    --type app-image ^
    --name %APP_NAME% ^
    --app-version %APP_VERSION% ^
    --vendor "%APP_VENDOR%" ^
    --description "MIDI Preset Manager" ^
    --dest "%IMAGE_DIR%" ^
    --input "%STAGE%" ^
    --main-jar %MAIN_JAR% ^
    --main-class %MAIN_CLASS% ^
    %ICON_OPTION% ^
    --java-options "-Dmpm-packaged=true" ^
    --java-options "-Dfile.encoding=UTF-8" ^
    --java-options "--enable-native-access=ALL-UNNAMED" ^
    --java-options "-splash:$APPDIR\splash.png" ^
    --add-modules %RUNTIME_MODULES%
if errorlevel 1 (
    echo ERROR: jpackage failed to build the application image.
    exit /b 1
)
set "APP_IMAGE=%IMAGE_DIR%\%APP_NAME%"
if not exist "%APP_IMAGE%\%APP_NAME%.exe" (
    echo ERROR: unexpected application image: %APP_IMAGE%
    exit /b 1
)

@rem --- 5. Setup ----------------------------------------------------------------------------
call :findISCC
if errorlevel 1 exit /b 1
echo Building the setup with Inno Setup...
"%ISCC%" /Qp ^
    /DAppVersion=%APP_VERSION% ^
    /DAppImage="%APP_IMAGE%" ^
    /DOutputDir="%DEST%" ^
    /DSetupIcon="%~dp0MidiPresetManager.ico" ^
    "%~dp0setup\mpm.iss"
if errorlevel 1 (
    echo ERROR: Inno Setup failed on setup\mpm.iss
    exit /b 1
)

if exist "%IMAGE_DIR%" rmdir /s /q "%IMAGE_DIR%"
if exist "%STAGE%" rmdir /s /q "%STAGE%"

echo.
echo Setup written to %DEST%:
echo   %APP_NAME%-%APP_VERSION%.exe
echo.
endlocal
exit /b 0

:findISCC
@rem Inno Setup can be installed for all users or for the current user, and in a 32-bit or 64-bit
@rem edition: look in the usual folders, then in the PATH.
set "ISCC="
for %%D in (
    "%LOCALAPPDATA%\Programs\Inno Setup 7"
    "%LOCALAPPDATA%\Programs\Inno Setup 6"
    "%ProgramFiles%\Inno Setup 7"
    "%ProgramFiles(x86)%\Inno Setup 7"
    "%ProgramFiles%\Inno Setup 6"
    "%ProgramFiles(x86)%\Inno Setup 6"
) do if not defined ISCC if exist "%%~D\ISCC.exe" set "ISCC=%%~D\ISCC.exe"
if not defined ISCC for /f "delims=" %%F in ('where ISCC.exe 2^>nul') do if not defined ISCC set "ISCC=%%F"
if not defined ISCC (
    echo ERROR: Inno Setup not found. Install Inno Setup 6 or 7 and set it on the PATH if needed.
    exit /b 1
)
exit /b 0

:nextVersion
@rem <major>.<minor> from the POM, then the next build number stored next to this script.
set "POM_VERSION="
for /f "tokens=3 delims=<>" %%v in ('findstr /r /c:"<version>[0-9]" "%MODULE_DIR%\pom.xml"') do if not defined POM_VERSION set "POM_VERSION=%%v"
if not defined POM_VERSION (
    echo ERROR: unable to read the version of %MODULE_DIR%\pom.xml
    exit /b 1
)
for /f "tokens=1,2 delims=.-" %%a in ("%POM_VERSION%") do set "VERSION_BASE=%%a.%%b"
set "COUNTER=0"
if exist "%COUNTER_FILE%" set /p COUNTER=<"%COUNTER_FILE%"
set /a COUNTER=COUNTER+1
> "%COUNTER_FILE%" echo %COUNTER%
set "APP_VERSION=%VERSION_BASE%.%COUNTER%"
exit /b 0
