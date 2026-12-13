package com.hypercube.workshop.midiworkshop.api.sysex.yaml.serializer;

import tools.jackson.core.JsonGenerator;
import tools.jackson.databind.SerializationContext;
import tools.jackson.databind.ser.std.StdSerializer;
import com.hypercube.workshop.midiworkshop.api.sysex.library.device.MidiDevicePreset;


public class MidiDevicePresetSerializer extends StdSerializer<MidiDevicePreset> {
    public MidiDevicePresetSerializer() {
        super(MidiDevicePreset.class);
    }

    @Override
    public void serialize(MidiDevicePreset midiDevicePreset, JsonGenerator jsonGenerator, SerializationContext serializerProvider) {
        if (midiDevicePreset.drumMap()
                .isEmpty()) {
            String definition = "%s | %s | %s".formatted(midiDevicePreset.command(), midiDevicePreset.category(), midiDevicePreset.name());
            jsonGenerator.writeString(definition);
        } else {
            jsonGenerator.writeStartObject();
            jsonGenerator.writeStringProperty("name", midiDevicePreset.name());
            jsonGenerator.writeStringProperty("command", midiDevicePreset.command());
            jsonGenerator.writeStringProperty("category", midiDevicePreset.category());
            jsonGenerator.writePOJOProperty("drumMap", midiDevicePreset.drumMap());
            jsonGenerator.writeEndObject();
        }
    }
}
