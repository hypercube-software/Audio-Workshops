package com.hypercube.workshop.midiworkshop.api.sysex.manufacturer.kurzweil.files.io.header;

import com.hypercube.workshop.midiworkshop.api.sysex.manufacturer.kurzweil.files.io.KFDeserializer;
import com.hypercube.workshop.midiworkshop.api.sysex.manufacturer.kurzweil.files.model.RawData;
import com.hypercube.workshop.midiworkshop.api.sysex.manufacturer.kurzweil.files.model.header.KFHeader;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;

/**
 * Reads the 32-byte file header. The old reader stopped after the first 8 bytes and took the
 * field at 0x08 for the sample offset; that field is the sample length of a split file and is
 * not significant for a single file.
 */
public class KFHeaderDeserializer extends KFDeserializer {
    public KFHeader deserialize(RawData data) {
        ByteBuffer buffer = ByteBuffer.wrap(data.getContent());
        buffer.order(ByteOrder.BIG_ENDIAN);
        String magic = readMagic(buffer);
        long length = readUnsignedInt(buffer);
        long sampleLength = readUnsignedInt(buffer);
        long part = readUnsignedInt(buffer);
        long osVersion = readUnsignedInt(buffer);
        long machine = readUnsignedInt(buffer);
        return new KFHeader(data, magic, length, sampleLength, part, osVersion, machine);
    }
}
