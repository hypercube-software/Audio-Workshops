package com.hypercube.mpm.midi;

import com.hypercube.mpm.config.ProjectConfiguration;
import com.hypercube.workshop.midiworkshop.api.MidiPortsManager;
import com.hypercube.workshop.midiworkshop.api.ports.local.in.MidiInPort;
import com.hypercube.workshop.midiworkshop.api.sysex.library.MidiDeviceLibrary;
import com.hypercube.workshop.midiworkshop.api.sysex.library.device.MidiDeviceDefinition;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class MidiInputsTest {
    @Test
    void labelsUseDeviceNamesForMappedPortsAndRawNamesForOthers() {
        MidiPortsManager ports = mock(MidiPortsManager.class);
        when(ports.getInputs()).thenReturn(List.of(port("Zeta In"), port("Raw In"), port("Alpha In")));
        MidiDeviceLibrary library = mock(MidiDeviceLibrary.class);
        MidiDeviceDefinition alpha = device("Alpha", "Alpha In");
        MidiDeviceDefinition zeta = device("Zeta", "Zeta In");
        Map<String, MidiDeviceDefinition> devices = new HashMap<>();
        devices.put("Alpha", alpha);
        devices.put("Zeta", zeta);
        when(library.getDevices()).thenReturn(devices);
        when(library.getDevice("Alpha")).thenReturn(java.util.Optional.of(alpha));
        when(library.getDevice("Zeta")).thenReturn(java.util.Optional.of(zeta));
        ProjectConfiguration cfg = new ProjectConfiguration();
        cfg.setMidiPortsManager(ports);
        cfg.setMidiDeviceLibrary(library);

        List<MidiInputs.Entry> entries = MidiInputs.build(cfg);

        assertEquals(List.of("Alpha", "Raw In", "Zeta"), entries.stream()
                .map(MidiInputs.Entry::label)
                .toList());
        MidiInputs.Entry raw = entries.stream()
                .filter(entry -> entry.label()
                        .equals("Raw In"))
                .findFirst()
                .orElseThrow();
        assertNull(raw.device());
        assertEquals("Raw In", raw.portName());
    }

    @Test
    void proposesASanitizedUniqueDeviceNameForARawPort() {
        MidiDeviceLibrary library = mock(MidiDeviceLibrary.class);
        Map<String, MidiDeviceDefinition> devices = new HashMap<>();
        devices.put("Port 1", device("Port 1", "Other"));
        when(library.getDevices()).thenReturn(devices);

        String name = MidiInputs.proposeDeviceName(library, "Port 1", List.of());

        assertEquals("Port 1 2", name);
        assertEquals("A_B", MidiInputs.sanitize("A/B"));
    }

    private MidiInPort port(String name) {
        return new com.hypercube.workshop.midiworkshop.api.ports.local.in.HardwareMidiInPort(name);
    }

    private MidiDeviceDefinition device(String name, String input) {
        MidiDeviceDefinition device = new MidiDeviceDefinition();
        device.setDeviceName(name);
        device.setInputMidiDevice(input);
        return device;
    }
}
