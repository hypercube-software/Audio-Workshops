package com.hypercube.workshop.midiworkshop.api.sysex.library.device;

import java.util.Locale;

/**
 * Stable identity of a device controller, independent of its display name.
 * <p>CC and NRPN controllers are identified by their controller type and numeric id. SYSEX
 * controllers are identified by their type and the complete macro call expression: taking only
 * the macro name would merge every parameter of a device sharing the same macro (for instance
 * the JV-880 {@code setPatchParam(...)} controllers).</p>
 */
public record ControllerKey(ControllerValueType type, String identity) {

    public static ControllerKey of(MidiDeviceController controller) {
        if (controller.getType() == ControllerValueType.SYSEX) {
            return new ControllerKey(controller.getType(), normalizeExpression(controller.getIdentity()));
        }
        return new ControllerKey(controller.getType(), Integer.toHexString(controller.getId())
                .toUpperCase(Locale.ROOT));
    }

    /**
     * Normalize the surrounding whitespace only: arguments and macro name are kept verbatim.
     */
    private static String normalizeExpression(String identity) {
        if (identity == null) {
            return "";
        }
        return identity.trim()
                .replaceAll("\\s+", " ");
    }
}
