package com.hypercube.workshop.midiworkshop.api.sysex.manufacturer.kurzweil.files.model.program.segment;

import com.fasterxml.jackson.annotation.JsonGetter;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import com.hypercube.workshop.midiworkshop.api.sysex.manufacturer.kurzweil.files.model.RawData;
import lombok.Getter;
import lombok.Setter;


@Getter
@Setter
@JsonPropertyOrder({"id", "segmentContent", "loEnable", "trans", "tune", "loKey", "hiKey", "vRange", "eSwitch", "flags",
        "moreFlags", "vTrig", "hiEnable", "dlyCtl", "dlyMin", "dlyMax", "xfade"})
public class KFLayerSegment extends KFProgramSegment {
    private int loEnable;
    private int trans;
    private int tune;
    private int loKey;
    private int hiKey;
    private int vRange; // vMax, vMin, vRfu
    private int eSwitch;
    private int flags; // ignRels, ignSust, ignSost, ignSusp, atkHold, susHold
    private int moreFlags; // pwlDis, enbRev, opaque, stereo, channum, keyUp
    private int vTrig; // vt1Level, vt1Sense, vt2Level, vt2Sense
    private int hiEnable;
    private int dlyCtl;
    private int dlyMin;
    private int dlyMax;
    private int xfade;

    public KFLayerSegment(RawData segmentContent, ProgramSegmentIdentifier id) {
        super(segmentContent, id);
    }

    @JsonGetter("vMax")
    public int vMax() {
        return vRange & 0x07;
    }

    @JsonGetter("vMin")
    public int vMin() {
        return (vRange >> 3) & 0x07;
    }

    /**
     * Part number of a Triple: 0 for a normal layer, 1 to 3 for the three layers of a group.
     * The value lives in the 2 reserved bits of {@code vRange}.
     */
    @JsonGetter("triplePart")
    public int triplePart() {
        return (vRange >> 6) & 0x03;
    }
}
