package com.hypercube.midi.translator.aot;

import com.hypercube.workshop.midiworkshop.api.aot.ReflectionHintsSupport;
import org.springframework.aot.hint.RuntimeHints;
import org.springframework.aot.hint.RuntimeHintsRegistrar;

/**
 * Registers the configuration model classes deserialized from YAML at runtime.
 */
public class MidiTranslatorRuntimeHints implements RuntimeHintsRegistrar {
    @Override
    public void registerHints(RuntimeHints hints, ClassLoader classLoader) {
        ReflectionHintsSupport.registerPackage(hints, classLoader, "com.hypercube.midi.translator");
    }
}
