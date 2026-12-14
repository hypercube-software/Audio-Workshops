package com.hypercube.mpm.midi;

/**
 * A modulation binding from a source controller to a target controller.
 */
public record ModulationBinding(ModulationParameter source, ModulationParameter target) {
}
