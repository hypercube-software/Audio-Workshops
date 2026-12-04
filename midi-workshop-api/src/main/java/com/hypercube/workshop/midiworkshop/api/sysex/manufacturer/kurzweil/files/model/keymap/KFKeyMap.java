package com.hypercube.workshop.midiworkshop.api.sysex.manufacturer.kurzweil.files.model.keymap;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import com.hypercube.workshop.midiworkshop.api.sysex.manufacturer.kurzweil.KObject;
import com.hypercube.workshop.midiworkshop.api.sysex.manufacturer.kurzweil.files.model.KFObject;
import com.hypercube.workshop.midiworkshop.api.sysex.manufacturer.kurzweil.files.model.RawData;
import com.hypercube.workshop.midiworkshop.api.sysex.manufacturer.kurzweil.files.model.soundblock.KFSoundBlock;
import lombok.Getter;
import lombok.Setter;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * <pre>
 * typedef	struct	{
 * 	word	block;		// sound block ID
 * 	word	method;		// method
 * 	word	pitch;		// base pitch
 * 	word	cents;		// cents/entry
 * 	word	nelem;		// # entries
 * 	word	esize;		// entry size
 * 	word	level[8];	// offset to timbre level arrays
 * } pitchMap;
 * </pre>
 */
@Getter
@Setter
@JsonPropertyOrder({"type", "objectId", "name", "data", "block", "method", "mask", "pitch", "cents", "nelem", "esize", "level", "entries"})
public class KFKeyMap extends KFObject {
    /**
     * sound block ID
     */
    private int block;
    /**
     * Method bits:
     * - 0x10: 2-byte tuning
     * - 0x08: 1-byte tuning
     * - 0x04: volume adjust
     * - 0x02: sample ID
     * - 0x01: subsample number
     * <p>
     * A keymap read via MIDI contains all fields, so method is 0x17 (23). A keymap stored in a
     * file only carries the fields it uses: the 11 values 0x01, 0x03, 0x05, 0x07, 0x09, 0x0B,
     * 0x0D, 0x0F, 0x11, 0x15 and 0x17 all occur in the factory bank.
     */
    private int method;
    private Set<KeyMapMask> mask = new HashSet<>();
    private int pitch;
    private int cents;
    /**
     * Number of entries per level
     */
    private int nelem;
    private int esize;
    private int[] level = new int[8];
    private List<KeyMapEntry> entries = new ArrayList<>();

    public KFKeyMap(RawData data, String name, int objectId) {
        super(data, KObject.KEYMAP, name, objectId);
    }

    public void setMethod(int method) {
        this.method = method;
        updateMask();
    }

    public void updateMask() {
        mask.clear();
        for (KeyMapMask m : KeyMapMask.values()) {
            if ((method & m.getMask()) != 0) {
                mask.add(m);
            }
        }
    }

    /**
     * Size of an entry as implied by the method bits. The stored esize field matches this value
     * on every keymap of the factory bank.
     */
    @JsonIgnore
    public int computedEntrySize() {
        int size = 1; // root
        if ((method & KeyMapMask.SAMPLE_ID.getMask()) != 0) {
            size += 2;
        }
        if ((method & KeyMapMask.VOLUME_ATTEN.getMask()) != 0) {
            size += 1;
        }
        if ((method & KeyMapMask.TUNING_BYTE.getMask()) != 0) {
            size += 1;
        }
        if ((method & KeyMapMask.TUNING_SHORT.getMask()) != 0) {
            size += 2;
        }
        return size;
    }

    /**
     * A level offset is relative to its own word, not to level[0]:
     * start = 0x0C + 2 * index + level[index].
     */
    @JsonIgnore
    public int levelTableOffset(int index) {
        return 0x0C + 2 * index + level[index];
    }

    public boolean containsSampleBlock(KFSoundBlock sample) {
        return entries.stream()
                .anyMatch(e -> e.getSblk() == sample.getObjectId());
    }
}
