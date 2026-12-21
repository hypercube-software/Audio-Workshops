package com.hypercube.mpm.javafx.widgets.dialog.modulation;

import com.hypercube.util.javafx.model.NotObservable;
import com.hypercube.workshop.midiworkshop.api.sysex.library.device.MidiDeviceController;
import lombok.Getter;
import lombok.Setter;

/**
 * Observable binding source chip displayed in a target row.
 */
@Getter
@Setter
public class ModulationBindingViewModel {
    private String sourceDeviceName;
    private String sourceControllerName;
    private String sourceLabel;
    @NotObservable
    private MidiDeviceController sourceController;

    public boolean matchesSource(String deviceName, String controllerName) {
        return sourceDeviceName != null
                && sourceControllerName != null
                && sourceDeviceName.equals(deviceName)
                && sourceControllerName.equals(controllerName);
    }

    /**
     * Compare the full controller identity (type and MIDI id), not only its display name, so two
     * controllers sharing a name but with different types remain distinct.
     */
    public boolean matchesSource(String deviceName, MidiDeviceController controller) {
        if (sourceDeviceName == null || controller == null || !sourceDeviceName.equals(deviceName)) {
            return false;
        }
        if (sourceController != null) {
            return sourceController.getKey()
                    .equals(controller.getKey());
        }
        return sourceControllerName != null
                && sourceControllerName.equals(controller.getName());
    }
}
