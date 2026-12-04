package com.hypercube.workshop.midiworkshop.api.sysex.manufacturer.kurzweil.files.model.soundblock;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

/**
 * An expansion envelope of a sound block header.
 * <p>
 * The envelope is a variable list of 4-byte segments. Each segment holds a signed 16-bit rate
 * and a signed 16-bit level. The list ends with a sentinel: level is 0 and rate is strongly
 * negative. A normal release segment has level 0 but a rate close to 0, so the rate is what
 * marks the end of the envelope.
 * <p>
 * The 68k code only resolves the {@code env1}/{@code env2} offsets; the DSP consumes the
 * segments. Their time and amplitude units are therefore not defined by the file format.
 */
@Getter
@Setter
public class KFSoundBlockEnvelope {
    /**
     * Absolute offset of the first segment in the object data.
     */
    private int offset;
    private List<Segment> segments = new ArrayList<>();

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Segment {
        private int rate;
        private int level;
    }
}
