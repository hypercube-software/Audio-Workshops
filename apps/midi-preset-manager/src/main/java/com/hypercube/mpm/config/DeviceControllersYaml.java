package com.hypercube.mpm.config;

import com.hypercube.mpm.javafx.error.ApplicationError;
import com.hypercube.workshop.midiworkshop.api.sysex.library.device.ControllerKey;
import com.hypercube.workshop.midiworkshop.api.sysex.library.device.MidiDeviceController;
import com.hypercube.workshop.midiworkshop.api.sysex.library.device.MidiDeviceDefinition;
import lombok.experimental.UtilityClass;

import java.io.File;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Persist learned or renamed controllers in the {@code <device>-user.yml} override file.
 * <p>Only the {@code controllers:} block is managed: the other lines and comments of the user
 * file are preserved. Existing user controllers not touched by the override are kept.</p>
 */
@UtilityClass
public class DeviceControllersYaml {
    /**
     * A device is user-only when its definition file is a {@code -user.yml} file with no factory
     * file next to it (created from a raw input port or entirely by the user). Only such a device
     * can be renamed or have its brand changed from the ports dialog.
     */
    public boolean isUserOnlyDevice(MidiDeviceDefinition device) {
        return device != null && isUserOnlyDefinition(device.getDefinitionFile());
    }

    public boolean isUserOnlyDefinition(File definitionFile) {
        if (definitionFile == null) {
            return false;
        }
        String fileName = definitionFile.getName()
                .toLowerCase(java.util.Locale.ROOT);
        if (!fileName.endsWith("-user.yml") && !fileName.endsWith("-user.yaml")) {
            return false;
        }
        String baseName = fileName.replaceFirst("-user\\.(yml|yaml)$", ".$1");
        File parent = definitionFile.getParentFile();
        return parent == null || !new File(parent, baseName).exists();
    }

    public File userFileFor(MidiDeviceDefinition device) {
        File definitionFile = device.getDefinitionFile();
        if (definitionFile == null) {
            throw new ApplicationError("Device '%s' has no definition file".formatted(device.getDeviceName()));
        }
        String name = definitionFile.getName();
        if (name.endsWith("-user.yml") || name.endsWith("-user.yaml")) {
            return definitionFile;
        }
        String userFileName = name.endsWith(".yaml")
                ? name.replace(".yaml", "-user.yaml")
                : name.replace(".yml", "-user.yml");
        return new File(definitionFile.getParentFile(), userFileName);
    }

    /**
     * Merge the given overrides with the controllers already present in the user file and write
     * them back. A user file is created when missing.
     */
    public void saveOverrides(MidiDeviceDefinition device, List<MidiDeviceController> overrides) {
        if (overrides == null || overrides.isEmpty()) {
            return;
        }
        File userFile = userFileFor(device);
        List<String> lines = userFile.exists() ? MpmYaml.readLines(userFile) : new ArrayList<>();
        if (lines.isEmpty()) {
            lines.add(MpmYaml.quotedScalar("deviceName", device.getDeviceName()));
            if (device.getBrand() != null && !device.getBrand()
                    .isBlank()) {
                lines.add(MpmYaml.quotedScalar("brand", device.getBrand()));
            }
        }
        Map<ControllerKey, MidiDeviceController> controllers = new LinkedHashMap<>(readControllers(lines));
        overrides.forEach(controller -> controllers.put(controller.getKey(), controller));
        List<String> remaining = MpmYaml.removeBlock(lines, "controllers");
        ensureDeviceNameHeader(device, remaining);
        MpmYaml.appendBlock(remaining, "controllers",
                controllers.values()
                        .stream()
                        .map(MidiDeviceController::toDefinition)
                        .toList());
        MpmYaml.writeLines(userFile, MpmYaml.reorderDeviceHeader(remaining));
    }

    /**
     * Write a complete new user device definition (for a device created from a raw input port).
     */
    public void writeNewDevice(File file, MidiDeviceDefinition device) {
        List<String> lines = new ArrayList<>();
        lines.add(MpmYaml.quotedScalar("deviceName", device.getDeviceName()));
        if (device.getBrand() != null && !device.getBrand()
                .isBlank()) {
            lines.add(MpmYaml.quotedScalar("brand", device.getBrand()));
        }
        lines.add(MpmYaml.quotedScalar("presetFormat", "NO_BANK_PRG"));
        addIfPresent(lines, MpmYaml.scalar("inputMidiDevice", device.getInputMidiDevice()));
        addIfPresent(lines, MpmYaml.scalar("outputMidiDevice", device.getOutputMidiDevice()));
        addIfPresent(lines, MpmYaml.scalar("dawMidiDevice", device.getDawMidiDevice()));
        if (device.getControllers() != null && !device.getControllers()
                .isEmpty()) {
            MpmYaml.appendBlock(lines, "controllers",
                    device.getControllers()
                            .stream()
                            .map(MidiDeviceController::toDefinition)
                            .toList());
        }
        MpmYaml.writeLines(file, MpmYaml.reorderDeviceHeader(lines));
    }

    /**
     * Read the controllers declared in a user file.
     */
    public List<MidiDeviceController> readControllers(File userFile) {
        if (userFile == null || !userFile.exists()) {
            return List.of();
        }
        return new ArrayList<>(readControllers(MpmYaml.readLines(userFile)).values());
    }

    private Map<ControllerKey, MidiDeviceController> readControllers(List<String> lines) {
        Map<ControllerKey, MidiDeviceController> result = new LinkedHashMap<>();
        for (String definition : MpmYaml.blockValues(lines, "controllers")) {
            try {
                MidiDeviceController controller = MidiDeviceController.of(definition);
                result.put(controller.getKey(), controller);
            } catch (RuntimeException e) {
                // An invalid line in a hand-edited user file must not prevent writing overrides.
            }
        }
        return result;
    }

    private void ensureDeviceNameHeader(MidiDeviceDefinition device, List<String> lines) {
        if (!MpmYaml.hasKey(lines, "deviceName")) {
            lines.addFirst(MpmYaml.quotedScalar("deviceName", device.getDeviceName()));
            if (device.getBrand() != null && !device.getBrand()
                    .isBlank()) {
                lines.add(1, MpmYaml.quotedScalar("brand", device.getBrand()));
            }
        }
    }

    private void addIfPresent(List<String> lines, String line) {
        if (line != null) {
            lines.add(line);
        }
    }
}
