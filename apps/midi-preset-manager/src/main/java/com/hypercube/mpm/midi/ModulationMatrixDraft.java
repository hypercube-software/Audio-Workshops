package com.hypercube.mpm.midi;

import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Plain modulation matrix data exchanged between the service and the JavaFX ViewModel.
 * <p>The ViewModel is a separate observable model bound to the dialog controls; this record is the
 * domain representation used to load the configuration and to save the edited draft.</p>
 * <p>{@code sourceDevices}/{@code targetDevices} list every eligible device, including devices
 * without declared controllers. {@code rawInputDevices} maps a device name created during MIDI
 * learn to the raw MIDI input port it listens to.</p>
 */
public record ModulationMatrixDraft(
        List<ModulationParameter> sourceParameters,
        List<ModulationParameter> targetParameters,
        List<ModulationBinding> bindings,
        Set<String> sourceDevices,
        Set<String> targetDevices,
        Map<String, String> rawInputDevices,
        ModulationMatrixKind kind) {

    public ModulationMatrixDraft {
        sourceParameters = sourceParameters == null ? List.of() : List.copyOf(sourceParameters);
        targetParameters = targetParameters == null ? List.of() : List.copyOf(targetParameters);
        bindings = bindings == null ? List.of() : List.copyOf(bindings);
        sourceDevices = sourceDevices == null ? Set.of() : Set.copyOf(sourceDevices);
        targetDevices = targetDevices == null ? Set.of() : Set.copyOf(targetDevices);
        rawInputDevices = rawInputDevices == null ? Map.of() : Map.copyOf(rawInputDevices);
        kind = kind == null ? ModulationMatrixKind.INPUTS : kind;
    }

    public ModulationMatrixDraft(List<ModulationParameter> sourceParameters,
                                 List<ModulationParameter> targetParameters,
                                 List<ModulationBinding> bindings,
                                 Set<String> sourceDevices,
                                 Set<String> targetDevices,
                                 Map<String, String> rawInputDevices) {
        this(sourceParameters, targetParameters, bindings, sourceDevices, targetDevices, rawInputDevices,
                ModulationMatrixKind.INPUTS);
    }

    public ModulationMatrixDraft(List<ModulationParameter> sourceParameters,
                                 List<ModulationParameter> targetParameters,
                                 List<ModulationBinding> bindings) {
        this(sourceParameters, targetParameters, bindings, Set.of(), Set.of(), Map.of(), ModulationMatrixKind.INPUTS);
    }
}
