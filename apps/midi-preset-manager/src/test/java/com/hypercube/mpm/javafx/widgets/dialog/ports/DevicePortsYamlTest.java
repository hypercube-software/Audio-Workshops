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
        assertTrue(content.contains("inputMidiDevice: null"));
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
        assertTrue(content.contains("inputMidiDevice: null"));
        assertTrue(content.contains("outputMidiDevice: null"));
        assertTrue(content.contains("remotePassword: null"));
        assertTrue(content.contains("dawMidiDevice: null"));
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
