package com.hypercube.mpm.javafx.widgets.dialog.modulation;

import com.hypercube.util.javafx.model.NotObservable;
import com.hypercube.workshop.midiworkshop.api.sysex.library.device.MidiDeviceController;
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
    private String currentValue = "";
    @NotObservable
    private MidiDeviceController controller;
}
