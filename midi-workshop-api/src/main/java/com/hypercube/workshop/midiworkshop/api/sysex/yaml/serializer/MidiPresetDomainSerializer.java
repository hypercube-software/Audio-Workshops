package com.hypercube.workshop.midiworkshop.api.sysex.yaml.serializer;

import tools.jackson.core.JsonGenerator;
import tools.jackson.databind.SerializationContext;
import tools.jackson.databind.ser.std.StdSerializer;
import com.hypercube.workshop.midiworkshop.api.presets.MidiPresetDomain;

import java.util.stream.Collectors;

public class MidiPresetDomainSerializer extends StdSerializer<MidiPresetDomain> {
    public MidiPresetDomainSerializer() {
        super(MidiPresetDomain.class);
    }

    @Override
    public void serialize(MidiPresetDomain midiPresetDomain, JsonGenerator jsonGenerator, SerializationContext serializerProvider) {
        jsonGenerator.writeString(midiPresetDomain.getRanges()
                .stream()
                .map(r -> "%d-%d".formatted(r.getFrom(), r.getTo()))
                .collect(Collectors.joining(",")));
    }
}
