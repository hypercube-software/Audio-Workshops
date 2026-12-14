package com.hypercube.mpm.javafx.widgets.dialog.modulation;

import lombok.Getter;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Observable ViewModel bound to the modulation matrix dialog.
 * <p>It only holds draft data edited by the user; the service is called once when Save is
 * pressed and converts this ViewModel to a plain draft.</p>
 */
@Getter
@Setter
public class ModulationMatrixViewModel {
    private String summary;
    private List<ModulationParameterViewModel> sourceParameters = new ArrayList<>();
    private List<ModulationTargetViewModel> targets = new ArrayList<>();
    private boolean dirty;
    private boolean savable;
    private boolean filterBySelectedSource;

    public Optional<ModulationTargetViewModel> findTargetForSource(ModulationParameterViewModel source) {
        if (source == null) {
            return Optional.empty();
        }
        return findTargetForSource(source.getDeviceName(), source.getControllerName());
    }

    public Optional<ModulationTargetViewModel> findTargetForSource(String deviceName, String controllerName) {
        return getTargets()
                .stream()
                .filter(target -> target.findBindingFrom(deviceName, controllerName)
                        .isPresent())
                .findFirst();
    }

    /**
     * Remove the source binding from the target rows of the same target device before assigning it
     * to a new target parameter. The same source can map to different target devices.
     */
    public boolean removeBindingFromTargetDevice(String targetDeviceName, String deviceName, String controllerName) {
        boolean removed = false;
        for (ModulationTargetViewModel target : getTargets()) {
            if (targetDeviceName.equals(target.getDeviceName())) {
                boolean targetChanged = target.getBindings()
                        .removeIf(binding -> binding.matchesSource(deviceName, controllerName));
                removed |= targetChanged;
            }
        }
        if (removed) {
            setDirty(true);
        }
        return removed;
    }

    public void addBinding(ModulationTargetViewModel target, ModulationBindingViewModel binding) {
        removeBindingFromTargetDevice(target.getDeviceName(), binding.getSourceDeviceName(), binding.getSourceControllerName());
        target.getBindings()
                .add(binding);
        setDirty(true);
    }
}
