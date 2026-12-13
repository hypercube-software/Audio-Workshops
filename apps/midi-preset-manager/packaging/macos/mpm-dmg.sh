#!/bin/bash
# ---------------------------------------------------------------------------------------------------
# Build the macOS installer of Midi Preset Manager with jpackage.
#
# Prerequisites:
#   - a JDK 25 with jpackage, referenced by JAVA_HOME (or MPM_JAVA_HOME)
#   - run on macOS: jpackage produces a native image for the host architecture only
#
# Usage:   mpm-dmg.sh [version]
# Output:  target/installer/MidiPresetManager-<version>.dmg
#          target/installer/MidiPresetManager.app     (same application, not packaged in a DMG)
#
# The DMG installs "Midi Preset Manager.app" in /Applications. The device library shipped in target
# becomes the seed of the writable library in ~/Library/Application Support/MidiPresetManager/
# devices-library.
# ---------------------------------------------------------------------------------------------------
set -euo pipefail

APP_NAME="MidiPresetManager"
APP_DISPLAY_NAME="Midi Preset Manager"
APP_VERSION="${1:-1.0.0}"
APP_VENDOR="hypercube"
# Keep this identifier forever: it is the identity of the application for macOS and for the updates.
BUNDLE_IDENTIFIER="com.hypercube.mpm"
# The classes of the Spring Boot archive are nested in BOOT-INF, its own launcher is mandatory.
MAIN_CLASS="org.springframework.boot.loader.launch.JarLauncher"
# The runtime of the application: all of Java SE plus the modules used by Spring Boot, JavaFX and
# the MIDI stack.
RUNTIME_MODULES="java.se,jdk.unsupported,jdk.crypto.ec,jdk.crypto.cryptoki,jdk.charsets,jdk.net,jdk.naming.dns,jdk.zipfs,jdk.localedata,jdk.management,jdk.xml.dom"

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
MODULE_DIR="$(cd "${SCRIPT_DIR}/../.." && pwd)"
REPO_DIR="$(cd "${MODULE_DIR}/../.." && pwd)"
DEST="${MODULE_DIR}/target/installer"
STAGE="${DEST}/input"
# Register ".mpm" as an MPM project: the launcher then receives the file as its first argument, which
# loads that project and restores the devices of the song.
FILE_ASSOCIATION="${MODULE_DIR}/packaging/associations/mpm.properties"

# --- 1. The JAR matching the host architecture --------------------------------------------
case "$(uname -m)" in
    arm64|aarch64) MAIN_JAR="mpm-osx-arm.jar" ;;
    *)             MAIN_JAR="mpm-osx-intel.jar" ;;
esac

# --- 2. Locate the JDK --------------------------------------------------------------------
if [ -n "${MPM_JAVA_HOME:-}" ]; then
    export JAVA_HOME="${MPM_JAVA_HOME}"
fi
if [ -z "${JAVA_HOME:-}" ]; then
    echo "ERROR: JAVA_HOME is not set. Install a JDK 25 with jpackage and set JAVA_HOME." >&2
    exit 1
fi
JPACKAGE="${JAVA_HOME}/bin/jpackage"
if [ ! -x "${JPACKAGE}" ]; then
    echo "ERROR: jpackage not found in ${JAVA_HOME}/bin" >&2
    exit 1
fi

# --- 3. Build the JAR when it is missing ---------------------------------------------------
if [ ! -f "${MODULE_DIR}/target/${MAIN_JAR}" ]; then
    case "${MAIN_JAR}" in
        mpm-osx-arm.jar) PROFILE="osx-arm" ;;
        *)               PROFILE="osx-intel" ;;
    esac
    echo "Building ${MAIN_JAR} (-P${PROFILE})..."
    bash "${REPO_DIR}/mvnw" -B -ntp -P"${PROFILE}" -pl apps/midi-preset-manager -am -DskipTests package
fi

# --- 4. Stage the files copied to the app folder of the installation ----------------------
rm -rf "${STAGE}"
mkdir -p "${STAGE}"
cp "${MODULE_DIR}/target/${MAIN_JAR}" "${STAGE}/"
cp "${MODULE_DIR}/doc/readme.txt" "${STAGE}/"
# The JVM launcher shows the splash before the application starts: it lives next to the JAR.
# The @150pct and @2x variants are picked by the JVM on a scaled display.
cp "${MODULE_DIR}/packaging/splash/splash.png" "${STAGE}/"
cp "${MODULE_DIR}/packaging/splash/splash@150pct.png" "${STAGE}/"
cp "${MODULE_DIR}/packaging/splash/splash@2x.png" "${STAGE}/"
# The library of the repository is the seed of the user library: its patches and its -user.yml
# files are the ones of the end user, they are never shipped.
rsync -a \
    --exclude '*-user.yml' --exclude '*-user.yaml' --exclude '*.syx' \
    "${REPO_DIR}/devices-library/" "${STAGE}/devices-library/"

ICON_OPTIONS=()
if [ -f "${SCRIPT_DIR}/${APP_NAME}.icns" ]; then
    ICON_OPTIONS=(--icon "${SCRIPT_DIR}/${APP_NAME}.icns")
fi

# --- 5. Build the DMG and the application image -------------------------------------------
COMMON_OPTIONS=(
    --name "${APP_NAME}"
    --app-version "${APP_VERSION}"
    --vendor "${APP_VENDOR}"
    --description "MIDI Preset Manager"
    --dest "${DEST}"
    --input "${STAGE}"
    --main-jar "${MAIN_JAR}"
    --main-class "${MAIN_CLASS}"
    --file-associations "${FILE_ASSOCIATION}"
    --java-options "-Dmpm-packaged=true"
    --java-options "-Dfile.encoding=UTF-8"
    --java-options "--enable-native-access=ALL-UNNAMED"
    --java-options '-splash:$APPDIR/splash.png'
    --add-modules "${RUNTIME_MODULES}"
    --mac-package-name "${APP_DISPLAY_NAME}"
    --mac-package-identifier "${BUNDLE_IDENTIFIER}"
)
if [ ${#ICON_OPTIONS[@]} -gt 0 ]; then
    COMMON_OPTIONS+=("${ICON_OPTIONS[@]}")
fi

"${JPACKAGE}" --type dmg "${COMMON_OPTIONS[@]}"

# The application image is the same bundle without the DMG wrapper, useful for a local test
rm -rf "${DEST:?}/${APP_NAME}.app"
"${JPACKAGE}" --type app-image "${COMMON_OPTIONS[@]}"

echo
echo "Installers written to ${DEST}:"
echo "  ${APP_NAME}-${APP_VERSION}.dmg"
echo "  ${APP_NAME}.app"
