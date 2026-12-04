package com.hypercube.workshop.midiworkshop.api.sysex.manufacturer.kurzweil.files.model.program.segment;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;

import java.util.Arrays;
import java.util.Optional;

@JsonPropertyOrder({"type", "instanceId", "rawValue"})
public record ProgramSegmentIdentifier(int rawValue,
                                       ProgramSegmentType type,
                                       int instanceId) {
    public static Optional<ProgramSegmentIdentifier> fromTag(int rawTag) {
        var tags = Arrays.stream(ProgramSegmentType.values())
                .sorted((o1, o2) -> Integer.compare(o1.getTag(), o2.getTag()))
                .toList();

        for (int i = 0; i < tags.size() - 1; i++) {
            ProgramSegmentType current = tags.get(i);
            ProgramSegmentType next = tags.get(i + 1);
            int base = current.getTag();
            int high = lastTagOf(current);
            if (rawTag >= base && rawTag <= high) {
                int instanceId = rawTag - base;
                return Optional.of(new ProgramSegmentIdentifier(rawTag, current, instanceId));
            }
            // A tag between the last instance and the next base tag is not defined: stop instead
            // of reading it as one more instance of the previous type.
            if (rawTag > high && rawTag < next.getTag()) {
                return Optional.empty();
            }
        }
        return Optional.empty();
    }

    /**
     * Last tag of the instance range of a segment type. The ranges are the ones documented in
     * {@code segtag.h}: 2 ASR, 2 LFO, 4 FCN, 3 ENV, 4 HOBBES, 1 FX_PART.
     */
    private static int lastTagOf(ProgramSegmentType type) {
        return switch (type) {
            case ASRSEGTAG -> 0x11;
            case LFOSEGTAG -> 0x15;
            case FCNSEGTAG -> 0x1B;
            case ENVSEGTAG -> 0x23;
            case HOBSEGTAG -> 0x53;
            case FXPTSEGTAG -> 0x69;
            default -> type.getTag();
        };
    }
}
