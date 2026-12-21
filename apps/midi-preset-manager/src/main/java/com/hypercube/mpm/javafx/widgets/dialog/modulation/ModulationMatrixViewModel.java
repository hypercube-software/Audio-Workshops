package com.hypercube.mpm.javafx.widgets.dialog.modulation;

import com.hypercube.workshop.midiworkshop.api.sysex.library.device.MidiDeviceController;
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
    private String learnStatus = "";

    public Optional<ModulationTargetViewModel> findTargetForSource(ModulationParameterViewModel source) {
        if (source == null) {
            return Optional.empty();
        }
        return findTargetForSource(source.getDeviceName(), source.getController());
    }

    public Optional<ModulationTargetViewModel> findTargetForSource(String deviceName, MidiDeviceController controller) {
        return getTargets()
                .stream()
                .filter(target -> target.findBindingFrom(deviceName, controller)
                        .isPresent())
                .findFirst();
    }

    /**
     * Add a binding from a source controller to a target parameter. The same source controller
     * may drive several target parameters (1 to N mapping); only an exact duplicate on the same
     * target is ignored.
     */
    public void addBinding(ModulationTargetViewModel target, ModulationBindingViewModel binding) {
        boolean alreadyBound = target.getBindings()
                .stream()
                .anyMatch(existing -> binding.getSourceController() != null
                        ? existing.matchesSource(binding.getSourceDeviceName(), binding.getSourceController())
                        : existing.matchesSource(binding.getSourceDeviceName(), binding.getSourceControllerName()));
        if (alreadyBound) {
            return;
        }
        target.getBindings()
                .add(binding);
        setDirty(true);
    }
}
