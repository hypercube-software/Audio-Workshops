package com.hypercube.mpm.config;

import com.hypercube.mpm.model.DeviceStateId;
import com.hypercube.mpm.model.Patch;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.MapperFeature;
import tools.jackson.databind.SerializationFeature;
import tools.jackson.dataformat.yaml.YAMLMapper;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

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

    @Test
    void renameDeviceUpdatesEveryProjectReference() {
        ProjectConfiguration configuration = new ProjectConfiguration();
        configuration.setSelectedOutput("Old");
        configuration.setSelectedInputs(List.of("Old", "Other"));
        configuration.setSelectedSecondaryOutputs(List.of("Old"));
        configuration.setSelectedDevicePassThroughOutputs(List.of("Old"));
        Patch patch = new Patch(null, "Old", "Voice", "Bank", "Patch", "Category", "01", null, 0, 0);
        configuration.setSelectedPatches(new java.util.ArrayList<>(List.of(patch)));
        configuration.setModulationMatrices(new java.util.ArrayList<>(List.of(
                new ModulationMatrix("Old", "Other", List.of(java.util.Map.of("A", "B"))),
                new ModulationMatrix("Other", "Old", List.of(java.util.Map.of("C", "D"))))));

        configuration.renameDevice("Old", "New");

        assertEquals("New", configuration.getSelectedOutput());
        assertEquals(List.of("New", "Other"), configuration.getSelectedInputs());
        assertEquals(List.of("New"), configuration.getSelectedSecondaryOutputs());
        assertEquals(List.of("New"), configuration.getSelectedDevicePassThroughOutputs());
        assertEquals("New", configuration.getSelectedPatches()
                .getFirst()
                .getDevice());
        assertEquals("New", configuration.getModulationMatrices()
                .get(0)
                .getSourceDevice());
        assertEquals("New", configuration.getModulationMatrices()
                .get(1)
                .getTargetDevice());
        // The YAML serializer uses the shared list indentation.
        String yaml = MpmYaml.builder()
                .build()
                .writeValueAsString(configuration);
        assertTrue(yaml.contains("selectedInputs:\n  - \"New\""));
    }

    @Test
    void mergeDevicePreservesOneToSeveralMappings() {
        ProjectConfiguration configuration = new ProjectConfiguration();
        configuration.setModulationMatrices(new java.util.ArrayList<>(List.of(
                new ModulationMatrix("Old", "Target", List.of(
                        java.util.Map.of("OldCtl", "T1"),
                        java.util.Map.of("OldCtl", "T2"))),
                new ModulationMatrix("New", "Target", List.of(
                        java.util.Map.of("OtherCtl", "T3"))))));

        configuration.mergeDevice("Old", "New", java.util.Map.of("OldCtl", "Renamed"));

        assertEquals(1, configuration.getModulationMatrices()
                .size());
        ModulationMatrix merged = configuration.getModulationMatrices()
                .getFirst();
        assertEquals("New", merged.getSourceDevice());
        assertEquals(List.of(java.util.Map.of("Renamed", "T1"),
                        java.util.Map.of("Renamed", "T2"),
                        java.util.Map.of("OtherCtl", "T3")),
                merged.getMappings());
    }

    @Test
    void selectingPatchInAnotherModeReplacesPatchFromPreviousMode() {
        ProjectConfiguration configuration = new ProjectConfiguration();
        Patch performance = new Patch(null, "TG-500", "Performance", "Bank", "ME Mars", "Category", "00", null, 0, 0);
        Patch voice = new Patch(null, "TG-500", "Voice", "Bank", "SL_Dist", "Category", "01", null, 0, 0);

        configuration.addSelectedPatchToConfig(performance.getDeviceStateId(), performance, performance.getDevice(), performance.getMode());
        configuration.addSelectedPatchToConfig(voice.getDeviceStateId(), voice, voice.getDevice(), voice.getMode());

        assertEquals(List.of(voice), configuration.getSelectedPatches());
    }

    @Test
    void clearingPatchRemovesItFromSelectedPatches() {
        ProjectConfiguration configuration = new ProjectConfiguration();
        Patch voice = new Patch(null, "TG-500", "Voice", "Bank", "SL_Dist", "Category", "01", null, 0, 0);
        configuration.addSelectedPatchToConfig(voice.getDeviceStateId(), voice, voice.getDevice(), voice.getMode());

        configuration.addSelectedPatchToConfig(new DeviceStateId("TG-500", "Voice", 0), null, null, null);

        assertEquals(List.of(), configuration.getSelectedPatches());
    }
}
