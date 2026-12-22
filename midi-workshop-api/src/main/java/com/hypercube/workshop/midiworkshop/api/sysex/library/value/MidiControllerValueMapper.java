package com.hypercube.workshop.midiworkshop.api.sysex.library.value;

import com.hypercube.workshop.midiworkshop.api.sysex.library.device.MidiControllerValue;

/**
 * Optional transformation applied to a controller value before it is injected into its SysEx
 * template(s). It is used when a single logical controller must drive parameter values that are
 * not a simple bit split of the controller value.
 * <p>{@link #rescale(double, int, int)} also lets a mapper control how a normalized source
 * position is converted to its controller value. The default implementation is linear, which
 * preserves the standard behavior for every mapper that only needs {@link #map(MidiControllerValue)}.</p>
 */
public interface MidiControllerValueMapper {
    MidiControllerValue map(MidiControllerValue value);

    /**
     * Convert a normalized source position into a controller value.
     *
     * @param normalizedValue source position in {@code [0, 1]}
     * @param minValue        minimum controller value
     * @param maxValue        maximum controller value
     * @return the controller value, before {@link #map(MidiControllerValue)} is applied
     */
    default MidiControllerValue rescale(double normalizedValue, int minValue, int maxValue) {
        double clamped = Math.max(0.0, Math.min(1.0, normalizedValue));
        int value = (int) Math.round(minValue + clamped * (maxValue - minValue));
        value = Math.max(minValue, Math.min(maxValue, value));
        return MidiControllerValue.from32BitsSignedValue(value);
    }
}
