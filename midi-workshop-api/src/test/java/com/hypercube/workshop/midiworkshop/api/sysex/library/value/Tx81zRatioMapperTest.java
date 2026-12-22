package com.hypercube.workshop.midiworkshop.api.sysex.library.value;

import com.hypercube.workshop.midiworkshop.api.errors.MidiConfigError;
import com.hypercube.workshop.midiworkshop.api.sysex.library.device.ControllerValueType;
import com.hypercube.workshop.midiworkshop.api.sysex.library.device.MidiControllerValue;
import com.hypercube.workshop.midiworkshop.api.sysex.library.device.MidiDeviceController;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class Tx81zRatioMapperTest {
    private final Tx81zRatioMapper mapper = new Tx81zRatioMapper();

    @Test
    void mapsTheSortedRatioIndexToCoarseAndFine() {
        assertValue(0, 0, 0);
        assertValue(1, 0, 1);
        assertValue(6, 2, 0);
        assertValue(7, 1, 1);
        assertValue(9, 3, 0);
        assertValue(10, 0, 6);
        assertValue(11, 2, 1);
        assertValue(12, 1, 2);
        assertValue(39, 4, 8);
        assertValue(40, 5, 1);
        assertValue(991, 63, 15);
    }

    @Test
    void coversAll992ValidRatioIndexesWithoutDuplicates() {
        java.util.Set<Integer> expected = new java.util.HashSet<>();
        for (int coarse = 0; coarse < 64; coarse++) {
            int maxFine = coarse < 4 ? 7 : 15;
            for (int fine = 0; fine <= maxFine; fine++) {
                expected.add((coarse << 4) | fine);
            }
        }
        java.util.Set<Integer> actual = new java.util.HashSet<>();
        for (int index = 0; index < Tx81zRatioMapper.RATIO_COUNT; index++) {
            MidiControllerValue value = mapper.map(MidiControllerValue.from32BitsSignedValue(index));
            actual.add((value.msb() << 4) | value.lsb());
        }
        assertEquals(expected, actual);
    }

    @Test
    void rejectsOutOfRangeIndex() {
        assertThrows(MidiConfigError.class, () -> mapper.map(MidiControllerValue.from32BitsSignedValue(992)));
    }

    @Test
    void rescalesNormalizedSourcePositionWithLogarithmicRatioSteps() {
        assertEquals(0, rescaleIndex(0.0));
        // First step of an 8-bit Summit pot: 64 / 16320 = 1 / 255.
        assertEquals(0, rescaleIndex(64.0 / 16320.0));
        // The first ratio change happens around the fourth source step.
        assertEquals(0, rescaleIndex(3.0 / 255.0));
        assertEquals(1, rescaleIndex(4.0 / 255.0));
        assertEquals(Tx81zRatioMapper.RATIO_COUNT - 1, rescaleIndex(1.0));
        assertEquals(0, rescaleIndex(-1.0));
        assertEquals(Tx81zRatioMapper.RATIO_COUNT - 1, rescaleIndex(2.0));
    }

    @Test
    void rescalingAllEightBitPotStepsIsMonotonic() {
        int previousIndex = -1;
        for (int step = 0; step <= 255; step++) {
            int index = rescaleIndex(step / 255.0);
            org.junit.jupiter.api.Assertions.assertTrue(index >= previousIndex,
                    "index must not decrease at step " + step + ": " + previousIndex + " -> " + index);
            previousIndex = index;
        }
        assertEquals(Tx81zRatioMapper.RATIO_COUNT - 1, previousIndex);
    }

    @Test
    void parsesAndPersistsTheMapperInControllerDefinitions() {
        MidiDeviceController controller = MidiDeviceController.of(
                "RatioParam($0B,$02,msb,lsb) | OP4 Frequency Ratio | SYSEX | 0 | 991 | Tx81zRatioMapper");
        assertNotNull(controller.getValueMapper());
        assertEquals("RatioParam($0B,$02,msb,lsb) | OP4 Frequency Ratio | SYSEX | 0 | 991 | Tx81zRatioMapper",
                controller.toDefinition());
        MidiDeviceController renamed = controller.withName("Ratio");
        assertEquals("RatioParam($0B,$02,msb,lsb) | Ratio | SYSEX | 0 | 991 | Tx81zRatioMapper",
                renamed.toDefinition());
    }

    private void assertValue(int index, int coarse, int fine) {
        MidiControllerValue value = mapper.map(MidiControllerValue.from32BitsSignedValue(index));
        assertEquals(coarse, value.msb());
        assertEquals(fine, value.lsb());
    }

    private int rescaleIndex(double normalizedValue) {
        return mapper.rescale(normalizedValue, 0, Tx81zRatioMapper.RATIO_COUNT - 1)
                .to32BitsUnsignedValue();
    }
}
