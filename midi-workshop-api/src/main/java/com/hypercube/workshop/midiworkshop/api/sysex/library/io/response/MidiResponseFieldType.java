package com.hypercube.workshop.midiworkshop.api.sysex.library.io.response;

public enum MidiResponseFieldType {
    STRING,
    NIBBLE_STRING,
    INTEGER,
    ALESIS_STRING,
    /**
     * E-mu devices store ASCII characters in 14 bit words: one byte per character (bits 0-6),
     * followed by a zero byte (bits 7-13). See the UltraProteus/Morpheus preset dumps.
     */
    EMU_STRING,
    KURZWEIL_STRING,
    CATEGORY
}
