package com.hypercube.mpm.config;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.hypercube.mpm.model.DeviceState;
import com.hypercube.mpm.model.DeviceStateId;
import com.hypercube.mpm.model.Patch;
import com.hypercube.workshop.midiworkshop.api.MidiPortsManager;
import com.hypercube.workshop.midiworkshop.api.sysex.library.MidiDeviceLibrary;
import lombok.Getter;
import lombok.Setter;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Setter
@Getter
public class ProjectConfiguration {
    private String selectedOutput;
    private List<String> selectedInputs = new ArrayList<>();
    private List<String> selectedSecondaryOutputs = new ArrayList<>();
    private List<String> selectedDevicePassThroughOutputs = new ArrayList<>();
    private boolean totalRecallOnStart = true;

    private List<Patch> selectedPatches = new ArrayList<>();
    private List<ModulationMatrix> modulationMatrices = new ArrayList<>();
    @JsonIgnore
    private MidiDeviceLibrary midiDeviceLibrary;
    @JsonIgnore
    private MidiPortsManager midiPortsManager;

    /**
     * Update every project reference after a user device has been renamed.
     */
    public void renameDevice(String oldName, String newName) {
        if (oldName == null || newName == null || oldName.equals(newName)) {
            return;
        }
        if (oldName.equals(selectedOutput)) {
            selectedOutput = newName;
        }
        selectedInputs = renameInList(selectedInputs, oldName, newName);
        selectedSecondaryOutputs = renameInList(selectedSecondaryOutputs, oldName, newName);
        selectedDevicePassThroughOutputs = renameInList(selectedDevicePassThroughOutputs, oldName, newName);
        if (selectedPatches != null) {
            selectedPatches.stream()
                    .filter(patch -> oldName.equals(patch.getDevice()))
                    .forEach(patch -> patch.setDevice(newName));
        }
        if (modulationMatrices != null) {
            modulationMatrices.forEach(matrix -> {
                if (oldName.equals(matrix.getSourceDevice())) {
                    matrix.setSourceDevice(newName);
                }
                if (oldName.equals(matrix.getTargetDevice())) {
                    matrix.setTargetDevice(newName);
                }
            });
        }
    }

    private List<String> renameInList(List<String> values, String oldName, String newName) {
        if (values == null) {
            return new ArrayList<>();
        }
        return values.stream()
                .map(value -> oldName.equals(value) ? newName : value)
                .collect(Collectors.toCollection(ArrayList::new));
    }

    /**
     * Merge every reference of {@code sourceName} into {@code targetName}. Duplicate modulation
     * matrices for the same source/target pair are merged so the mappings of both devices are kept.
     */
    public void mergeDevice(String sourceName, String targetName) {
        mergeDevice(sourceName, targetName, Map.of());
    }

    public void mergeDevice(String sourceName, String targetName, Map<String, String> controllerRenames) {
        if (sourceName == null || targetName == null || sourceName.equals(targetName)) {
            return;
        }
        renameDevice(sourceName, targetName);
        if (modulationMatrices == null) {
            return;
        }
        Map<String, String> renames = controllerRenames == null ? Map.of() : controllerRenames;
        Map<String, ModulationMatrix> merged = new java.util.LinkedHashMap<>();
        for (ModulationMatrix matrix : modulationMatrices) {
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
            matrix.setMappings(renamedMappings);
            ModulationMatrix existing = merged.get(key);
            if (existing == null) {
                merged.put(key, matrix);
            } else {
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
        modulationMatrices = new ArrayList<>(merged.values());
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
            if (java.util.Objects.equals(existing.getKey(), sourceController)
                    && java.util.Objects.equals(existing.getValue(), targetController)) {
                return;
            }
        }
        Map<String, String> mapping = new java.util.LinkedHashMap<>();
        mapping.put(sourceController, targetController);
        mappings.add(mapping);
    }

    /**
     * If we select a patch from a specific mode whereas another patch was selected in a different mode, then the old one is removed
     */
    public void addSelectedPatchToConfig(DeviceStateId stateId, Patch selectedPatch, String selectedPatchDevice, String selectedPatchMode) {
        if (selectedPatch == null) {
            final List<Patch> list = getSelectedPatches()
                    .stream()
                    .filter(sp -> !sp.getDeviceStateId()
                            .equals(stateId))
                    .collect(Collectors.toList());
            updateAndSortSelectedPatches(list);
            return;
        }
        final List<Patch> list = getSelectedPatches()
                .stream()
                .filter(sp -> (!sp.getDevice()
                        .equals(selectedPatchDevice)) || (
                        sp.getMode()
                                .equals(selectedPatchMode) && !sp.getDeviceStateId()
                                .equals(stateId))
                )
                .collect(Collectors.toList());
        list.add(selectedPatch);
        updateAndSortSelectedPatches(list);
    }

    public void removeSelectedPatches(List<DeviceState> removedStates) {
        final List<Patch> toRemove = removedStates.stream()
                .map(DeviceState::getCurrentPatch)
                .toList();
        final List<Patch> list = getSelectedPatches()
                .stream()
                .filter(sp -> !toRemove.contains(sp))
                .collect(Collectors.toList());
        updateAndSortSelectedPatches(list);
    }

    /**
     * In this way we keep the Yaml config nice to read
     */
    private void updateAndSortSelectedPatches(List<Patch> list) {
        setSelectedPatches(list.stream()
                .sorted(Comparator.comparing(Patch::getDevice)
                        .thenComparing(Patch::getMode)
                        .thenComparing(Patch::getChannel))
                .toList());
    }
}
