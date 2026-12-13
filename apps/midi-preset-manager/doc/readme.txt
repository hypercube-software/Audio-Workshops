MIDI Preset Manager (MPM)
=========================

JavaFX application to browse, test and manage the presets of hardware synthesizers.

Starting the application
------------------------
Installed with the MSI (Windows) or the DMG (macOS):
    Start menu > MidiPresetManager
    /Applications/MidiPresetManager.app

Portable archive:
    mpm.cmd                       Windows, needs a JDK 25 (JAVA_HOME or java on the PATH)
    mpm.sh                        macOS, needs a JDK 25 (JAVA_HOME or java on the PATH)

Where MPM stores its files
--------------------------
The installed application never writes in its program folder:

    Windows   %LOCALAPPDATA%\MidiPresetManager
    macOS     ~/Library/Application Support/MidiPresetManager

    devices-library\           device definitions, custom banks and the SysEx patches of the user
    favorite-patches.yaml      favorites, with their score
    mpm-config.yml             project configuration (selected ports, devices and patches)
    MidiPresetManager.log      log of the last run

The device library is initialized from the one shipped with the application: the missing files are
copied on each start, the existing files are never overridden, and the files the user owns
(*-user.yml and *.syx) are never copied. An upgrade of the application therefore adds the new device
definitions and keeps every patch, bank and port setting.

The menu "File > Open settings folder" and "File > Open device library folder" open these folders in
the file manager of the system. The second one opens MDL_FOLDER when this variable is defined.

In the portable archive, the folders stay next to the JAR.

Settings
--------
    MPM_DATA_FOLDER=/some/folder      moves favorites, project, log and the default library
    MDL_FOLDER=/some/devices-library  uses another device library, read and written
    -Dmpm-config=other.yml            uses another project file

Projects: one per song
----------------------
A project (ports, devices and the patches of each device) is a plain YAML file. Keep one next to
each song:

    D:\Songs\Blue Train\blue-train.mpm
    D:\Songs\So What\so-what.mpm

Name it with the .mpm extension: the installer registers that extension, so a double click on the
file starts MPM with that project and restores every device of the song ("total recall").

The historical name "mpm-config.yml" is still supported: open it with "File > Open existing
project...", drop it on MidiPresetManager.exe, or pass it on the command line. It is not associated
with MPM because .yml is the extension of every YAML file of the system.

Close a running MPM before opening another project: a second instance would take the MIDI ports
again.

Connecting a synthesizer
------------------------
1. Open the menu "Midi > Devices ports..." and select the input and output port of the device.
2. The choice is stored in the device library, in the <device>-user.yml file.
3. Use "Devices > Reload Midi Device Library..." after a change of the definitions.

Documentation: see the Audio-Workshops repository.
