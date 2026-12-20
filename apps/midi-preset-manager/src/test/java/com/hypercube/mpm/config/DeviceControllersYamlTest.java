package com.hypercube.mpm.config;

import com.hypercube.workshop.midiworkshop.api.sysex.library.device.ControllerKey;
import com.hypercube.workshop.midiworkshop.api.sysex.library.device.ControllerValueType;
import com.hypercube.workshop.midiworkshop.api.sysex.library.device.MidiDeviceController;
import com.hypercube.workshop.midiworkshop.api.sysex.library.device.MidiDeviceDefinition;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DeviceControllersYamlTest {
    @TempDir
    Path tempDir;

    @Test
    void sysexKeysKeepTheFullMacroCallExpression() {
        MidiDeviceController filterFreq = new MidiDeviceController(ControllerValueType.SYSEX,
                "Filter Freq", "setPatchParam($4A,lsb)", 0, 127);
        MidiDeviceController filterRes = new MidiDeviceController(ControllerValueType.SYSEX,
                "Filter Res", "setPatchParam($4B,lsb)", 0, 127);

        assertNotEquals(ControllerKey.of(filterFreq), ControllerKey.of(filterRes));
        assertEquals("setPatchParam($4B,lsb)", ControllerKey.of(filterRes)
                .identity());
    }

    @Test
    void saveOverridesPreservesCommentsPortsAndPreviousUserControllers() throws IOException {
        File userFile = tempDir.resolve("DS-330-user.yml")
                .toFile();
        Files.writeString(userFile.toPath(), """
                deviceName: "DS-330"
                brand: "Boss"
                # port comment
                inputMidiDevice: "In"
                outputMidiDevice: "Out"
                controllers:
                  - "03 | Old User | CC | 0 | 127"
                """);
        MidiDeviceDefinition device = device("DS-330", "DS-330.yml");
        MidiDeviceController renamed = new MidiDeviceController(ControllerValueType.CC, "Cutoff", "01", 0, 127);
        MidiDeviceController learned = new MidiDeviceController(ControllerValueType.CC, "CC 0x14", "14", 0, 127);

        DeviceControllersYaml.saveOverrides(device, List.of(renamed, learned));

        String content = Files.readString(userFile.toPath());
        assertTrue(content.contains("# port comment"));
        assertTrue(content.contains("inputMidiDevice: \"In\""));
        assertTrue(content.contains("03 | Old User | CC | 0 | 127"));
        assertTrue(content.contains("01 | Cutoff | CC | 0 | 127"));
        assertTrue(content.contains("14 | CC 0x14 | CC | 0 | 127"));
        assertEquals(3, DeviceControllersYaml.readControllers(userFile)
                .size());
    }

    @Test
    void saveOverridesPutsTheHeaderInTemplateOrder() throws IOException {
        File userFile = tempDir.resolve("DS-330-user.yml")
                .toFile();
        Files.writeString(userFile.toPath(), """
                deviceName: "DS-330"
                inputMidiDevice: "In"
                brand: "Boss"
                controllers:
                  - "03 | Old User | CC | 0 | 127"
                """);
        MidiDeviceDefinition device = device("DS-330", "DS-330.yml");
        MidiDeviceController learned = new MidiDeviceController(ControllerValueType.CC, "CC 0x14", "14", 0, 127);

        DeviceControllersYaml.saveOverrides(device, List.of(learned));

        String content = Files.readString(userFile.toPath());
        assertTrue(content.indexOf("deviceName:") < content.indexOf("brand:"));
        assertTrue(content.indexOf("brand:") < content.indexOf("inputMidiDevice:"));
        assertTrue(content.indexOf("inputMidiDevice:") < content.indexOf("controllers:"));
    }

    @Test
    void writeNewDeviceWritesAValidUserDefinition() throws IOException {
        File file = tempDir.resolve("Raw In-user.yml")
                .toFile();
        MidiDeviceDefinition device = new MidiDeviceDefinition();
        device.setDeviceName("Raw In");
        device.setBrand("");
        device.setInputMidiDevice("Raw In");
        device.setControllers(List.of(new MidiDeviceController(ControllerValueType.CC, "CC 0x14", "14", 0, 127)));

        DeviceControllersYaml.writeNewDevice(file, device);

        String content = Files.readString(file.toPath());
        assertTrue(content.contains("deviceName: \"Raw In\""));
        assertTrue(content.contains("presetFormat: \"NO_BANK_PRG\""));
        assertTrue(content.contains("inputMidiDevice: \"Raw In\""));
        assertTrue(content.contains("14 | CC 0x14 | CC | 0 | 127"));
    }

    private MidiDeviceDefinition device(String name, String fileName) {
        MidiDeviceDefinition device = new MidiDeviceDefinition();
        device.setDeviceName(name);
        device.setBrand("Boss");
        device.setDefinitionFile(tempDir.resolve(fileName)
                .toFile());
        return device;
    }
}
