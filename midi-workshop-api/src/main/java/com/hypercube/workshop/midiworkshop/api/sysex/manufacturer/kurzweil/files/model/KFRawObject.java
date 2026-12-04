package com.hypercube.workshop.midiworkshop.api.sysex.manufacturer.kurzweil.files.model;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import com.hypercube.workshop.midiworkshop.api.sysex.manufacturer.kurzweil.KObject;

/**
 * An object whose type has no dedicated model yet.
 * <p>
 * The object name and its raw data are kept, so a bank that mixes known and unknown
 * types can still be read, listed and written back without losing bytes.
 */
@JsonPropertyOrder({"type", "objectId", "name", "data"})
public class KFRawObject extends KFObject {
    public KFRawObject(RawData data, KObject type, String name, int objectId) {
        super(data, type, name, objectId);
    }
}
