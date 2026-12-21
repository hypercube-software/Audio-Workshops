package com.hypercube.workshop.midiworkshop.api.sysex.library.value;

import com.hypercube.workshop.midiworkshop.api.sysex.library.device.MidiControllerValue;

/**
 * Optional transformation applied to a controller value before it is injected into its SysEx
 * template(s). It is used when a single logical controller must drive parameter values that are
 * not a simple bit split of the controller value.
 */
public interface MidiControllerValueMapper {
    MidiControllerValue map(MidiControllerValue value);
}
