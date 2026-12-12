package com.hypercube.workshop.midiworkshop.api.midi.firewall;

import com.hypercube.workshop.midiworkshop.api.errors.MidiConfigError;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MidiFramePatternTest {

    private static byte[] bytes(int... values) {
        byte[] result = new byte[values.length];
        for (int i = 0; i < values.length; i++) {
            result[i] = (byte) values[i];
        }
        return result;
    }

    @Test
    void exactFrame() {
        MidiFramePattern pattern = MidiFramePattern.compile("F0 43 10 4C F7");
        assertTrue(pattern.matches(bytes(0xF0, 0x43, 0x10, 0x4C, 0xF7)));
        assertFalse(pattern.matches(bytes(0xF0, 0x43, 0x11, 0x4C, 0xF7)));
        assertFalse(pattern.matches(bytes(0xF0, 0x43, 0x10, 0x4C)));
    }

    @Test
    void wildcardIgnoresDeviceId() {
        MidiFramePattern pattern = MidiFramePattern.compile("F0 43 ?? 4C F7");
        assertTrue(pattern.matches(bytes(0xF0, 0x43, 0x00, 0x4C, 0xF7)));
        assertTrue(pattern.matches(bytes(0xF0, 0x43, 0x7F, 0x4C, 0xF7)));
        assertFalse(pattern.matches(bytes(0xF0, 0x43, 0x00, 0x4D, 0xF7)));
    }

    @Test
    void nibbleWildcards() {
        MidiFramePattern highNibble = MidiFramePattern.compile("F0 43 1? F7");
        assertTrue(highNibble.matches(bytes(0xF0, 0x43, 0x10, 0xF7)));
        assertTrue(highNibble.matches(bytes(0xF0, 0x43, 0x1F, 0xF7)));
        assertFalse(highNibble.matches(bytes(0xF0, 0x43, 0x20, 0xF7)));

        MidiFramePattern lowNibble = MidiFramePattern.compile("F0 43 ?0 F7");
        assertTrue(lowNibble.matches(bytes(0xF0, 0x43, 0x00, 0xF7)));
        assertTrue(lowNibble.matches(bytes(0xF0, 0x43, 0xF0, 0xF7)));
        assertFalse(lowNibble.matches(bytes(0xF0, 0x43, 0x01, 0xF7)));
    }

    @Test
    void maskableRange() {
        MidiFramePattern pattern = MidiFramePattern.compile("F0 43 [00-7F] F7");
        assertTrue(pattern.matches(bytes(0xF0, 0x43, 0x00, 0xF7)));
        assertTrue(pattern.matches(bytes(0xF0, 0x43, 0x7F, 0xF7)));
        assertFalse(pattern.matches(bytes(0xF0, 0x43, 0x80, 0xF7)));
    }

    @Test
    void nonMaskableRange() {
        MidiFramePattern pattern = MidiFramePattern.compile("F0 43 [10-2F] F7");
        assertTrue(pattern.matches(bytes(0xF0, 0x43, 0x10, 0xF7)));
        assertTrue(pattern.matches(bytes(0xF0, 0x43, 0x1A, 0xF7)));
        assertTrue(pattern.matches(bytes(0xF0, 0x43, 0x2F, 0xF7)));
        assertFalse(pattern.matches(bytes(0xF0, 0x43, 0x0F, 0xF7)));
        assertFalse(pattern.matches(bytes(0xF0, 0x43, 0x30, 0xF7)));
    }

    @Test
    void wildcardSequence() {
        MidiFramePattern suffix = MidiFramePattern.compile("F0 43 ?? * F7");
        assertTrue(suffix.matches(bytes(0xF0, 0x43, 0x10, 0xF7)));
        assertTrue(suffix.matches(bytes(0xF0, 0x43, 0x10, 0x00, 0x01, 0x02, 0xF7)));

        MidiFramePattern prefix = MidiFramePattern.compile("* 43 ?? F7");
        assertTrue(prefix.matches(bytes(0xF0, 0x43, 0x10, 0xF7)));
        assertTrue(prefix.matches(bytes(0x00, 0x01, 0x43, 0x10, 0xF7)));

        MidiFramePattern middle = MidiFramePattern.compile("F0 * 4C F7");
        assertTrue(middle.matches(bytes(0xF0, 0x43, 0x10, 0x4C, 0xF7)));
        assertTrue(middle.matches(bytes(0xF0, 0x4C, 0xF7)));
        // The final literal matches early; the matcher must backtrack to the last star.
        assertTrue(middle.matches(bytes(0xF0, 0x4C, 0x4C, 0xF7)));
    }

    @Test
    void prefixPatternAbsorbsSuffix() {
        MidiFramePattern pattern = MidiFramePattern.compile("F0 07 ?? 78 09 00 64 *");
        assertTrue(pattern.matches(bytes(0xF0, 0x07, 0x00, 0x78, 0x09, 0x00, 0x64)));
        assertTrue(pattern.matches(bytes(0xF0, 0x07, 0x7F, 0x78, 0x09, 0x00, 0x64, 0x00, 0x10, 0xF7)));
        assertFalse(pattern.matches(bytes(0xF0, 0x07, 0x00, 0x78, 0x09, 0x00, 0x65, 0xF7)));
    }

    @Test
    void prefixPatternHandlesLongPayload() {
        MidiFramePattern pattern = MidiFramePattern.compile("F0 07 ?? 78 09 00 64 *");
        byte[] payload = new byte[1_000_000];
        payload[0] = (byte) 0xF0;
        payload[1] = 0x07;
        payload[2] = 0x10;
        payload[3] = 0x78;
        payload[4] = 0x09;
        payload[5] = 0x00;
        payload[6] = 0x64;
        assertTrue(pattern.matches(payload));
    }

    @Test
    void starMatchesEmptyFrame() {
        MidiFramePattern pattern = MidiFramePattern.compile("*");
        assertTrue(pattern.matches(new byte[0]));
        assertTrue(pattern.matches(bytes(0xF0, 0xF7)));
    }

    @Test
    void rejectMalformedPatterns() {
        assertThrows(MidiConfigError.class, () -> MidiFramePattern.compile(""));
        assertThrows(MidiConfigError.class, () -> MidiFramePattern.compile("F0 4 F7"));
        assertThrows(MidiConfigError.class, () -> MidiFramePattern.compile("F0 [10-0F] F7"));
        assertThrows(MidiConfigError.class, () -> MidiFramePattern.compile("F0* F7"));
        assertThrows(MidiConfigError.class, () -> MidiFramePattern.compile("F0 ZZ F7"));
    }

    @Test
    void keepExpressionForDiagnostics() {
        MidiFramePattern pattern = MidiFramePattern.compile("F0 43 ?? F7");
        assertEquals("F0 43 ?? F7", pattern.getExpression());
    }
}
