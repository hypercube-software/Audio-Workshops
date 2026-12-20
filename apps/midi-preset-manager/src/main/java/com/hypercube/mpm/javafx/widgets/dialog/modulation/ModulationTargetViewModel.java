package com.hypercube.mpm.javafx.widgets.dialog.modulation;

import com.hypercube.util.javafx.model.NotObservable;
import com.hypercube.workshop.midiworkshop.api.sysex.library.device.MidiDeviceController;
import lombok.Getter;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Observable target row: one target parameter and every source binding feeding it.
 */
@Getter
@Setter
public class ModulationTargetViewModel {
    private String deviceName;
    private String controllerName;
    private String label;
    private String detail;
    private String currentValue = "";
    @NotObservable
    private MidiDeviceController controller;
    private List<ModulationBindingViewModel> bindings = new ArrayList<>();

    public Optional<ModulationBindingViewModel> findBindingFrom(String device, String controller) {
        return getBindings().stream()
                .filter(binding -> binding.matchesSource(device, controller))
                .findFirst();
    }
}
