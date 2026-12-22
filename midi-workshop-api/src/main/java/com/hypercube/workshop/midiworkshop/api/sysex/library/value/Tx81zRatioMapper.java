package com.hypercube.workshop.midiworkshop.api.sysex.library.value;

import com.hypercube.workshop.midiworkshop.api.errors.MidiConfigError;
import com.hypercube.workshop.midiworkshop.api.sysex.library.device.MidiControllerValue;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Maps a sorted TX-81z frequency ratio index (0..991) to the coarse (CRS, VCED) and fine (FIN,
 * ACED) parameters of the instrument.
 * <p>The TX-81z has 64 coarse values, sorted from the 4 base ratio series
 * {@code 1, sqrt(2), pi/2, sqrt(3)} multiplied by {@code 0.5, 1, 2, ..., 15}. Each coarse value
 * belongs to one of these series and the fine value subdivides the next step of that series in
 * 16 steps (8 steps only for the 4 coarse values below 1.00, whose fine values 8..15 are invalid).
 * The 992 valid pairs are sorted by actual hardware ratio so that the index can be used as one
 * smooth global ratio control.</p>
 */
public class Tx81zRatioMapper implements MidiControllerValueMapper {
    public static final int RATIO_COUNT = 992;
    /**
     * Displayed base ratios of the TX-81z coarse table. The instrument orders its 64 coarse
     * parameters by these truncated values (for instance 10 * 1.41 = 14.10 comes before
     * 9 * 1.57 = 14.13). This order defines the CRS parameter values sent to the instrument.
     */
    private static final double[] DISPLAY_BASE_RATIOS = {1.00, 1.41, 1.57, 1.73};
    /**
     * Actual frequency factors of the 4 detune 2 series measured on the TX-81z. The chip uses
     * fixed phase-step approximations of sqrt(2), pi/2 and sqrt(3); the displayed bases above are
     * only labels and must not be used to sort the 992 ratios.
     */
    private static final double[] HARDWARE_BASE_RATIOS = {1.00, 1.41414606, 1.56933438, 1.73130436};
    private static final List<Ratio> RATIOS = buildRatios();

    private record Coarse(double displayRatio, double multiplier, int base) {
    }

    private record Ratio(double ratio, int coarse, int fine) {
    }

    public Tx81zRatioMapper() {
    }

    @Override
    public MidiControllerValue map(MidiControllerValue value) {
        int index = value.to32BitsUnsignedValue();
        if (index < 0 || index >= RATIOS.size()) {
            throw new MidiConfigError("Invalid TX-81z frequency ratio index %d (expected 0..%d)"
                    .formatted(index, RATIOS.size() - 1));
        }
        Ratio ratio = RATIOS.get(index);
        return new MidiControllerValue(ratio.coarse(), ratio.fine());
    }

    /**
     * Map a normalized source position to the closest available ratio index. The ratio is
     * interpolated logarithmically between the smallest and largest entries of the table, then
     * the nearest ratio is selected in logarithmic space. A linear rescale on the sorted index
     * would jump over several sparse low-end entries on the first step of a coarse controller.
     */
    @Override
    public MidiControllerValue rescale(double normalizedValue, int minValue, int maxValue) {
        double clamped = Math.max(0.0, Math.min(1.0, normalizedValue));
        double firstRatio = RATIOS.getFirst()
                .ratio();
        double lastRatio = RATIOS.getLast()
                .ratio();
        double targetRatio = firstRatio * Math.pow(lastRatio / firstRatio, clamped);
        int closestIndex = 0;
        double closestLogDistance = Double.MAX_VALUE;
        for (int index = 0; index < RATIOS.size(); index++) {
            double logDistance = Math.abs(Math.log(RATIOS.get(index)
                    .ratio() / targetRatio));
            if (logDistance < closestLogDistance) {
                closestLogDistance = logDistance;
                closestIndex = index;
            }
        }
        return MidiControllerValue.from32BitsSignedValue(closestIndex);
    }

    private static List<Ratio> buildRatios() {
        List<Coarse> coarseValues = new ArrayList<>(64);
        for (int multiplierIndex = 0; multiplierIndex < 16; multiplierIndex++) {
            double multiplier = multiplierIndex == 0 ? 0.5 : multiplierIndex;
            for (int baseIndex = 0; baseIndex < DISPLAY_BASE_RATIOS.length; baseIndex++) {
                coarseValues.add(new Coarse(multiplier * DISPLAY_BASE_RATIOS[baseIndex], multiplier, baseIndex));
            }
        }
        coarseValues.sort(Comparator.comparingDouble(Coarse::displayRatio)
                .thenComparingInt(Coarse::base)
                .thenComparingDouble(Coarse::multiplier));

        List<Ratio> ratios = new ArrayList<>(RATIO_COUNT);
        for (int coarse = 0; coarse < coarseValues.size(); coarse++) {
            Coarse coarseValue = coarseValues.get(coarse);
            double base = HARDWARE_BASE_RATIOS[coarseValue.base()];
            int maxFine = coarse < 4 ? 7 : 15;
            for (int fine = 0; fine <= maxFine; fine++) {
                double ratio = (coarseValue.multiplier() + fine / 16.0) * base;
                ratios.add(new Ratio(ratio, coarse, fine));
            }
        }
        ratios.sort(Comparator.comparingDouble(Ratio::ratio)
                .thenComparingInt(Ratio::coarse)
                .thenComparingInt(Ratio::fine));
        if (ratios.size() != RATIO_COUNT) {
            throw new IllegalStateException("Unexpected TX-81z ratio count: " + ratios.size());
        }
        return List.copyOf(ratios);
    }
}
