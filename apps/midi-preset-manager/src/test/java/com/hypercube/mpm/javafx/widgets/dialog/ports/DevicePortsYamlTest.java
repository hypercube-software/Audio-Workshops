package com.hypercube.mpm.javafx.widgets.dialog.ports;

import com.hypercube.workshop.midiworkshop.api.sysex.library.device.MidiDeviceDefinition;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DevicePortsYamlTest {
    @TempDir
    Path tempDir;

    @Test
    void writesRemoteAccessAndPreservesComments() throws IOException {
        // GIVEN: an existing user file with local ports
        File userFile = createUserFile("""
                deviceName: "DS-330"
                brand: "Boss"
                #
                # MIDI port used to receive messages from the device
                #
                inputMidiDevice: "debug: port 1"
                #
                # MIDI port used to send messages to the device
                #
                outputMidiDevice: "FromDAW"
                dawMidiDevice: "FromDAW"
                """);
        MidiDeviceDefinition device = device();
        device.setInputMidiDevice("hypercube.serverpit.com:10192:DS-330");
        device.setOutputMidiDevice("hypercube.serverpit.com:10192:DS-330");
        device.setRemotePassword("secret");
        device.setDawMidiDevice("FromDAW");

        // WHEN
        DevicePortsYaml.save(device);

        // THEN: the endpoint is stored without the device name, the input is derived at load
        String content = Files.readString(userFile.toPath());
        assertFalse(content.contains("null"));
        assertFalse(content.contains("inputMidiDevice"));
        assertTrue(content.contains("outputMidiDevice: \"hypercube.serverpit.com:10192\""));
        assertTrue(content.contains("remotePassword: \"secret\""));
        // the DAW port and the comments are untouched
        assertTrue(content.contains("dawMidiDevice: \"FromDAW\""));
        assertTrue(content.contains("# MIDI port used to receive messages from the device"));
        assertFalse(content.contains("debug: port 1"));
    }

    @Test
    void removingRemoteAccessIsPersistedEvenWhenNoPortIsLeft() throws IOException {
        // GIVEN: a user file with a remote access
        File userFile = createUserFile("""
                deviceName: "DS-330"
                brand: "Boss"
                inputMidiDevice: null
                outputMidiDevice: "hypercube.serverpit.com:10192"
                remotePassword: "secret"
                dawMidiDevice: null
                """);
        MidiDeviceDefinition device = device();

        // WHEN: every port and the password are cleared
        DevicePortsYaml.save(device);

        // THEN
        String content = Files.readString(userFile.toPath());
        assertFalse(content.contains("null"));
        assertFalse(content.contains("inputMidiDevice"));
        assertFalse(content.contains("outputMidiDevice"));
        assertFalse(content.contains("remotePassword"));
        assertFalse(content.contains("dawMidiDevice"));
        assertFalse(content.contains("secret"));
        assertFalse(content.contains("hypercube.serverpit.com"));
    }

    @Test
    void createsAMissingUserFile() throws IOException {
        // GIVEN: no user file at all
        File userFile = tempDir.resolve("DS-330-user.yml")
                .toFile();
        assertFalse(userFile.exists());
        MidiDeviceDefinition device = device();
        device.setOutputMidiDevice("hypercube.serverpit.com:10192:DS-330");
        device.setInputMidiDevice("hypercube.serverpit.com:10192:DS-330");
        device.setRemotePassword("pa\"ss\\word");

        // WHEN
        DevicePortsYaml.save(device);

        // THEN
        assertTrue(userFile.exists());
        String content = Files.readString(userFile.toPath());
        assertTrue(content.contains("deviceName: \"DS-330\""));
        assertTrue(content.contains("brand: \"Boss\""));
        assertTrue(content.contains("outputMidiDevice: \"hypercube.serverpit.com:10192\""));
        assertTrue(content.contains("remotePassword: \"pa\\\"ss\\\\word\""));
    }

    @Test
    void updatesABrandInAUserOnlyDeviceWithoutCreatingADoubleUserFile() throws IOException {
        // GIVEN: a device whose only definition is its -user.yml (created from a raw input port)
        File userFile = tempDir.resolve("Raw In-user.yml")
                .toFile();
        Files.writeString(userFile.toPath(), """
                deviceName: "Raw In"
                brand: ""
                presetFormat: "NO_BANK_PRG"
                inputMidiDevice: "Raw In"
                outputMidiDevice: null
                dawMidiDevice: null

                controllers:
                  - "01 | CC 0x01 | CC | 0 | 127"
                """);
        MidiDeviceDefinition device = device();
        device.setDeviceName("Raw Keyboard");
        device.setBrand("Korg");
        device.setDefinitionFile(userFile);
        device.setInputMidiDevice("Raw In");

        // WHEN
        DevicePortsYaml.save(device, tempDir.toFile());

        // THEN: the same file is updated and moved to the brand folder, controllers are preserved
        assertFalse(tempDir.resolve("Raw In-user-user.yml")
                .toFile()
                .exists());
        File movedFile = tempDir.resolve("Korg/Raw In-user.yml")
                .toFile();
        assertTrue(movedFile.exists());
        assertFalse(userFile.exists());
        assertTrue(device.getDefinitionFile()
                .toPath()
                .normalize()
                .equals(movedFile.toPath()
                        .normalize()));
        String content = Files.readString(movedFile.toPath());
        assertFalse(content.contains("null"));
        assertFalse(content.contains("outputMidiDevice"));
        assertFalse(content.contains("dawMidiDevice"));
        assertTrue(content.contains("deviceName: \"Raw Keyboard\""));
        assertTrue(content.contains("brand: \"Korg\""));
        assertTrue(content.contains("01 | CC 0x01 | CC | 0 | 127"));
        assertTrue(content.contains("inputMidiDevice: \"Raw In\""));
    }

    @Test
    void movesBrandAndHeaderFieldsToTheirTemplatePositionOnSave() throws IOException {
        File userFile = tempDir.resolve("Raw In-user.yml")
                .toFile();
        Files.writeString(userFile.toPath(), """
                deviceName: "Raw In"
                presetFormat: "NO_BANK_PRG"
                inputMidiDevice: "Raw In"
                brand: "Korg"
                controllers:
                  - "01 | Modulation Wheel | CC | 0 | 127"
                """);
        MidiDeviceDefinition device = device();
        device.setDeviceName("Raw In");
        device.setBrand("Korg");
        device.setDefinitionFile(userFile);
        device.setInputMidiDevice("Raw In");

        DevicePortsYaml.save(device, tempDir.toFile());

        File movedFile = tempDir.resolve("Korg/Raw In-user.yml")
                .toFile();
        String content = Files.readString(movedFile.toPath());
        int deviceNameIndex = content.indexOf("deviceName:");
        int brandIndex = content.indexOf("brand:");
        int presetFormatIndex = content.indexOf("presetFormat:");
        int inputIndex = content.indexOf("inputMidiDevice:");
        int controllersIndex = content.indexOf("controllers:");
        assertTrue(deviceNameIndex >= 0 && deviceNameIndex < brandIndex);
        assertTrue(brandIndex < presetFormatIndex);
        assertTrue(presetFormatIndex < inputIndex);
        assertTrue(inputIndex < controllersIndex);
    }

    @Test
    void movingToAnotherBrandDeletesTheEmptyOldBrandFolder() throws IOException {
        File korgFolder = tempDir.resolve("Korg")
                .toFile();
        File userFile = tempDir.resolve("Korg/Raw In-user.yml")
                .toFile();
        Files.createDirectories(korgFolder.toPath());
        Files.writeString(userFile.toPath(), """
                deviceName: "Raw In"
                brand: "Korg"
                presetFormat: "NO_BANK_PRG"
                inputMidiDevice: "Raw In"
                """);
        MidiDeviceDefinition device = device();
        device.setDeviceName("Raw In");
        device.setBrand("Roland");
        device.setDefinitionFile(userFile);
        device.setInputMidiDevice("Raw In");

        DevicePortsYaml.save(device, tempDir.toFile());

        assertTrue(tempDir.resolve("Roland/Raw In-user.yml")
                .toFile()
                .exists());
        assertFalse(korgFolder.exists());
    }

    @Test
    void movingToAnotherBrandNeverDeletesANonEmptyOldBrandFolder() throws IOException {
        File korgFolder = tempDir.resolve("Korg")
                .toFile();
        File userFile = tempDir.resolve("Korg/Raw In-user.yml")
                .toFile();
        File otherFile = tempDir.resolve("Korg/Other.yml")
                .toFile();
        Files.createDirectories(korgFolder.toPath());
        Files.writeString(userFile.toPath(), """
                deviceName: "Raw In"
                brand: "Korg"
                presetFormat: "NO_BANK_PRG"
                inputMidiDevice: "Raw In"
                """);
        Files.writeString(otherFile.toPath(), "deviceName: \"Other\"");
        MidiDeviceDefinition device = device();
        device.setDeviceName("Raw In");
        device.setBrand("Roland");
        device.setDefinitionFile(userFile);
        device.setInputMidiDevice("Raw In");

        DevicePortsYaml.save(device, tempDir.toFile());

        assertTrue(tempDir.resolve("Roland/Raw In-user.yml")
                .toFile()
                .exists());
        assertTrue(korgFolder.isDirectory());
        assertTrue(otherFile.exists());
        assertFalse(userFile.exists());
    }

    private MidiDeviceDefinition device() {
        MidiDeviceDefinition device = new MidiDeviceDefinition();
        device.setDeviceName("DS-330");
        device.setBrand("Boss");
        device.setDefinitionFile(tempDir.resolve("DS-330.yml")
                .toFile());
        return device;
    }

    private File createUserFile(String content) throws IOException {
        Path userFile = tempDir.resolve("DS-330-user.yml");
        Files.writeString(userFile, content);
        return userFile.toFile();
    }
}
