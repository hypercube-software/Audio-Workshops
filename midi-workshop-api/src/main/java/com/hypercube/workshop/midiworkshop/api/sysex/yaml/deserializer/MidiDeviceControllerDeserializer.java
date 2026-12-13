package com.hypercube.workshop.midiworkshop.api.sysex.yaml.deserializer;

import tools.jackson.core.JsonParser;
import tools.jackson.databind.DeserializationContext;
import tools.jackson.databind.deser.std.StdDeserializer;
import com.hypercube.workshop.midiworkshop.api.sysex.library.device.MidiDeviceController;


public class MidiDeviceControllerDeserializer extends StdDeserializer<MidiDeviceController> {

    public MidiDeviceControllerDeserializer() {
        super(MidiDeviceController.class);
    }

    @Override
    public MidiDeviceController deserialize(JsonParser jsonParser, DeserializationContext deserializationContext) {
        String value = jsonParser.getString();
        return MidiDeviceController.of(value);
    }
}
