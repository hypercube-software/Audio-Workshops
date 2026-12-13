package com.hypercube.workshop.midiworkshop.api.sysex.yaml.deserializer;

import tools.jackson.core.JsonParser;
import tools.jackson.databind.DeserializationContext;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.deser.std.StdDeserializer;
import com.hypercube.workshop.midiworkshop.api.errors.MidiConfigError;
import com.hypercube.workshop.midiworkshop.api.midi.firewall.MidiFirewallRule;


/**
 * Accept both YAML forms for a firewall rule:
 * <ul>
 *     <li>a plain string, used as both name and pattern</li>
 *     <li>an object with {@code name} and {@code pattern} fields</li>
 * </ul>
 */
public class MidiFirewallRuleDeserializer extends StdDeserializer<MidiFirewallRule> {
    public MidiFirewallRuleDeserializer() {
        super(MidiFirewallRule.class);
    }

    @Override
    public MidiFirewallRule deserialize(JsonParser jsonParser, DeserializationContext deserializationContext) {
        JsonNode node = jsonParser.readValueAsTree();
        if (node.isTextual()) {
            return new MidiFirewallRule(null, node.asString());
        }
        if (node.isObject()) {
            String name = node.hasNonNull("name") ? node.get("name")
                    .asString() : null;
            String pattern = node.hasNonNull("pattern") ? node.get("pattern")
                    .asString() : null;
            return new MidiFirewallRule(name, pattern);
        }
        throw new MidiConfigError("Invalid MIDI firewall rule, expected a string or an object: " + node);
    }
}
