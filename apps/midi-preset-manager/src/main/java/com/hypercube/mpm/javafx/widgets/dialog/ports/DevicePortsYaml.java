package com.hypercube.mpm.javafx.widgets.dialog.ports;

import com.hypercube.mpm.config.DeviceControllersYaml;
import com.hypercube.mpm.config.MpmYaml;
import com.hypercube.mpm.javafx.error.ApplicationError;
import com.hypercube.workshop.midiworkshop.api.ports.remote.client.NetworkMidiOutPort;
import com.hypercube.workshop.midiworkshop.api.sysex.library.device.MidiDeviceDefinition;
import lombok.experimental.UtilityClass;
import lombok.extern.slf4j.Slf4j;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

/**
 * Write the user overrides of a device definition in its {@code -user.yml} file.
 * <p>The file is updated line by line so the comments and the settings not managed by the ports
 * dialog are preserved.</p>
 */
@UtilityClass
@Slf4j
public class DevicePortsYaml {
    public static final String INPUT_MIDI_DEVICE_YAML_DEFINITION = "inputMidiDevice:";
    public static final String OUTPUT_MIDI_DEVICE_YAML_DEFINITION = "outputMidiDevice:";
    public static final String DAW_MIDI_DEVICE_YAML_DEFINITION = "dawMidiDevice:";
    public static final String REMOTE_PASSWORD_YAML_DEFINITION = "remotePassword:";
    public static final String BRAND_YAML_DEFINITION = "brand:";
    public static final String DEVICE_NAME_YAML_DEFINITION = "deviceName:";

    public void save(MidiDeviceDefinition device) {
        save(device, null);
    }

    public void save(MidiDeviceDefinition device, File libraryFolder) {
        File userFile = DeviceControllersYaml.userFileFor(device);
        if (!userFile.exists()) {
            writeNewFile(device, userFile);
        } else {
            updateExistingFile(device, userFile);
        }
        relocateUserOnlyDeviceToBrandFolder(device, libraryFolder);
    }

    /**
     * A device defined only by its {@code -user.yml} file (created from a raw MIDI input port)
     * has no factory folder yet: once its brand is known, move its file into the matching brand
     * sub-folder of the device library. A user override of a factory device stays next to its
     * factory file.
     */
    private void relocateUserOnlyDeviceToBrandFolder(MidiDeviceDefinition device, File libraryFolder) {
        File definitionFile = device.getDefinitionFile();
        if (definitionFile == null || !DeviceControllersYaml.isUserOnlyDevice(device)) {
            return;
        }
        String brand = device.getBrand();
        if (brand == null || brand.isBlank()) {
            return;
        }
        File root = libraryFolder != null ? libraryFolder : definitionFile.getParentFile();
        if (root == null) {
            return;
        }
        String folderName = sanitizeFolderName(brand);
        if (folderName.isEmpty()) {
            return;
        }
        File brandFolder = findExistingFolderIgnoreCase(root, folderName);
        if (brandFolder == null) {
            brandFolder = new File(root, folderName);
        }
        File targetFile = new File(brandFolder, definitionFile.getName());
        if (definitionFile.toPath()
                .normalize()
                .equals(targetFile.toPath()
                        .normalize())) {
            return;
        }
        File oldParent = definitionFile.getParentFile();
        try {
            Files.createDirectories(brandFolder.toPath());
            Files.move(definitionFile.toPath(), targetFile.toPath(), StandardCopyOption.REPLACE_EXISTING);
            device.setDefinitionFile(targetFile);
        } catch (IOException e) {
            throw new ApplicationError(e);
        }
        deleteOldFolderIfEmpty(oldParent, root);
    }

    /**
     * Remove the folder left behind by a moved file, but only when it is a descendant of the
     * library root and contains absolutely nothing (no file and no sub-folder).
     */
    private void deleteOldFolderIfEmpty(File oldParent, File libraryRoot) {
        if (oldParent == null || libraryRoot == null) {
            return;
        }
        Path oldParentPath = oldParent.toPath()
                .normalize();
        Path rootPath = libraryRoot.toPath()
                .normalize();
        if (oldParentPath.equals(rootPath) || !oldParentPath.startsWith(rootPath) || !Files.isDirectory(oldParentPath)) {
            return;
        }
        try (Stream<Path> entries = Files.list(oldParentPath)) {
            if (entries.findAny()
                    .isEmpty()) {
                Files.deleteIfExists(oldParentPath);
                log.info("Deleted empty brand folder '{}'", oldParentPath);
            }
        } catch (IOException e) {
            log.warn("Unable to delete empty brand folder '{}'", oldParentPath, e);
        }
    }

    public boolean brandFolderExists(File libraryFolder, String brand) {
        if (libraryFolder == null || brand == null || brand.isBlank()) {
            return true;
        }
        String folderName = sanitizeFolderName(brand);
        return folderName.isEmpty() || findExistingFolderIgnoreCase(libraryFolder, folderName) != null;
    }

    public String sanitizeFolderName(String brand) {
        return brand.trim()
                .replaceAll("[<>:\"/\\\\|?*\\p{Cntrl}]", "_")
                .replaceAll("\\s+", " ");
    }

    private File findExistingFolderIgnoreCase(File root, String folderName) {
        File[] children = root.listFiles(File::isDirectory);
        if (children == null) {
            return null;
        }
        for (File child : children) {
            if (child.getName()
                    .equalsIgnoreCase(folderName)) {
                return child;
            }
        }
        return null;
    }

