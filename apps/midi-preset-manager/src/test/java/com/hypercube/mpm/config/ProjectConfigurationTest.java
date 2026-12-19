package com.hypercube.mpm.config;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.MapperFeature;
import tools.jackson.databind.SerializationFeature;
import tools.jackson.dataformat.yaml.YAMLMapper;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ProjectConfigurationTest {

    @Test
    void savesAndRestoresPassThroughOutputs() {
        ProjectConfiguration configuration = new ProjectConfiguration();
        configuration.setSelectedInputs(List.of("master"));
        configuration.setSelectedSecondaryOutputs(List.of("DAW"));
        configuration.setSelectedDevicePassThroughOutputs(List.of("editor"));

        YAMLMapper mapper = YAMLMapper.builder()
                .enable(SerializationFeature.ORDER_MAP_ENTRIES_BY_KEYS)
                .disable(MapperFeature.DETECT_PARAMETER_NAMES)
                .build();
        String yaml = mapper.writeValueAsString(configuration);

        ProjectConfiguration parsed = mapper.readValue(yaml, ProjectConfiguration.class);
        assertEquals(List.of("master"), parsed.getSelectedInputs());
        assertEquals(List.of("DAW"), parsed.getSelectedSecondaryOutputs());
        assertEquals(List.of("editor"), parsed.getSelectedDevicePassThroughOutputs());
    }
}
