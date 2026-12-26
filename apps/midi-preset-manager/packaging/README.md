# Midi Preset Manager installers

MPM ships installers for Windows and macOS, all built with `jpackage` from the JDK 25:

| Platform | Script | Output |
|----------|--------|--------|
| Windows  | `windows/mpm-setup.cmd [version]` | `target/installer/MidiPresetManager-<version>.exe` |
| macOS    | `macos/mpm-dmg.sh [version]` | `target/installer/MidiPresetManager-<version>.dmg` and `target/installer/MidiPresetManager.app` |

The Windows setup is built with Inno Setup (`packaging/windows/setup/mpm.iss`) around an application
image produced by jpackage:

1. `jpackage --type app-image` creates `MidiPresetManager.exe`, `app\` (the JAR, the seed device
   library and the readme) and the embedded runtime;
2. `ISCC` compiles `mpm.iss` with LZMA2 solid compression: standard wizard, Start menu and desktop
   shortcuts, `.mpm` file association, setup and uninstaller icons, and the installed version shown in
   *Apps & features*;
3. the application image is deleted, only `MidiPresetManager-<version>.exe` is kept.

A stable `AppId` upgrades the installed version in place, including the same version: the setup asks
*"already installed, reinstall?"* instead of doing nothing. jpackage's own Windows installer is not
used.

The default version is `1.0.0`. An installer must be built on its own platform: `jpackage` embeds a
runtime image for the host OS and architecture, and the Windows setup needs Inno Setup.

`release.yml` therefore builds three installers and names them by platform: the Windows setup
(`midi-preset-manager-installer-windows-x64`), the macOS DMG for Apple silicon
(`midi-preset-manager-installer-macos-arm64`, built on `macos-latest`) and the macOS DMG for Intel
(`midi-preset-manager-installer-macos-intel`, built on `macos-15-intel` because a cross-built runtime
is not possible). All three are legs of the same `workshop` job, one per platform, and take the
version of the POM, the `SNAPSHOT` suffix removed. The number of the workflow run is injected as the
build number (`-Dcustom.build.number`), so the About box of two builds of the same version stays
tellable apart.

## Prerequisites

- **JDK 25 with `jpackage`**, referenced by `JAVA_HOME` or `MPM_JAVA_HOME`. The `jpackage` of a
  GraalVM JDK works. The application does not need a JDK on the target machine, the runtime is
  embedded in the installation.
- **Windows only**: [Inno Setup](https://jrsoftware.org/isdl.php) 6 or 7. `mpm-setup.cmd` finds
  `ISCC.exe` in `%LOCALAPPDATA%\Programs`, in `Program Files` or on the `PATH`.
- **macOS only**: Xcode command line tools are not required for an unsigned build.

## What the installers write

The installers keep the program files and the user files apart. The program folder is read-only, as
any other application of the OS, and every file MPM writes lands in the per-user data folder.

### Windows

```
C:\Program Files\MidiPresetManager\        program files, read-only
    MidiPresetManager.exe
    app\mpm-win.jar
    app\devices-library\                   seed of the device library
    app\readme.txt
    runtime\                               embedded Java 25 runtime
```

```
%LOCALAPPDATA%\MidiPresetManager\          user data, writable
    mpm-config.mpm                         project configuration
    mpm-settings.yml                       global settings: total recall, modulation matrices, remote access
    favorite-patches.yml                   favorite patches
    devices-library\                       device definitions and the patches of the user
    logs\
        MidiPresetManager.log              log of the last run
        sonobus-server.log                 SonoBus log when MPM runs the server
        sonobus-client.log                 SonoBus log when MPM runs the client
    networking\
        sonobus-mpm-server.sonobus         generated SonoBus setup for the server
        sonobus-mpm-client.sonobus         generated SonoBus setup for the client
```

The installer creates a Start menu entry and a desktop shortcut. It installs for all users, so
Windows asks for the administrator password once. From the application, *File > Open settings folder*
and *File > Open device library folder* open these two folders in the file manager.

### macOS

```
/Applications/MidiPresetManager.app/Contents/
    MacOS/MidiPresetManager                launcher
    app/mpm-osx-arm.jar  (or mpm-osx-intel.jar)
    app/devices-library/                   seed of the device library
    app/readme.txt
    runtime/                               embedded Java 25 runtime
```

```
~/Library/Application Support/MidiPresetManager/    user data, writable
    mpm-config.mpm
    mpm-settings.yml
    favorite-patches.yml
    devices-library/
    logs/
        MidiPresetManager.log
        sonobus-server.log
        sonobus-client.log
    networking/
        sonobus-mpm-server.sonobus
        sonobus-mpm-client.sonobus
