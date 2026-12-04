package com.hypercube.workshop.midiworkshop.api.sysex.manufacturer.kurzweil.files.model.program.segment;

import com.fasterxml.jackson.annotation.JsonGetter;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import com.hypercube.workshop.midiworkshop.api.sysex.manufacturer.kurzweil.files.model.RawData;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@JsonPropertyOrder({"id", "segmentContent", "subTag", "coarse", "fine", "kScale", "vScale", "control", "range", "depth",
        "minDepth", "maxDepth", "source", "bitfields1", "moreTscr", "bitfields2", "bitfields3"})
public class KFHobbesSegment extends KFProgramSegment {
    private int subTag;
    private int coarse;
    private int fine;
    private int kScale;
    private int vScale;
    private int control;
    private int range;
    private int depth;
    private int minDepth;
    private int maxDepth;
    private int source;
    private int bitfields1; // downShift, filtAlg
    private int moreTscr;
    private int bitfields2; // headRoom, pair, rfu2
    private int bitfields3; // rfu, panMode, pan

    public KFHobbesSegment(RawData segmentContent, ProgramSegmentIdentifier id) {
        super(segmentContent, id);
    }

    /**
     * {@code tscr} byte: downShift in bits 0-1, filtAlg in bits 2-7.
     */
    @JsonGetter("downShift")
    public int downShift() {
        return bitfields1 & 0x03;
    }

    @JsonGetter("filtAlg")
    public int filtAlg() {
        return (bitfields1 >> 2) & 0x3F;
    }

    /**
     * First {@code output} byte: headRoom in bits 0-2, pair in bits 3-4, reserved in bits 5-7.
     */
    @JsonGetter("headRoom")
    public int headRoom() {
        return bitfields2 & 0x07;
    }

    @JsonGetter("pair")
    public int pair() {
        return (bitfields2 >> 3) & 0x03;
    }

    /**
     * Second {@code output} byte: reserved in bits 0-1, panMode in bits 2-3, pan in bits 4-7.
     */
    @JsonGetter("panMode")
    public int panMode() {
        return (bitfields3 >> 2) & 0x03;
    }

    @JsonGetter("pan")
    public int pan() {
        return (bitfields3 >> 4) & 0x0F;
    }
}
