package com.hypercube.mpm.midi;

/**
 * Identifies which source devices the modulation matrix dialog works with.
 * <p>The target is always the device selected in the main window. The {@code DAW} kind only
 * replaces the selected Inputs by the virtual DAW device, because the DAW never appears in the
 * Inputs selector.</p>
 */
public enum ModulationMatrixKind {
    /**
     * Matrix between the devices selected in the main window Inputs and the selected device.
     */
    INPUTS,
    /**
     * Matrix between the virtual DAW device and the selected device.
     */
    DAW
}