```

## Device library: seed and writable copy

The device library is not used where it is installed. On each start MPM compares the seed library of
the program folder with the copy in the data folder and copies the **missing** files:

- the first start creates `devices-library` in the data folder from the seed;
- an application upgrade brings the new device definitions without touching the existing ones;
- the files owned by the end user are never copied from the seed: `*-user.yml`, `*-user.yaml` and
  `*.syx` (custom banks and patches saved from the device);
- an existing file is never overridden, so an edited definition survives the upgrades.

So the application writes the custom banks (`<device>/<mode>/<bank>/*.syx`), the user overrides
(`<device>-user.yml`) and the favorites in the data folder, where it always has the permission.

## Overrides

| Setting | System property | Environment variable | Effect |
|---------|-----------------|----------------------|--------|
| Data folder | `-Dmpm-data-folder=...` | `MPM_DATA_FOLDER` | Moves favorites, project, log and the default device library in one folder |
| Device library | — | `MDL_FOLDER` | Points to another device library, read **and** written |
| Project file | `-Dmpm-config=...` | — | Uses another project file instead of `<data folder>/mpm-config.mpm` |

Examples:

```bash
# Install next to the data of a test bench
MidiPresetManager.exe -Dmpm-data-folder=D:\tests\mpm

# Share a device library between MPM and the command line tools
set MDL_FOLDER=\\nas\synths\devices-library
```

The `app\MidiPresetManager.cfg` file of the installation accepts the same `-D` options in its
`[JavaOptions]` section, but it is a program file: use the environment variables for a per-user
override.

## Why a data folder

`ConfigHelper` and the previous launches stored everything next to the JAR. It works in the IDE and
in the portable archive, but not in `C:\Program Files` or in `/Applications`, which are read-only for
a standard user: the favorites, the project and the custom patches could not be saved.

The installers therefore start the JVM with `-Dmpm-packaged=true`. `MpmFolders` then resolves the data
folder to the per-user folder of the OS:

| OS | Data folder |
|----|-------------|
| Windows | `%LOCALAPPDATA%\MidiPresetManager` |
| macOS | `~/Library/Application Support/MidiPresetManager` |
| Linux | `$XDG_DATA_HOME/MidiPresetManager` (default `~/.local/share/MidiPresetManager`) |

Without that property, the folders stay next to the running classes or JAR, which is exactly the
behaviour the IDE run configuration and the portable archive expect.

## IntelliJ IDEA

Nothing changes. The run configuration `MidiPresetManagerApplication` still:

- works in `apps/midi-preset-manager` (`$ProjectFileDir$/apps/midi-preset-manager`),
- uses `MDL_FOLDER=../../devices-library`, the library of the repository,
- reads and writes `favorite-patches.yml` and `logs/MidiPresetManager.log` in the module folder,
- reads the project from `config/mpm-config.mpm` (`-Dmpm-config=config/mpm-config.mpm`).

No installer property is set, so `MpmFolders.getDataFolder()` returns the module folder.

## Project files and the `.mpm` association

A project (selected ports, devices and one patch per device) is a YAML file. The installers register
the `.mpm` extension, so a double click on `blue-train.mpm` starts MPM with that project and restores
the devices of the song:

```
D:\Songs\Blue Train\blue-train.mpm
```

- The launcher passes the file as its first argument; `MidiPresetManagerApplication` uses it as
  `-Dmpm-config`, so the device library and the settings folder are unchanged.
- Project files use the `.mpm` extension only; `.yml` is **not** associated because Windows and macOS
  associate a file by its extension, and `.yml` would hijack every YAML file of the user.
- The association is declared in `packaging/associations/mpm.properties` and passed to `jpackage`
  with `--file-associations` for macOS (`CFBundleDocumentTypes`) and by the `[Registry]` section of
  the Inno Setup script on Windows.
- The application does not forward a project to an already running instance: opening a second project
  while MPM runs starts a second process, which opens the MIDI ports again. Close the application
  first.

## Upgrade and uninstall

- **Upgrade**: the setup declares a stable `AppId`, so a newer version reinstalls over the installed
  one, no uninstall needed. `mpm-setup.cmd` without an argument uses the major and minor of the POM and
  the next build number from `packaging/windows/build-number.txt`: 1.0.1, 1.0.2, and so on. Pass an
  explicit version for a release (`mpm-setup.cmd 1.1.0`); the counter file is git-ignored.
- **Same version**: the setup detects the installed version and asks whether to reinstall it; Inno
  Setup then reinstalls in place. The data folder is kept.
- The data folder is not part of the installers and is left untouched; the new device definitions are
  added on the next start.
- **Uninstall**: the program files and the shortcuts are removed, the data folder is kept. Delete
  `%LOCALAPPDATA%\MidiPresetManager` or `~/Library/Application Support/MidiPresetManager` to remove
  the favorites, the project and the patches of the user.

## Build examples

```bat
rem Windows, JDK 25 and Inno Setup installed
set JAVA_HOME=D:\Java\graalvm-jdk-25
apps\midi-preset-manager\packaging\windows\mpm-setup.cmd 1.0.0
```

```bash
# macOS, build the JAR of the host architecture first if it is missing
export JAVA_HOME=/Library/Java/JavaVirtualMachines/graalvm-jdk-25/Contents/Home
bash apps/midi-preset-manager/packaging/macos/mpm-dmg.sh 1.0.0
```

Both scripts build the JAR with Maven when it is missing (`-Posx-arm` or `-Posx-intel` on macOS).

The macOS application is not signed and not notarized: Gatekeeper blocks the first launch of a
downloaded DMG. Right-click the application, choose *Open*, or run
`xattr -dr com.apple.quarantine /Applications/MidiPresetManager.app`.

## Icons

The application icon is an orbital network around a five-pin MIDI socket, above a keyboard, on a tile
that reuses the radial gradient of the application window (black at the bottom right to the theme
colour `#005678` at the edge), with an amber gradient (`#ffd27a` to `#f0a23c` to `#d9772a`) for the
network and the keyboard outline.

| File | Role |
|------|------|
| `icons/orbital-midi-2.svg` | the only source, drawn on a 512 grid |
| `icons/MidiPresetManager-1024.png` | master bitmap, cropped to the tile |
| `windows/MidiPresetManager.ico` | 10 entries, 16 to 256 pixels, all in 32-bit BMP, accepted by every tool |
| `macos/MidiPresetManager.icns` | the ten representations `icp4`, `icp5`, `ic11`, `ic12`, `ic07`, `ic13`, `ic08`, `ic14`, `ic09`, `ic10`, artwork inset in Apple's 824/1024 grid |
| `src/main/resources/icons/*.png` | 64, 128 and 256 pixels, the window and task bar icon of the JavaFX application |

`jpackage` receives the platform file with `--icon` (the scripts add it when the file exists). Windows
Explorer and Finder pick the representation matching the zoom level, which is why both containers hold
several sizes: a single 256 pixel image scaled down loses the antennae and the notes.

Rasterisation of the master bitmap and of the ICO, from `orbital-midi-2.svg`:

```bash
# Render at 4x, crop the tile with a small margin so the border is not clipped, then downscale
magick -background none orbital-midi-2.svg -resize 2048x2048 \
       -crop 1888x1888+80+80 +repage -resize 1024x1024 MidiPresetManager-1024.png

# One image per size: Windows Explorer picks the one matching the zoom level
for N in 16 20 24 32 40 48 64 96 128 256; do
    magick -background none MidiPresetManager-1024.png -resize ${N}x${N} size-$N.png
done
magick size-16.png size-20.png size-24.png size-32.png size-40.png size-48.png \
       size-64.png size-96.png size-128.png size-256.png MidiPresetManager.ico
```

The ICNS container is written directly, chunk by chunk (`icns` header, then one PNG chunk per type),
because `png2icns` is not available on Windows.

## Splash screen

The application shows a splash screen while Spring and the device library load. It is displayed by
the JVM launcher itself (`-splash:`), before the Java `main` and therefore before JavaFX and Spring:
the first pixels appear in about 200 ms instead of 8 seconds.

| File | Role |
|------|------|
| `splash/splash.png` | 640x340 card, transparent margins, soft drop shadow at the bottom right |
| `splash/splash@150pct.png` | the 150 % variant, picked by the JVM on a scaled display |
| `splash/splash@2x.png` | the 200 % variant |
| `splash/logo.png` | the artwork of `icons/orbital-midi-2.svg` without its tile: no badge, no border on the splash card |
| `splash/generate-splash.py` | regenerates the three PNG files with Pillow and numpy (development only) |

The installers pass `-splash:$APPDIR/splash.png` (the launcher variable is expanded by
`jpackage`), and the portable archives ship the three files next to the JAR, where `mpm.cmd` and
`mpm.sh` pick them up. `StageReadyListener` closes the splash right after `stage.show()`. Spring Boot
is started with `.headless(false)`: it marks AWT headless by default, which would make
`SplashScreen.getSplashScreen()` throw and leave the splash on screen forever.

`logo.png` is also copied to `src/main/resources/icons/MidiPresetManager-logo.png`: the About box
(*Help > About MIDI Preset Manager...*) reuses the same logo, card and shadow, and shows the
installed version, the project page and the Java/JavaFX runtime.

The PNG has an alpha channel, so the drop shadow is painted in the image: the splash window is
undecorated and the operating system adds no shadow of its own. The JVM picks `splash@150pct.png`
or `splash@2x.png` from the file name on a HiDPI screen, so always pass `splash.png` to `-splash:`.

Regenerate the splash after a change to the logo:

```bash
# The logo without the tile: remove the first <rect .../> of the SVG and set
# viewBox="96 80 328 340", then render it at 4x with ImageMagick (RSVG delegate).
python apps/midi-preset-manager/packaging/splash/generate-splash.py
```

The IDE run and a plain `java -jar` have no splash; only the installers and the portable archives
pass `-splash:`. The application accepts `-Dmpm.startup.exit=<milliseconds>`: it closes itself that
long after the window is shown, which makes an automated smoke test of an installation possible.
