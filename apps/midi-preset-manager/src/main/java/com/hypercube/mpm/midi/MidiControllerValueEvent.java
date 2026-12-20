package com.hypercube.mpm.midi;

import com.hypercube.workshop.midiworkshop.api.sysex.library.device.MidiDeviceController;

/**
 * Value produced by a controller mapping when a MIDI message is transformed from a source device
 * to a target device. The values are the source value and the rescaled target value actually sent.
 */
public record MidiControllerValueEvent(
        String sourceDeviceName,
        MidiDeviceController sourceController,
        int sourceValue,
        String targetDeviceName,
        MidiDeviceController targetController,
        int targetValue) {
}
