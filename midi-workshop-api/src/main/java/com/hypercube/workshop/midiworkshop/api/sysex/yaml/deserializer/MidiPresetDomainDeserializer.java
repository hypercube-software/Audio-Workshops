package com.hypercube.workshop.midiworkshop.api.sysex.yaml.deserializer;

import tools.jackson.core.JsonParser;
import tools.jackson.databind.DeserializationContext;
import tools.jackson.databind.deser.std.StdDeserializer;
import com.hypercube.workshop.midiworkshop.api.presets.MidiPresetDomain;
import com.hypercube.workshop.midiworkshop.api.sysex.library.device.MidiDeviceDefinition;

import java.io.File;

public class MidiPresetDomainDeserializer extends StdDeserializer<MidiPresetDomain> {
    private final File definitionFile;

    public MidiPresetDomainDeserializer(File definitionFile) {
        super(MidiPresetDomain.class);
        this.definitionFile = definitionFile;
    }

    @Override
    public MidiPresetDomain deserialize(JsonParser jsonParser, DeserializationContext deserializationContext) {
        String value = jsonParser.getString();
        // expand the macro if there is one
        MidiDeviceDefinition midiDeviceDefinition = (MidiDeviceDefinition) jsonParser.streamReadContext()
                .getParent()
                .currentValue();

        return MidiPresetDomain.parse(definitionFile, midiDeviceDefinition, value);
    }
}
