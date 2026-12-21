package com.hypercube.mpm.javafx.widgets.dialog.modulation;

import com.hypercube.util.javafx.model.NotObservable;
import com.hypercube.workshop.midiworkshop.api.sysex.library.device.MidiDeviceController;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;
import lombok.AccessLevel;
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
    // JavaFX property backing the String getters/setters, so table cells update without refresh.
    @NotObservable
    @Getter(AccessLevel.NONE)
    @Setter(AccessLevel.NONE)
    private final StringProperty currentValue = new SimpleStringProperty("");
    @NotObservable
    private MidiDeviceController controller;
    private List<ModulationBindingViewModel> bindings = new ArrayList<>();

    public String getCurrentValue() {
        return currentValue.get();
    }

    public void setCurrentValue(String value) {
        currentValue.set(value == null ? "" : value);
    }

    public StringProperty currentValueProperty() {
        return currentValue;
    }

    public Optional<ModulationBindingViewModel> findBindingFrom(String device, String controller) {
        return getBindings().stream()
                .filter(binding -> binding.matchesSource(device, controller))
                .findFirst();
    }

    public Optional<ModulationBindingViewModel> findBindingFrom(String device, MidiDeviceController controller) {
        return getBindings().stream()
                .filter(binding -> binding.matchesSource(device, controller))
                .findFirst();
    }
}
