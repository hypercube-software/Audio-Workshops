package com.hypercube.mpm.config;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.MapperFeature;
import tools.jackson.databind.SerializationFeature;
import tools.jackson.dataformat.yaml.YAMLMapper;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ModulationMatrixConfigTest {

    @Test
    void writesAndReadsTheRequestedYamlFormat() {
        ProjectConfiguration configuration = new ProjectConfiguration();
        Map<String, String> modulation = new LinkedHashMap<>();
        modulation.put("Modulation", "FM 1");
        Map<String, String> expression = new LinkedHashMap<>();
        expression.put("Expression", "VCA Attack");
        configuration.setModulationMatrices(List.of(
                new ModulationMatrix("MPK-261", "Micron", List.of(modulation, expression))));

        YAMLMapper mapper = YAMLMapper.builder()
                .enable(SerializationFeature.ORDER_MAP_ENTRIES_BY_KEYS)
                .disable(MapperFeature.DETECT_PARAMETER_NAMES)
                .build();
        String yaml = mapper.writeValueAsString(configuration);

        assertTrue(yaml.contains("modulationMatrices:"), yaml);
        assertTrue(yaml.contains("- sourceDevice: \"MPK-261\""), yaml);
        assertTrue(yaml.contains("targetDevice: \"Micron\""), yaml);
        assertTrue(yaml.contains("mappings:"), yaml);
        assertTrue(yaml.contains("- Modulation: \"FM 1\""), yaml);
        assertTrue(yaml.contains("- Expression: \"VCA Attack\""), yaml);
        assertTrue(yaml.indexOf("sourceDevice:") < yaml.indexOf("targetDevice:"), yaml);
        assertTrue(yaml.indexOf("targetDevice:") < yaml.indexOf("mappings:"), yaml);

        ProjectConfiguration parsed = mapper.readValue(yaml, ProjectConfiguration.class);
        assertNotNull(parsed.getModulationMatrices());
        assertEquals(1, parsed.getModulationMatrices()
                .size());
        ModulationMatrix matrix = parsed.getModulationMatrices()
                .getFirst();
        assertEquals("MPK-261", matrix.getSourceDevice());
        assertEquals("Micron", matrix.getTargetDevice());
        Map<String, String> expected = new LinkedHashMap<>();
        expected.put("Modulation", "FM 1");
        expected.put("Expression", "VCA Attack");
        assertEquals(new ArrayList<>(expected.entrySet()), new ArrayList<>(matrix.asMap()
                .entrySet()));
    }

    @Test
    void writesAndReadsOneToSeveralMappings() {
        ProjectConfiguration configuration = new ProjectConfiguration();
        configuration.setModulationMatrices(List.of(
                new ModulationMatrix("MPK-261", "Micron", List.of(
                        Map.of("Modulation", "FM 1"),
                        Map.of("Modulation", "VCA Attack")))));

        YAMLMapper mapper = YAMLMapper.builder()
                .disable(MapperFeature.DETECT_PARAMETER_NAMES)
                .build();
        String yaml = mapper.writeValueAsString(configuration);

        ProjectConfiguration parsed = mapper.readValue(yaml, ProjectConfiguration.class);
        ModulationMatrix matrix = parsed.getModulationMatrices()
                .getFirst();
        assertEquals(List.of(Map.of("Modulation", "FM 1"), Map.of("Modulation", "VCA Attack")),
                matrix.getMappings());
    }
}
