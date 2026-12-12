package com.hypercube.workshop.midiworkshop.api.sysex.yaml.deserializer;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.deser.std.StdDeserializer;
import com.hypercube.workshop.midiworkshop.api.errors.MidiConfigError;
import com.hypercube.workshop.midiworkshop.api.midi.firewall.MidiFirewallRule;

import java.io.IOException;

/**
 * Accept both YAML forms for a firewall rule:
 * <ul>
 *     <li>a plain string, used as both name and pattern</li>
 *     <li>an object with {@code name} and {@code pattern} fields</li>
 * </ul>
 */
public class MidiFirewallRuleDeserializer extends StdDeserializer<MidiFirewallRule> {
    public MidiFirewallRuleDeserializer() {
        super((Class<?>) null);
    }

    @Override
    public MidiFirewallRule deserialize(JsonParser jsonParser, DeserializationContext deserializationContext) throws IOException {
        JsonNode node = jsonParser.getCodec()
                .readTree(jsonParser);
        if (node.isTextual()) {
            return new MidiFirewallRule(null, node.asText());
        }
        if (node.isObject()) {
            String name = node.hasNonNull("name") ? node.get("name")
                    .asText() : null;
            String pattern = node.hasNonNull("pattern") ? node.get("pattern")
                    .asText() : null;
            return new MidiFirewallRule(name, pattern);
        }
        throw new MidiConfigError("Invalid MIDI firewall rule, expected a string or an object: " + node);
    }
}
