package com.hypercube.workshop.midiworkshop.api.aot;

import org.springframework.aot.hint.RuntimeHints;
import org.springframework.aot.hint.RuntimeHintsRegistrar;

/**
 * Registers the class path resources loaded at runtime through the class loader.
 * <p>
 * Without these hints a GraalVM native image cannot find the preset tables and fails
 * when {@code MidiPresetCrawler} builds the standard presets containers.
 */
public class MidiWorkshopRuntimeHints implements RuntimeHintsRegistrar {
    @Override
    public void registerHints(RuntimeHints hints, ClassLoader classLoader) {
        hints.resources()
                .registerPattern("sc/*.txt")
                .registerPattern("xg/*.txt")
                .registerPattern("kurzweil/*.json")
                .registerPattern("midi/*.mid")
                .registerPattern("Yamaha-voices/*.txt");
        ReflectionHintsSupport.registerPackage(hints, classLoader, "com.hypercube.workshop.midiworkshop.api.sysex.library");
        ReflectionHintsSupport.registerPackage(hints, classLoader, "com.hypercube.workshop.midiworkshop.api.presets");
        ReflectionHintsSupport.registerPackage(hints, classLoader, "com.hypercube.workshop.midiworkshop.api.midi.firewall");
    }
}
