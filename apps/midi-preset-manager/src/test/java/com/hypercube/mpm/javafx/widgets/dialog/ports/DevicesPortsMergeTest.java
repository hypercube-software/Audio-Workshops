package com.hypercube.mpm.javafx.widgets.dialog.ports;

import com.hypercube.mpm.config.ConfigurationService;
import com.hypercube.mpm.config.ProjectConfiguration;
import com.hypercube.workshop.midiworkshop.api.sysex.library.MidiDeviceLibrary;
import com.hypercube.workshop.midiworkshop.api.sysex.library.device.ControllerValueType;
import com.hypercube.workshop.midiworkshop.api.sysex.library.device.MidiDeviceController;
import com.hypercube.workshop.midiworkshop.api.sysex.library.device.MidiDeviceDefinition;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class DevicesPortsMergeTest {
    @TempDir
    Path tempDir;

    @Test
    void mergingARenamedDeviceCopiesItsSetPortsIntoTheExistingDevice() throws IOException {
        Files.writeString(tempDir.resolve("MPK-261.yml"), "deviceName: \"MPK-261\"\n");
        File targetFile = tempDir.resolve("MPK-261-user.yml")
                .toFile();
        Files.writeString(targetFile.toPath(), """
                deviceName: "MPK-261"
                brand: "AKAI"
                inputMidiDevice: "A"
                outputMidiDevice: "B"
                """);
        File sourceFile = tempDir.resolve("MPK261-user.yml")
                .toFile();
        Files.writeString(sourceFile.toPath(), """
                deviceName: "MPK261"
                inputMidiDevice: "MPK261"
                """);
        MidiDeviceDefinition target = device("MPK-261", targetFile);
        target.setBrand("AKAI");
        target.setInputMidiDevice("A");
        target.setOutputMidiDevice("B");
        MidiDeviceDefinition source = device("MPK261", sourceFile);
        source.setInputMidiDevice("MPK261");
        source.setControllers(List.of(new MidiDeviceController(ControllerValueType.CC, "CC 0x14", "14", 0, 127)));

        MidiDeviceLibrary library = mock(MidiDeviceLibrary.class);
        Map<String, MidiDeviceDefinition> devices = new LinkedHashMap<>();
        devices.put("MPK-261", target);
        devices.put("MPK261", source);
        when(library.getDevices()).thenReturn(devices);
        ProjectConfiguration cfg = new ProjectConfiguration();
        cfg.setMidiDeviceLibrary(library);
        ConfigurationService configurationService = mock(ConfigurationService.class);
        when(configurationService.getProjectConfiguration()).thenReturn(cfg);
        DevicesPortsDialogController controller = new DevicesPortsDialogController();
        controller.configurationService = configurationService;
        controller.mpmSettingsService = mock(com.hypercube.mpm.config.MpmSettingsService.class);
        controller.pendingMerges.put(source, target);

        assertTrue(controller.applyPendingMerges(cfg, tempDir.toFile()));

        assertEquals("MPK261", target.getInputMidiDevice());
        assertEquals("B", target.getOutputMidiDevice());
        String content = Files.readString(targetFile.toPath());
        assertTrue(content.contains("inputMidiDevice: \"MPK261\""));
        assertTrue(content.contains("outputMidiDevice: \"B\""));
        assertTrue(content.contains("14 | CC 0x14 | CC | 0 | 127"));
        assertTrue(target.getControllers()
                .stream()
                .anyMatch(targetController -> targetController.getName()
                        .equals("CC 0x14")));
        assertFalse(devices.containsKey("MPK261"));
        assertFalse(sourceFile.exists());
    }

    private static MidiDeviceDefinition device(String name, File file) {
        MidiDeviceDefinition device = new MidiDeviceDefinition();
        device.setDeviceName(name);
        device.setDefinitionFile(file);
        return device;
    }
}
