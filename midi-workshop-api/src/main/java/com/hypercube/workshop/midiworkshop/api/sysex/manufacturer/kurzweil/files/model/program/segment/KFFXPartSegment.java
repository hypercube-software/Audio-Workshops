package com.hypercube.workshop.midiworkshop.api.sysex.manufacturer.kurzweil.files.model.program.segment;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import com.hypercube.workshop.midiworkshop.api.sysex.manufacturer.kurzweil.files.model.RawData;
import lombok.Getter;
import lombok.Setter;

/**
 * <pre>
 * typedef struct {
 * 	byte	tag;	// = fxptSegTag
 * 	byte	num;	// which slot #
 * 	byte	strip;
 * 	byte	param;	// which param #
 * 	byte	adjust;
 * 	byte	source;
 * 	byte	depth;
 * 	byte	rfu;
 * } fxptb;
 *
 * </pre>
 */
@Getter
@Setter
@JsonPropertyOrder({"id", "segmentContent", "num", "strip", "param", "adjust", "source", "depth", "rfu"})
public class KFFXPartSegment extends KFProgramSegment {
    private int num;
    /**
     * 4-bit mask of the strips inside the preset or the algorithm, not an index: the factory
     * bank holds the values 0x01, 0x03, 0x05, 0x07, 0x09, 0x0A, 0x0B, 0x0C, 0x0D and 0x0E.
     * It does not select the buses of the STUDIO.
     */
    private int strip;
    private int param;
    private int adjust;
    private int source;
    private int depth;
    private int rfu;

    public KFFXPartSegment(RawData segmentContent, ProgramSegmentIdentifier id) {
        super(segmentContent, id);
    }
}
