package com.hypercube.mpm.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import tools.jackson.databind.MapperFeature;
import tools.jackson.databind.SerializationFeature;
import tools.jackson.dataformat.yaml.YAMLMapper;

import java.io.File;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Load and persist the global settings stored in {@code mpm-settings.yml}.
 * <p>The file lives next to {@code favorite-patches.yml} in the MPM data folder and holds the
 * application-wide preferences that do not belong to a project: total recall on start, the
 * modulation matrices and the remote access settings.</p>
 */
@Slf4j
@Service
public class MpmSettingsService {
    private MpmSettings settings;
    private boolean loaded;

    public synchronized MpmSettings getSettings() {
        ensureLoaded();
        return settings;
    }

    private void ensureLoaded() {
        if (loaded) {
            return;
        }
        loaded = true;
        File file = MpmFolders.getSettingsFile();
        if (file.exists() && file.length() > 0) {
            var mapper = MpmYaml.builder()
                    .disable(MapperFeature.DETECT_PARAMETER_NAMES)
                    .build();
            try {
                settings = mapper.readValue(file, MpmSettings.class);
            } catch (Exception e) {
                throw new ConfigError("Unable to read " + file.getAbsolutePath(), e);
            }
            if (settings == null) {
                settings = new MpmSettings();
            }
            normalize(settings);
            log.info("MPM settings loaded from {}", file.getAbsolutePath());
        } else {
            settings = new MpmSettings();
            normalize(settings);
            save();
        }
    }

    private void normalize(MpmSettings settings) {
        if (settings.getModulationMatrices() == null) {
            settings.setModulationMatrices(new ArrayList<>());
        }
    }

    public synchronized boolean isTotalRecallOnStart() {
        return getSettings().isTotalRecallOnStart();
    }

    public synchronized void setTotalRecallOnStart(boolean value) {
        getSettings().setTotalRecallOnStart(value);
        save();
    }

    public synchronized List<ModulationMatrix> getModulationMatrices() {
        return new ArrayList<>(getSettings().getModulationMatrices());
    }

    public synchronized void setModulationMatrices(List<ModulationMatrix> modulationMatrices) {
        getSettings().setModulationMatrices(modulationMatrices == null
                ? new ArrayList<>()
                : new ArrayList<>(modulationMatrices));
    }

    public synchronized RemoteAccessSettings getRemoteAccessSettings() {
        return getSettings().getRemoteAccess();
    }

    public synchronized void setRemoteAccessSettings(RemoteAccessSettings remoteAccessSettings) {
        getSettings().setRemoteAccess(remoteAccessSettings);
    }

    public synchronized void save() {
        ensureLoaded();
        File file = MpmFolders.getSettingsFile();
        YAMLMapper mapper = MpmYaml.builder()
                .enable(SerializationFeature.ORDER_MAP_ENTRIES_BY_KEYS)
                .disable(MapperFeature.DETECT_PARAMETER_NAMES)
                .build();
        MpmYaml.writeAtomically(file, mapper, settings);
        log.debug("MPM settings saved to {}", file.getAbsolutePath());
    }

    /**
     * Rename a device in every modulation matrix and persist the settings file.
     */
    public synchronized void renameDeviceInMatrices(String oldName, String newName) {
        if (oldName == null || newName == null || oldName.equals(newName)) {
            return;
        }
        List<ModulationMatrix> matrices = getModulationMatrices();
        boolean changed = false;
        for (ModulationMatrix matrix : matrices) {
            if (oldName.equals(matrix.getSourceDevice())) {
                matrix.setSourceDevice(newName);
                changed = true;
            }
            if (oldName.equals(matrix.getTargetDevice())) {
                matrix.setTargetDevice(newName);
                changed = true;
            }
        }
        if (changed) {
            setModulationMatrices(matrices);
            save();
        }
    }

    /**
     * Merge every reference of {@code sourceName} into {@code targetName} in the modulation matrices.
     * Duplicate matrices for the same source/target pair are merged so the mappings of both devices are kept.
     */
    public synchronized void mergeDeviceInMatrices(String sourceName, String targetName, Map<String, String> controllerRenames) {
        if (sourceName == null || targetName == null || sourceName.equals(targetName)) {
            return;
        }
        List<ModulationMatrix> matrices = getModulationMatrices();
        boolean changed = false;
        for (ModulationMatrix matrix : matrices) {
            if (sourceName.equals(matrix.getSourceDevice())) {
                matrix.setSourceDevice(targetName);
                changed = true;
            }
            if (sourceName.equals(matrix.getTargetDevice())) {
                matrix.setTargetDevice(targetName);
                changed = true;
            }
        }
        Map<String, String> renames = controllerRenames == null ? Map.of() : controllerRenames;
        Map<String, ModulationMatrix> merged = new LinkedHashMap<>();
        for (ModulationMatrix matrix : matrices) {
            String key = matrix.getSourceDevice() + "\u0000" + matrix.getTargetDevice();
            List<Map<String, String>> renamedMappings = new ArrayList<>();
            if (matrix.getMappings() != null) {
                for (Map<String, String> entry : matrix.getMappings()) {
                    if (entry == null) {
                        continue;
                    }
                    entry.forEach((sourceController, targetController) -> {
                        if (sourceController == null || targetController == null) {
                            return;
                        }
                        String mappedSource = targetName.equals(matrix.getSourceDevice())
                                ? renames.getOrDefault(sourceController, sourceController)
                                : sourceController;
                        String mappedTarget = targetName.equals(matrix.getTargetDevice())
                                ? renames.getOrDefault(targetController, targetController)
                                : targetController;
                        addMappingIfAbsent(renamedMappings, mappedSource, mappedTarget);
                    });
                }
            }
            if (!Objects.equals(matrix.getMappings(), renamedMappings)) {
                changed = true;
            }
            matrix.setMappings(renamedMappings);
            ModulationMatrix existing = merged.get(key);
            if (existing == null) {
                merged.put(key, matrix);
            } else {
                changed = true;
                List<Map<String, String>> combined = new ArrayList<>(existing.getMappings() == null
                        ? List.of()
                        : existing.getMappings());
                for (Map<String, String> entry : renamedMappings) {
                    entry.forEach((sourceController, targetController) -> addMappingIfAbsent(combined,
                            sourceController, targetController));
                }
                existing.setMappings(combined);
            }
        }
        if (changed) {
            setModulationMatrices(new ArrayList<>(merged.values()));
            save();
        }
    }

    private static void addMappingIfAbsent(List<Map<String, String>> mappings,
                                           String sourceController,
                                           String targetController) {
        for (Map<String, String> entry : mappings) {
            if (entry == null || entry.size() != 1) {
                continue;
            }
            Map.Entry<String, String> existing = entry.entrySet()
                    .iterator()
                    .next();
            if (Objects.equals(existing.getKey(), sourceController)
                    && Objects.equals(existing.getValue(), targetController)) {
                return;
            }
        }
        Map<String, String> mapping = new LinkedHashMap<>();
        mapping.put(sourceController, targetController);
        mappings.add(mapping);
    }
}
