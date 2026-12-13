# Midi Preset Manager installers

MPM ships two installers, both built with `jpackage` from the JDK 25:

| Platform | Script | Output |
|----------|--------|--------|
| Windows  | `windows/mpm-msi.cmd [version]` | `target/installer/MidiPresetManager-<version>.msi` |
| macOS    | `macos/mpm-dmg.sh [version]` | `target/installer/MidiPresetManager-<version>.dmg` and `target/installer/MidiPresetManager.app` |

The default version is `1.0.0`. An installer must be built on its own platform: `jpackage` embeds a
runtime image for the host OS and architecture, and the MSI bundler needs WiX on Windows.

## Prerequisites

- **JDK 25 with `jpackage`**, referenced by `JAVA_HOME` or `MPM_JAVA_HOME`. The `jpackage` of a
  GraalVM JDK works. The application does not need a JDK on the target machine, the runtime is
  embedded in the installation.
- **Windows only**: [WiX Toolset v3](https://github.com/wixtoolset/wix3/releases) (3.14 tested).
  `jpackage` finds `candle.exe` and `light.exe` in the registry, `%WIX%\bin` or the `PATH`. WiX v4
  and v5 are **not** supported by `jpackage`.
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
    devices-library\                       device definitions and the patches of the user
    favorite-patches.yaml                  favorite patches
    mpm-config.yml                         project configuration
    MidiPresetManager.log                  log of the last run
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
    devices-library\
    favorite-patches.yaml
    mpm-config.yml
    MidiPresetManager.log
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
| Project file | `-Dmpm-config=...` | — | Uses another project file instead of `<data folder>/mpm-config.yml` |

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
- reads and writes `favorite-patches.yaml` and `MidiPresetManager.log` in the module folder,
- reads the project from `config/mpm-config.yml` (`-Dmpm-config=config/mpm-config.yml`).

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
- `mpm-config.yml` remains a valid project when it is given explicitly (menu, drag and drop, command
  line). It is **not** associated: Windows and macOS associate a file by its extension, so `.yml`
  would hijack every YAML file of the user.
- The association is declared in `packaging/associations/mpm.properties` and passed to `jpackage`
  with `--file-associations` (MSI registry entries on Windows, `CFBundleDocumentTypes` on macOS).
- The application does not forward a project to an already running instance: opening a second project
  while MPM runs starts a second process, which opens the MIDI ports again. Close the application
  first.

## Upgrade and uninstall

- **Upgrade**: the MSI has a fixed upgrade UUID, so a newer version replaces the installed one. The
  data folder is not part of the MSI and is left untouched; the new device definitions are added on
  the next start.
- **Uninstall**: the program files and the shortcuts are removed, the data folder is kept. Delete
  `%LOCALAPPDATA%\MidiPresetManager` or `~/Library/Application Support/MidiPresetManager` to remove
  the favorites, the project and the patches of the user.

## Build examples

```bat
rem Windows, JDK 25 and WiX 3.14 installed
set JAVA_HOME=D:\Java\graalvm-jdk-25
apps\midi-preset-manager\packaging\windows\mpm-msi.cmd 1.0.0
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

The application icon is a glossy ladybug on a green leaf, with two beamed pairs of eighth notes above
its head, on the teal gradient of the JavaFX theme.

| File | Role |
|------|------|
| `icons/MidiPresetManager.svg` | source, drawn on a 1024 grid |
| `icons/MidiPresetManager-small.svg` | simplified source for the 16 to 32 pixel representations |
| `icons/MidiPresetManager-1024.png` | master bitmap |
| `windows/MidiPresetManager.ico` | 10 entries: 16, 20, 24 and 32 from the simplified source, 40 to 256 from the detailed one, all in 32-bit BMP (WiX does not accept PNG entries) |
| `macos/MidiPresetManager.icns` | the ten representations `icp4`, `icp5`, `ic11`, `ic12`, `ic07`, `ic13`, `ic08`, `ic14`, `ic09`, `ic10`, artwork inset in Apple's 824/1024 grid |
| `src/main/resources/icons/*.png` | 64, 128 and 256 pixels, the window and task bar icon of the JavaFX application |

`jpackage` receives the platform file with `--icon` (the scripts add it when the file exists). Windows
Explorer and Finder pick the representation matching the zoom level, which is why both containers hold
several sizes: a single 256 pixel image scaled down loses the antennae and the notes.

Rasterisation, from the two SVGs:

```bash
# ICO: 16 to 32 pixels from the simplified drawing, 40 to 256 from the detailed one
magick -background none MidiPresetManager-small.svg -resize 16x16   small-16.png
magick -background none MidiPresetManager-small.svg -resize 20x20   small-20.png
magick -background none MidiPresetManager-small.svg -resize 24x24   small-24.png
magick -background none MidiPresetManager-small.svg -resize 32x32   small-32.png
magick -background none MidiPresetManager.svg       -resize 40x40   detail-40.png
magick -background none MidiPresetManager.svg       -resize 48x48   detail-48.png
magick -background none MidiPresetManager.svg       -resize 64x64   detail-64.png
magick -background none MidiPresetManager.svg       -resize 96x96   detail-96.png
magick -background none MidiPresetManager.svg       -resize 128x128 detail-128.png
magick -background none MidiPresetManager.svg       -resize 256x256 detail-256.png
magick small-16.png small-20.png small-24.png small-32.png detail-40.png detail-48.png \
       detail-64.png detail-96.png detail-128.png detail-256.png MidiPresetManager.ico
```

The ICNS container is written directly, chunk by chunk (`icns` header, then one PNG chunk per type),
because `png2icns` is not available on Windows.
