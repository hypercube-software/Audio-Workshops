package com.hypercube.mpm.config;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MpmSettingsServiceTest {
    @TempDir
    Path tempDir;

    private String previousDataFolder;

    @BeforeEach
    void setUp() {
        previousDataFolder = System.getProperty(MpmDataFolder.PROPERTY_DATA_FOLDER);
        System.setProperty(MpmDataFolder.PROPERTY_DATA_FOLDER, tempDir.toString());
    }

    @AfterEach
    void tearDown() {
        if (previousDataFolder == null) {
            System.clearProperty(MpmDataFolder.PROPERTY_DATA_FOLDER);
        } else {
            System.setProperty(MpmDataFolder.PROPERTY_DATA_FOLDER, previousDataFolder);
        }
    }

    @Test
    void createsTheSettingsFileWithDefaults() {
        MpmSettingsService service = new MpmSettingsService();

        assertTrue(service.isTotalRecallOnStart());
        assertTrue(service.getModulationMatrices()
                .isEmpty());
        assertTrue(Files.isRegularFile(MpmFolders.getSettingsFile()
                .toPath()));
    }

    @Test
    void persistsTotalRecallAndModulationMatrices() throws Exception {
        MpmSettingsService service = new MpmSettingsService();
        service.setTotalRecallOnStart(false);
        service.setModulationMatrices(List.of(
                new ModulationMatrix("MPK-261", "Micron", List.of(Map.of("Modulation", "FM 1")))));
        service.save();

        MpmSettingsService reloaded = new MpmSettingsService();
        assertFalse(reloaded.isTotalRecallOnStart());
        assertEquals(1, reloaded.getModulationMatrices()
                .size());
        ModulationMatrix matrix = reloaded.getModulationMatrices()
                .getFirst();
        assertEquals("MPK-261", matrix.getSourceDevice());
        assertEquals("Micron", matrix.getTargetDevice());
        assertEquals(Map.of("Modulation", "FM 1"), matrix.asMap());
        String yaml = Files.readString(MpmFolders.getSettingsFile()
                .toPath());
        assertTrue(yaml.contains("totalRecallOnStart: false"), yaml);
        assertTrue(yaml.contains("modulationMatrices:"), yaml);
    }

    @Test
    void renameDeviceUpdatesMatricesAndPersists() {
        MpmSettingsService service = new MpmSettingsService();
        service.setModulationMatrices(List.of(
                new ModulationMatrix("Old", "Target", List.of(Map.of("A", "B"))),
                new ModulationMatrix("Target", "Old", List.of(Map.of("C", "D")))));

        service.renameDeviceInMatrices("Old", "New");

        assertEquals("New", service.getModulationMatrices()
                .get(0)
                .getSourceDevice());
        assertEquals("New", service.getModulationMatrices()
                .get(1)
                .getTargetDevice());
        MpmSettingsService reloaded = new MpmSettingsService();
        assertEquals("New", reloaded.getModulationMatrices()
                .get(0)
                .getSourceDevice());
    }

    @Test
    void mergeDevicePreservesOneToSeveralMappings() {
        MpmSettingsService service = new MpmSettingsService();
        service.setModulationMatrices(List.of(
                new ModulationMatrix("Old", "Target", List.of(
                        Map.of("OldCtl", "T1"),
                        Map.of("OldCtl", "T2"))),
                new ModulationMatrix("New", "Target", List.of(
                        Map.of("OtherCtl", "T3")))));

        service.mergeDeviceInMatrices("Old", "New", Map.of("OldCtl", "Renamed"));

        assertEquals(1, service.getModulationMatrices()
                .size());
        ModulationMatrix merged = service.getModulationMatrices()
                .getFirst();
        assertEquals("New", merged.getSourceDevice());
        assertEquals(List.of(Map.of("Renamed", "T1"),
                        Map.of("Renamed", "T2"),
                        Map.of("OtherCtl", "T3")),
                merged.getMappings());
    }
}
