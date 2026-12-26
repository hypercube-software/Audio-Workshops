package com.hypercube.mpm.config;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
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
import java.util.stream.Collectors;

@Setter
@Getter
@JsonIgnoreProperties(ignoreUnknown = true)
public class ProjectConfiguration {
    private String selectedOutput;
    private List<String> selectedInputs = new ArrayList<>();
    private List<String> selectedSecondaryOutputs = new ArrayList<>();
    private List<String> selectedDevicePassThroughOutputs = new ArrayList<>();

    private List<Patch> selectedPatches = new ArrayList<>();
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
     * Merge every reference of {@code sourceName} into {@code targetName}.
     */
    public void mergeDevice(String sourceName, String targetName) {
        if (sourceName == null || targetName == null || sourceName.equals(targetName)) {
            return;
        }
        renameDevice(sourceName, targetName);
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