    private void writeNewFile(MidiDeviceDefinition device, File userFile) {
        List<String> lines = new ArrayList<>();
        lines.add(MpmYaml.quotedScalar("deviceName", device.getDeviceName()));
        addIfPresent(lines, brandLine(device));
        addCommentedLine(lines, "# MIDI port used to receive messages from the device", inputMidiDeviceLine(device));
        addCommentedLine(lines, "# MIDI port used to send messages to the device", outputMidiDeviceLine(device));
        addCommentedLine(lines, "# Password sent to the remote server when a network endpoint is configured", remotePasswordLine(device));
        addCommentedLine(lines, "# Virtual MIDI port used to convert back 8 bit CC from DAW to 16 CC to the device", dawMidiDeviceLine(device));
        MpmYaml.writeLines(userFile, lines);
    }

    private void addIfPresent(List<String> lines, String line) {
        if (line != null) {
            lines.add(line);
        }
    }

    private void addCommentedLine(List<String> lines, String comment, String line) {
        if (line == null) {
            return;
        }
        lines.add("#");
        lines.add(comment);
        lines.add("#");
        lines.add(line);
    }

    private void updateExistingFile(MidiDeviceDefinition device, File userFile) {
        List<String> lines = MpmYaml.readLines(userFile);
        boolean deviceNameIsSet = false;
        boolean brandIsSet = false;
        boolean inputMidiDeviceIsSet = false;
        boolean outputMidiDeviceIsSet = false;
        boolean dawMidiDeviceIsSet = false;
        boolean remotePasswordIsSet = false;
        for (String line : lines) {
            String lineCut = MpmYaml.removeComment(line);
            if (lineCut.contains(DEVICE_NAME_YAML_DEFINITION)) {
                deviceNameIsSet = true;
            } else if (lineCut.contains(BRAND_YAML_DEFINITION)) {
                brandIsSet = true;
            } else if (lineCut.contains(INPUT_MIDI_DEVICE_YAML_DEFINITION)) {
                inputMidiDeviceIsSet = true;
            } else if (lineCut.contains(OUTPUT_MIDI_DEVICE_YAML_DEFINITION)) {
                outputMidiDeviceIsSet = true;
            } else if (lineCut.contains(DAW_MIDI_DEVICE_YAML_DEFINITION)) {
                dawMidiDeviceIsSet = true;
            } else if (lineCut.contains(REMOTE_PASSWORD_YAML_DEFINITION)) {
                remotePasswordIsSet = true;
            }
        }
        List<String> updated = new ArrayList<>();
        for (String line : lines) {
            String lineCut = MpmYaml.removeComment(line);
            if (lineCut.contains(DEVICE_NAME_YAML_DEFINITION)) {
                updated.add(MpmYaml.quotedScalar("deviceName", device.getDeviceName()));
            } else if (lineCut.contains(BRAND_YAML_DEFINITION)) {
                addIfPresent(updated, brandLine(device));
            } else if (lineCut.contains(INPUT_MIDI_DEVICE_YAML_DEFINITION)) {
                addIfPresent(updated, inputMidiDeviceLine(device));
            } else if (lineCut.contains(OUTPUT_MIDI_DEVICE_YAML_DEFINITION)) {
                addIfPresent(updated, outputMidiDeviceLine(device));
            } else if (lineCut.contains(DAW_MIDI_DEVICE_YAML_DEFINITION)) {
                addIfPresent(updated, dawMidiDeviceLine(device));
            } else if (lineCut.contains(REMOTE_PASSWORD_YAML_DEFINITION)) {
                addIfPresent(updated, remotePasswordLine(device));
            } else {
                updated.add(line);
            }
        }
        if (!deviceNameIsSet) {
            updated.addFirst(MpmYaml.quotedScalar("deviceName", device.getDeviceName()));
        }
        if (!brandIsSet) {
            addIfPresent(updated, brandLine(device));
        }
        if (!inputMidiDeviceIsSet) {
            addIfPresent(updated, inputMidiDeviceLine(device));
        }
        if (!outputMidiDeviceIsSet) {
            addIfPresent(updated, outputMidiDeviceLine(device));
        }
        if (!dawMidiDeviceIsSet) {
            addIfPresent(updated, dawMidiDeviceLine(device));
        }
        if (!remotePasswordIsSet) {
            addIfPresent(updated, remotePasswordLine(device));
        }
        MpmYaml.writeLines(userFile, MpmYaml.reorderDeviceHeader(updated));
    }

    private String brandLine(MidiDeviceDefinition device) {
        String brand = device.getBrand();
        return brand == null || brand.isBlank() ? null : MpmYaml.quotedScalar("brand", brand);
    }

    private String inputMidiDeviceLine(MidiDeviceDefinition device) {
        if (isRemote(device)) {
            // The input port is derived from the output endpoint when the library is loaded.
            return null;
        }
        return MpmYaml.scalar("inputMidiDevice", device.getInputMidiDevice());
    }

    private String outputMidiDeviceLine(MidiDeviceDefinition device) {
        if (isRemote(device)) {
            // Store only host:port: the device name is appended when the library is loaded.
            return MpmYaml.scalar("outputMidiDevice", NetworkMidiOutPort.getRemoteEndpoint(device.getOutputMidiDevice()));
        }
        return MpmYaml.scalar("outputMidiDevice", device.getOutputMidiDevice());
    }

    private String dawMidiDeviceLine(MidiDeviceDefinition device) {
        return MpmYaml.scalar("dawMidiDevice", device.getDawMidiDevice());
    }

    private String remotePasswordLine(MidiDeviceDefinition device) {
        return MpmYaml.scalar("remotePassword", device.getRemotePassword());
    }

    private boolean isRemote(MidiDeviceDefinition device) {
        return NetworkMidiOutPort.isRemoteAddress(device.getOutputMidiDevice());
    }
}
