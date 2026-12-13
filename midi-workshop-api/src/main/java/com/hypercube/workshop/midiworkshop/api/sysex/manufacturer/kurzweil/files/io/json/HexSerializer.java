package com.hypercube.workshop.midiworkshop.api.sysex.manufacturer.kurzweil.files.io.json;

import tools.jackson.core.JsonGenerator;
import tools.jackson.databind.ValueSerializer;
import tools.jackson.databind.SerializationContext;

import java.util.HexFormat;

/**
 * Custom Jackson serializer to convert a byte array into a hexadecimal string.
 */
public class HexSerializer extends ValueSerializer<byte[]> {

    @Override
    public void serialize(byte[] value, JsonGenerator gen, SerializationContext serializers) {
        if (value == null) {
            gen.writeNull();
            return;
        }
        String hexString = HexFormat.ofDelimiter(" ")
                .formatHex(value);

        gen.writeString(hexString);
    }
}
