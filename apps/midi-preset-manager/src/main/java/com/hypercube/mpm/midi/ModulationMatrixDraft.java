package com.hypercube.mpm.midi;

import java.util.List;

/**
 * Plain modulation matrix data exchanged between the service and the JavaFX ViewModel.
 * <p>The ViewModel is a separate observable model bound to the dialog controls; this record is the
 * domain representation used to load the configuration and to save the edited draft.</p>
 */
public record ModulationMatrixDraft(
        List<ModulationParameter> sourceParameters,
        List<ModulationParameter> targetParameters,
        List<ModulationBinding> bindings) {

    public ModulationMatrixDraft {
        sourceParameters = sourceParameters == null ? List.of() : List.copyOf(sourceParameters);
        targetParameters = targetParameters == null ? List.of() : List.copyOf(targetParameters);
        bindings = bindings == null ? List.of() : List.copyOf(bindings);
    }
}
