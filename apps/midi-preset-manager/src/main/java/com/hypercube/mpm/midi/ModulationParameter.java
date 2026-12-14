package com.hypercube.mpm.midi;

import com.hypercube.workshop.midiworkshop.api.sysex.library.device.MidiDeviceController;
import com.hypercube.workshop.midiworkshop.api.sysex.library.device.MidiDeviceDefinition;

/**
 * A library controller identified by its device and MIDI controller definition.
 */
public record ModulationParameter(String deviceName, MidiDeviceController controller) {
    public static ModulationParameter of(MidiDeviceDefinition device, MidiDeviceController controller) {
        return new ModulationParameter(device.getDeviceName(), controller);
    }

    public String label() {
        return deviceName + ":" + controller.getName();
    }

    public String detail() {
        return "%s %s [%d..%d]".formatted(
                controller.getType(),
                controller.getIdentity(),
                controller.getMinValue(),
                controller.getMaxValue());
    }

    public boolean sameKey(ModulationParameter other) {
        return other != null
                && deviceName.equals(other.deviceName)
                && controller.getName()
                .equals(other.controller.getName());
    }
}
