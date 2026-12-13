@echo off
cd /d "%~dp0"
setlocal

if not defined JAVA_HOME (
    echo ERROR: JAVA_HOME is not set. Install JDK 25 and set JAVA_HOME.
    exit /b 1
)

set "VSWHERE=%ProgramFiles(x86)%\Microsoft Visual Studio\Installer\vswhere.exe"
if not exist "%VSWHERE%" (
    echo ERROR: vswhere.exe not found. Install Visual Studio with the C++ workload.
    exit /b 1
)

set "VSWHERE_TMP=%TEMP%\vswhere-%RANDOM%.txt"

"%VSWHERE%" -latest -products * -property installationPath > "%VSWHERE_TMP%"
set "VSINSTALL="
set /p VSINSTALL=<"%VSWHERE_TMP%"
del "%VSWHERE_TMP%" >nul 2>nul
if not defined VSINSTALL (
    echo ERROR: Visual Studio installation not found.
    exit /b 1
)

set "VCVARS="
"%VSWHERE%" -latest -products * -find "VC\Auxiliary\Build\vcvars64.bat" > "%VSWHERE_TMP%"
set /p VCVARS=<"%VSWHERE_TMP%"
del "%VSWHERE_TMP%" >nul 2>nul
if not defined VCVARS set "VCVARS=%VSINSTALL%\VC\Auxiliary\Build\vcvars64.bat"

set "VSDEVCMD=%VSINSTALL%\Common7\Tools\VsDevCmd.bat"
if exist "%VCVARS%" (
    call "%VCVARS%"
) else (
    if not exist "%VSDEVCMD%" (
        echo ERROR: no Visual Studio developer command script found.
        echo Install the "Desktop development with C++" workload.
        exit /b 1
    )
    echo vcvars64.bat not found, falling back to VsDevCmd.bat
    call "%VSDEVCMD%" -arch=x64 -host_arch=x64
)

where cl >nul 2>nul
if errorlevel 1 (
    echo ERROR: cl.exe not found after the Visual Studio environment setup.
    echo Install the "Desktop development with C++" workload and the Windows SDK.
    exit /b 1
)
if not defined WindowsSdkDir (
    echo ERROR: Windows SDK not found.
    echo Install the Windows SDK with the "Desktop development with C++" workload.
    exit /b 1
)

..\..\mvnw clean install -Pnative native:compile -DskipTests
