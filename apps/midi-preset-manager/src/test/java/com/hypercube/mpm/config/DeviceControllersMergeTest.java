package com.hypercube.mpm.config;

import com.hypercube.workshop.midiworkshop.api.sysex.library.MidiDeviceLibrary;
import com.hypercube.workshop.midiworkshop.api.sysex.library.device.MidiDeviceController;
import com.hypercube.workshop.midiworkshop.api.sysex.library.device.MidiDeviceDefinition;
import com.hypercube.workshop.midiworkshop.api.sysex.library.io.MidiDeviceRequester;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DeviceControllersMergeTest {
    @TempDir
    Path tempDir;

    @Test
    void userControllersOverrideFactoryControllersByKeyAndAddNewOnes() throws IOException {
        Files.writeString(tempDir.resolve("Test.yml"), """
                deviceName: "Test"
                brand: "Acme"
                presetFormat: NO_BANK_PRG
                inputMidiDevice: null
                outputMidiDevice: null
                controllers:
                  - "01 | Factory Mod | CC | 0 | 127"
                  - "02 | Factory Res | CC | 0 | 127"
                """);
        Files.writeString(tempDir.resolve("Test-user.yml"), """
                deviceName: "Test"
                brand: "User Brand"
                controllers:
                  - "01 | User Mod | CC | 0 | 127"
                  - "14 | Learned | CC | 0 | 127"
                """);
        MidiDeviceLibrary library = new MidiDeviceLibrary(new MidiDeviceRequester());

        library.loadLibrary(tempDir.toFile());

        MidiDeviceDefinition device = library.getDevice("Test")
                .orElseThrow();
        List<MidiDeviceController> controllers = device.getControllers();
        assertEquals("Acme", device.getBrand());
        assertEquals(3, controllers.size());
        assertEquals("User Mod", controllers.stream()
                .filter(controller -> controller.getId() == 1)
                .findFirst()
                .orElseThrow()
                .getName());
        assertTrue(controllers.stream()
                .anyMatch(controller -> controller.getName()
                        .equals("Factory Res")));
        assertTrue(controllers.stream()
                .anyMatch(controller -> controller.getName()
                        .equals("Learned")));
    }

    @Test
    void aNewRawPortUserDeviceCanBeWrittenAndLoaded() {
        MidiDeviceDefinition device = new MidiDeviceDefinition();
        device.setDeviceName("Raw In");
        device.setBrand("");
        device.setInputMidiDevice("Raw In");
        device.setControllers(List.of(new com.hypercube.workshop.midiworkshop.api.sysex.library.device.MidiDeviceController(
                com.hypercube.workshop.midiworkshop.api.sysex.library.device.ControllerValueType.CC,
                "CC 0x14", "14", 0, 127)));
        File file = tempDir.resolve("Raw In-user.yml")
                .toFile();
        DeviceControllersYaml.writeNewDevice(file, device);
        MidiDeviceLibrary library = new MidiDeviceLibrary(new MidiDeviceRequester());

        library.loadLibrary(tempDir.toFile());

        MidiDeviceDefinition loaded = library.getDevice("Raw In")
                .orElseThrow();
        assertEquals("Raw In", loaded.getInputMidiDevice());
        assertEquals(1, loaded.getControllers()
                .size());
        assertEquals("CC 0x14", loaded.getControllers()
                .getFirst()
                .getName());
    }
}
