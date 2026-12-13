package com.hypercube.workshop.midiworkshop.api.sysex.yaml.serializer;

import tools.jackson.core.JsonGenerator;
import tools.jackson.databind.SerializationContext;
import tools.jackson.databind.ser.std.StdSerializer;
import com.hypercube.workshop.midiworkshop.api.presets.MidiPresetCategory;


public class MidiPresetCategorySerializer extends StdSerializer<MidiPresetCategory> {
    public MidiPresetCategorySerializer() {
        super(MidiPresetCategory.class);
    }

    @Override
    public void serialize(MidiPresetCategory midiPresetCategory, JsonGenerator jsonGenerator, SerializationContext serializerProvider) {
        jsonGenerator.writeString(midiPresetCategory.name());
    }
}
