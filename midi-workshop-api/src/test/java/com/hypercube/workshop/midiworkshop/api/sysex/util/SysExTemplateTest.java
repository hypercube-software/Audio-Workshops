package com.hypercube.workshop.midiworkshop.api.sysex.util;

import com.hypercube.workshop.midiworkshop.api.errors.MidiConfigError;
import com.hypercube.workshop.midiworkshop.api.sysex.library.device.MidiControllerValue;
import com.hypercube.workshop.midiworkshop.api.sysex.library.io.request.MidiRequest;
import org.junit.jupiter.api.Test;

import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class SysExTemplateTest {

    @Test
    void forgeTemplateWithChecksum() {
        // GIVEN
        SysExTemplate template = SysExTemplate.of(new MidiRequest("Filter Cutoff", "F041104611 0008204A 000000 lsb CK8 F7", null));
        // WHEN
        var actual = template.forgePayload(new MidiControllerValue(0, 13));

        // THEN
        var hexa = IntStream.range(0, actual.length)
                .mapToObj(i -> String.format(" %02X", actual[i]))
                .collect(Collectors.joining())
                .trim();

        assertEquals("F0 41 10 46 11 00 08 20 4A 00 00 00 0D 01 F7", hexa);
    }

    @Test
    void forgeTg500CutoffWithIts14BitParameterAddress() {
        // GIVEN
        SysExTemplate template = SysExTemplate.of(new MidiRequest("Filter Cutoff", "F0 43 10 29 02 00 01 0B 00 lsb F7", null));

        // WHEN
        var actual = template.forgePayload(new MidiControllerValue(0, 46));

        // THEN
        var hexa = IntStream.range(0, actual.length)
                .mapToObj(i -> String.format(" %02X", actual[i]))
                .collect(Collectors.joining())
                .trim();
        assertEquals("F0 43 10 29 02 00 01 0B 00 2E F7", hexa);
    }

    @Test
    void rejectsDataBytesAbove7Bits() {
        // A 14-bit parameter address must be split in 2 bytes of 7 bits: 139 = 01 0B, not 00 8B.
        assertThrows(MidiConfigError.class,
                () -> SysExTemplate.of(new MidiRequest("Invalid Cutoff", "F0 43 10 29 02 00 00 8B 00 2E F7", null)));
    }
}
