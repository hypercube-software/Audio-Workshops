package com.hypercube.workshop.midiworkshop.api.midi.firewall;

import tools.jackson.databind.MapperFeature;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.module.SimpleModule;
import tools.jackson.dataformat.yaml.YAMLMapper;
import com.hypercube.workshop.midiworkshop.api.sysex.yaml.deserializer.MidiFirewallRuleDeserializer;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MidiFirewallTest {

    private static byte[] bytes(int... values) {
        byte[] result = new byte[values.length];
        for (int i = 0; i < values.length; i++) {
            result[i] = (byte) values[i];
        }
        return result;
    }

    private static ObjectMapper yamlMapper() {
        SimpleModule module = new SimpleModule();
        module.addDeserializer(MidiFirewallRule.class, new MidiFirewallRuleDeserializer());
        return YAMLMapper.builder()
                .addModule(module)
                .disable(MapperFeature.DETECT_PARAMETER_NAMES)
                .build();
    }

    @Test
    void inactiveFirewallAllowsEverything() {
        assertFalse(MidiFirewall.INACTIVE.isEnabled());
        assertTrue(MidiFirewall.INACTIVE.match(bytes(0xF0, 0xF7))
                .isEmpty());
    }

    @Test
    void denyRuleMatchesAndReportsItsName() {
        MidiFirewall firewall = new MidiFirewall(List.of(
                new MidiFirewallRule("Firmware update", "F0 43 ?? 7F 00 00 0A * F7")));

        Optional<MidiFirewallRule> matched = firewall.match(bytes(0xF0, 0x43, 0x10, 0x7F, 0x00, 0x00, 0x0A, 0x01, 0x02, 0xF7));
        assertTrue(matched.isPresent());
        assertEquals("Firmware update", matched.get()
                .getName());
        assertTrue(firewall.match(bytes(0xF0, 0x43, 0x10, 0x7F, 0x00, 0x00, 0x0B, 0xF7))
                .isEmpty());
    }

    @Test
    void parseObjectRulesFromYaml() throws Exception {
        String yaml = """
                - name: "Firmware update"
                  pattern: "F0 43 ?? 7F 00 00 0A * F7"
                """;
        MidiFirewall firewall = yamlMapper().readValue(yaml, MidiFirewall.class);
        assertTrue(firewall.isEnabled());
        assertEquals(1, firewall.getRules()
                .size());
        assertTrue(firewall.match(bytes(0xF0, 0x43, 0x10, 0x7F, 0x00, 0x00, 0x0A, 0xF7))
                .isPresent());
    }

    @Test
    void parseStringRulesFromYaml() throws Exception {
        String yaml = """
                - "F0 43 ?? 7F 00 00 0B F7"
                """;
        MidiFirewall firewall = yamlMapper().readValue(yaml, MidiFirewall.class);
        assertTrue(firewall.isEnabled());
        assertEquals("F0 43 ?? 7F 00 00 0B F7", firewall.getRules()
                .getFirst()
                .getName());
        assertTrue(firewall.match(bytes(0xF0, 0x43, 0x10, 0x7F, 0x00, 0x00, 0x0B, 0xF7))
                .isPresent());
    }

    @Test
    void mergeKeepsBaseAndUserRules() {
        MidiFirewall base = new MidiFirewall(List.of(
                new MidiFirewallRule("base", "F0 01 F7")));
        MidiFirewall user = new MidiFirewall(List.of(
                new MidiFirewallRule("user", "F0 02 F7")));

        MidiFirewall merged = MidiFirewall.merge(base, user);

        assertEquals(2, merged.getRules()
                .size());
        assertTrue(merged.match(bytes(0xF0, 0x01, 0xF7))
                .isPresent());
        assertTrue(merged.match(bytes(0xF0, 0x02, 0xF7))
                .isPresent());
    }
}
