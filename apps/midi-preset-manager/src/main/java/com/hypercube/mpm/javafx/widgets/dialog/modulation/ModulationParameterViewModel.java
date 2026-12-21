package com.hypercube.mpm.javafx.widgets.dialog.modulation;

import com.hypercube.util.javafx.model.NotObservable;
import com.hypercube.workshop.midiworkshop.api.sysex.library.device.MidiDeviceController;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.Setter;

/**
 * Observable row displayed in the source parameter list or the target column.
 */
@Getter
@Setter
public class ModulationParameterViewModel {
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

    public String getCurrentValue() {
        return currentValue.get();
    }

    public void setCurrentValue(String value) {
        currentValue.set(value == null ? "" : value);
    }

    public StringProperty currentValueProperty() {
        return currentValue;
    }
}
