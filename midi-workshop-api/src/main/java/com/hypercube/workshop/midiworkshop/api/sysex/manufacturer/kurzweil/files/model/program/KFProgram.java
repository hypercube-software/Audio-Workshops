package com.hypercube.workshop.midiworkshop.api.sysex.manufacturer.kurzweil.files.model.program;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import com.hypercube.workshop.midiworkshop.api.sysex.manufacturer.kurzweil.KObject;
import com.hypercube.workshop.midiworkshop.api.sysex.manufacturer.kurzweil.files.model.KFObject;
import com.hypercube.workshop.midiworkshop.api.sysex.manufacturer.kurzweil.files.model.RawData;
import com.hypercube.workshop.midiworkshop.api.sysex.manufacturer.kurzweil.files.model.keymap.KFKeyMap;
import com.hypercube.workshop.midiworkshop.api.sysex.manufacturer.kurzweil.files.model.program.segment.*;
import lombok.Getter;
import lombok.Setter;

import java.util.Arrays;
import java.util.List;

/**
 * A program is a sparse list of tagged segments. The order of the K2600 stored form is:
 * <pre>
 * PGM (0x08)
 * EFX (0x0F)
 * FX_ROOT (0x68), FX_PART (0x69) x N
 * LAYER (0x09) x numLayers
 * </pre>
 * The runtime structure declared in {@code progb.h} is not the stored layout: the stream omits
 * every optional segment, so a parser walks the tags and never jumps over a fixed size.
 * <p>
 * The 16-bit {@code pgmb} described here is only the first segment of that stream.
 */
@Getter
@Setter
@JsonPropertyOrder({"type", "objectId", "name", "data", "segmentsStart", "pgm", "asr", "fcn1", "lfo", "fcn2", "efx", "fxrt", "hammseg1", "hammseg2", "hammseg3", "layers"})
public class KFProgram extends KFObject {
    private int segmentsStart;
    private KFProgramCommon pgm;
    private KFAsrSegment asr;
    private KFFcnSegment fcn1;
    private KFLfoSegment lfo;
    private KFFcnSegment fcn2;
    private KFEfxSegment efx;
    private KFFXRootTableSegment fxrt;
    private KFHammSegment1 hammseg1;
    private KFHammSegment2 hammseg2;
    private KFHammSegment3 hammseg3;
    private List<KFLayer> layers;

    public KFProgram(RawData data,
                     String name, int objectId,
                     int segmentsStart) {
        super(data, KObject.PROGRAM, name, objectId);
        this.segmentsStart = segmentsStart;
    }

    @JsonIgnore
    public byte[] getSegmentContent() {
        return Arrays.copyOfRange(data.getContent(), segmentsStart, data.getContent().length);
    }

    /**
     * Format of the program, as stored in the {@code fmt} byte of PGM_COMMON: 1 to 5.
     */
    @JsonIgnore
    public int formatVersion() {
        return pgm == null ? 0 : pgm.getFmt();
    }

    /**
     * A program is a Triple when at least one layer carries a part number in {@code vRange}.
     * The format alone does not tell: format 5 is the runtime/edit format used by every K2600
     * program, and only the {@code vRange} marker identifies a Triple.
     */
    @JsonIgnore
    public boolean isTriple() {
        return layers != null && layers.stream()
                .map(KFLayer::getLyr)
                .anyMatch(lyr -> lyr != null && lyr.triplePart() != 0);
    }

    public boolean containsKeyMap(KFKeyMap keymap) {
        return getLayers()
                .stream()
                .anyMatch(l -> l.getCseg()
                        .getKeymap() == keymap.getObjectId() || l.getCseg()
                        .getSkeymap() == keymap.getObjectId());
    }
}
