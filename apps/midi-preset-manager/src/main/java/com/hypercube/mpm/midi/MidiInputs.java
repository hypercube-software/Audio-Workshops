package com.hypercube.mpm.midi;

import com.hypercube.mpm.config.ProjectConfiguration;
import com.hypercube.workshop.midiworkshop.api.ports.local.in.MidiInPort;
import com.hypercube.workshop.midiworkshop.api.sysex.library.MidiDeviceLibrary;
import com.hypercube.workshop.midiworkshop.api.sysex.library.device.MidiDeviceDefinition;
import lombok.experimental.UtilityClass;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;

/**
 * Resolve the MIDI input ports shown in the main window "Inputs" selector.
 * <p>Each physical input port is mapped to the library device declaring it as
 * {@code inputMidiDevice}. A port not referenced by any device is kept as a raw entry so it can
 * still be used by a MIDI router source and learned into a user device.</p>
 */
@UtilityClass
public class MidiInputs {
    public record Entry(String label, String portName, MidiDeviceDefinition device) {
        public boolean isRawPort() {
            return device == null;
        }
    }

    public List<Entry> build(ProjectConfiguration cfg) {
        var portsManager = cfg.getMidiPortsManager();
        var library = cfg.getMidiDeviceLibrary();
        if (portsManager == null || portsManager.getInputs() == null) {
            return List.of();
        }
        List<Entry> entries = new ArrayList<>();
        for (MidiInPort port : portsManager.getInputs()) {
            MidiDeviceDefinition device = findDeviceForInputPort(library, port.getName());
            String label = device != null ? device.getDeviceName() : port.getName();
            entries.add(new Entry(label, port.getName(), device));
        }
        entries.sort(Comparator.comparing(Entry::label));
        return entries;
    }

    public List<String> labels(ProjectConfiguration cfg) {
        return build(cfg).stream()
                .map(Entry::label)
                .toList();
    }

    public MidiDeviceDefinition findDeviceForInputPort(MidiDeviceLibrary library, String portName) {
        if (library == null || portName == null || library.getDevices() == null) {
            return null;
        }
        return library.getDevices()
                .values()
                .stream()
                .filter(device -> portName.equals(device.getInputMidiDevice()))
                .findFirst()
                .orElse(null);
    }

    /**
     * Resolve a selected input (device name or raw port name) to its library device.
     */
    public MidiDeviceDefinition resolveDevice(MidiDeviceLibrary library, String name) {
        if (name == null || name.isBlank() || library == null || library.getDevices() == null) {
            return null;
        }
        return library.getDevice(name)
                .orElseGet(() -> library.getDevices()
                        .values()
                        .stream()
                        .filter(device -> name.equals(device.getInputMidiDevice()))
                        .findFirst()
                        .orElse(null));
    }

    /**
     * Build a device name and a file-system safe prefix for a raw input port, avoiding every
     * existing or reserved device name.
     */
    public String proposeDeviceName(MidiDeviceLibrary library, String portName, Collection<String> reserved) {
        String base = sanitize(portName);
        String candidate = base;
        int suffix = 2;
        while (isUsed(library, reserved, candidate)) {
            candidate = base + " " + suffix++;
        }
        return candidate;
    }

    private boolean isUsed(MidiDeviceLibrary library, Collection<String> reserved, String name) {
        if (reserved != null && reserved.stream()
                .anyMatch(existing -> existing.equalsIgnoreCase(name))) {
            return true;
        }
        if (library == null || library.getDevices() == null) {
            return false;
        }
        return library.getDevices()
                .keySet()
                .stream()
                .anyMatch(existing -> existing.equalsIgnoreCase(name));
    }

    public String sanitize(String portName) {
        String base = portName == null || portName.isBlank() ? "MIDI Input" : portName.trim();
        base = base.replaceAll("[<>:\"/\\\\|?*\\p{Cntrl}]", "_")
                .replaceAll("\\s+", " ")
                .trim();
        while (base.endsWith(".") || base.endsWith(" ")) {
            base = base.substring(0, base.length() - 1);
        }
        return base.isEmpty() ? "MIDI Input" : base;
    }
}
