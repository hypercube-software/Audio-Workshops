@echo off
@rem ---------------------------------------------------------------------------------------------------
@rem This script is designed to be run anywhere, it will look for the jar in the script folder.
@rem Set JAVA_HOME to a JDK 24 installation, or put java on the PATH.
@rem ---------------------------------------------------------------------------------------------------
setlocal
if defined JAVA_HOME (
    set "JAVA=%JAVA_HOME%\bin\java.exe"
) else (
    set "JAVA=java"
)
@rem Debug options, uncomment to enable remote debugging
@rem set "DEBUG=-agentlib:jdwp=transport=dt_socket,server=y,suspend=n,address=*:10092"
@rem The splash is shown by the JVM before the application starts, when the portable archive
@rem ships it next to the JAR.
set "SPLASH_OPTION="
if exist "%~dp0splash.png" set "SPLASH_OPTION=-splash:%~dp0splash.png"
"%JAVA%" %DEBUG% %SPLASH_OPTION% --enable-native-access=ALL-UNNAMED -jar "%~dp0mpm-win.jar" %*
endlocal
