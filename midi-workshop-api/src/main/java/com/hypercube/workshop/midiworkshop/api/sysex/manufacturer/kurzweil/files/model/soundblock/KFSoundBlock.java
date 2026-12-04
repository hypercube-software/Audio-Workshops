package com.hypercube.workshop.midiworkshop.api.sysex.manufacturer.kurzweil.files.model.soundblock;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import com.hypercube.workshop.midiworkshop.api.sysex.manufacturer.kurzweil.KObject;
import com.hypercube.workshop.midiworkshop.api.sysex.manufacturer.kurzweil.files.model.KFObject;
import com.hypercube.workshop.midiworkshop.api.sysex.manufacturer.kurzweil.files.model.RawData;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

/**
 * <pre>
 * soundblock structure
 * typedef struct {
 *   word	base;   // base sfh ID
 *   word	nsfh;   // #of headers -1
 *   word  off;
 *   ubyte sflags;
 *   ubyte unused;
 *   word  copyID;
 *   word  rfu;
 *   SFH   headers[1];
 * } SBLK;
 * </pre>
 */
@Getter
@Setter
@JsonPropertyOrder({"type", "objectId", "name", "data", "base", "nsfh", "off", "sflags", "unused", "copyID", "rfu", "headers"})
public class KFSoundBlock extends KFObject {
    private int base;
    private int nsfh;
    private int off;
    private int sflags;
    private int unused;
    private int copyID;
    private int rfu;
    private List<KFSoundBlockHeader> headers;
    /**
     * Distinct expansion envelopes referenced by the headers. Two headers, or the two envelopes
     * of one header, can point into the same segment list.
     */
    private List<KFSoundBlockEnvelope> envelopes;
    /**
     * Raw bytes of the envelope pool, kept so that a read/write cycle preserves the shared
     * sentinels and the sample names byte for byte.
     */
    @JsonIgnore
    private byte[] envelopeData;

    public KFSoundBlock(RawData data, String name, int objectId, List<KFSoundBlockHeader> headers, List<KFSoundBlockEnvelope> envelopes) {
        super(data, KObject.SOUND_BLOCK, name, objectId);
        this.headers = headers;
        this.envelopes = envelopes;
    }
}
