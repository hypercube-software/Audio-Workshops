package com.hypercube.workshop.midiworkshop.api.sysex.yaml.deserializer;

import tools.jackson.core.JsonParser;
import tools.jackson.databind.DeserializationContext;
import tools.jackson.databind.deser.std.StdDeserializer;
import com.hypercube.workshop.midiworkshop.api.sysex.macro.CommandMacro;

import java.io.File;

public class CommandMacroDeserializer extends StdDeserializer<CommandMacro> {
    private final File definitionFile;

    public CommandMacroDeserializer(File definitionFile) {
        super(CommandMacro.class);
        this.definitionFile = definitionFile;
    }

    @Override
    public CommandMacro deserialize(JsonParser jsonParser, DeserializationContext deserializationContext) {
        String value = jsonParser.getString();
        return CommandMacro.parse(definitionFile, value);
    }
}
