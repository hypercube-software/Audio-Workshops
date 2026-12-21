package com.hypercube.mpm.midi;

import com.hypercube.workshop.midiworkshop.api.CustomMidiEvent;
import com.hypercube.workshop.midiworkshop.api.errors.MidiError;
import com.hypercube.workshop.midiworkshop.api.sysex.library.device.ControllerValueType;
import com.hypercube.workshop.midiworkshop.api.sysex.library.device.MidiControllerValue;
import com.hypercube.workshop.midiworkshop.api.sysex.library.device.MidiDeviceController;
import com.hypercube.workshop.midiworkshop.api.sysex.util.SysExTemplate;
import lombok.experimental.UtilityClass;

import javax.sound.midi.InvalidMidiDataException;
import javax.sound.midi.ShortMessage;
import javax.sound.midi.SysexMessage;
import java.util.ArrayList;
import java.util.List;

@UtilityClass
public class MidiControllerFactory {
    static List<CustomMidiEvent> forge7BitsCC(int outputChannel, int cc, MidiControllerValue value) {
        try {
            return List.of(new CustomMidiEvent(new ShortMessage(ShortMessage.CONTROL_CHANGE, outputChannel, cc, value.to7bitsSignedValue())));
        } catch (InvalidMidiDataException e) {
            throw new MidiError(e);
        }
    }

    static List<CustomMidiEvent> forge14BitsCC(int outputChannel, int cc, MidiControllerValue value) {
        int ccMsbId = cc >> 8;
        int ccLsbId = cc & 0xFF;
        try {
            return List.of(
                    new CustomMidiEvent(new ShortMessage(ShortMessage.CONTROL_CHANGE, outputChannel, ccMsbId, value.msb())),
                    new CustomMidiEvent(new ShortMessage(ShortMessage.CONTROL_CHANGE, outputChannel, ccLsbId, value.lsb())));
        } catch (InvalidMidiDataException e) {
            throw new MidiError(e);
        }
    }

    static List<CustomMidiEvent> forge14bitsNRPN(int outputChannel, boolean includeParamId, int nrpnId, MidiControllerValue value) {
        return forge14bitsParam(outputChannel, includeParamId,
                CustomMidiEvent.NRPN_MSB_PARAM, CustomMidiEvent.NRPN_LSB_PARAM, nrpnId, value);
    }

    static List<CustomMidiEvent> forge14bitsRPN(int outputChannel, boolean includeParamId, int rpnId, MidiControllerValue value) {
        return forge14bitsParam(outputChannel, includeParamId,
                CustomMidiEvent.RPN_MSB_PARAM, CustomMidiEvent.RPN_LSB_PARAM, rpnId, value);
    }

    private static List<CustomMidiEvent> forge14bitsParam(int outputChannel, boolean includeParamId,
                                                          int msbParamCc, int lsbParamCc, int paramId,
                                                          MidiControllerValue value) {
        int paramMsbId = paramId >> 8;
        int paramLsbId = paramId & 0xFF;
        try {
            if (!includeParamId) {
                return List.of(
                        new CustomMidiEvent(new ShortMessage(ShortMessage.CONTROL_CHANGE, outputChannel, msbParamCc, paramMsbId)),
                        new CustomMidiEvent(new ShortMessage(ShortMessage.CONTROL_CHANGE, outputChannel, lsbParamCc, paramLsbId)),
                        new CustomMidiEvent(new ShortMessage(ShortMessage.CONTROL_CHANGE, outputChannel, CustomMidiEvent.NRPN_MSB_VALUE, value.msb())),
                        new CustomMidiEvent(new ShortMessage(ShortMessage.CONTROL_CHANGE, outputChannel, CustomMidiEvent.NRPN_LSB_VALUE, value.lsb()))
                );

            } else {
                return List.of(
                        new CustomMidiEvent(new ShortMessage(ShortMessage.CONTROL_CHANGE, outputChannel, CustomMidiEvent.NRPN_MSB_VALUE, value.msb())),
                        new CustomMidiEvent(new ShortMessage(ShortMessage.CONTROL_CHANGE, outputChannel, CustomMidiEvent.NRPN_LSB_VALUE, value.lsb()))
                );
            }
        } catch (InvalidMidiDataException e) {
            throw new MidiError(e);
        }
    }

    static List<CustomMidiEvent> forge7bitsNRPN(int outputChannel, boolean includeParamId, int nrpnId, MidiControllerValue value, ControllerValueType type) {
        return forge7bitsParam(outputChannel, includeParamId,
                CustomMidiEvent.NRPN_MSB_PARAM, CustomMidiEvent.NRPN_LSB_PARAM, nrpnId, value, type);
    }

    static List<CustomMidiEvent> forge7bitsRPN(int outputChannel, boolean includeParamId, int rpnId, MidiControllerValue value, ControllerValueType type) {
        return forge7bitsParam(outputChannel, includeParamId,
                CustomMidiEvent.RPN_MSB_PARAM, CustomMidiEvent.RPN_LSB_PARAM, rpnId, value, type);
    }

    private static List<CustomMidiEvent> forge7bitsParam(int outputChannel, boolean includeParamId,
                                                         int msbParamCc, int lsbParamCc, int paramId,
                                                         MidiControllerValue value, ControllerValueType type) {
        int paramMsbId = paramId >> 8;
        int paramLsbId = paramId & 0xFF;
        int valueCc = switch (type) {
            case NRPN_MSB, RPN_MSB -> CustomMidiEvent.NRPN_MSB_VALUE;
            case NRPN_LSB, RPN_LSB -> CustomMidiEvent.NRPN_LSB_VALUE;
            case CC, CC_MSB_LSB, NRPN_MSB_LSB, RPN_MSB_LSB, SYSEX -> throw new IllegalArgumentException();
        };
        try {
            if (!includeParamId) {
                return List.of(
                        new CustomMidiEvent(new ShortMessage(ShortMessage.CONTROL_CHANGE, outputChannel, msbParamCc, paramMsbId)),
                        new CustomMidiEvent(new ShortMessage(ShortMessage.CONTROL_CHANGE, outputChannel, lsbParamCc, paramLsbId)),
                        new CustomMidiEvent(new ShortMessage(ShortMessage.CONTROL_CHANGE, outputChannel, valueCc, value.to7bitsSignedValue()))
                );
            } else {
                return List.of(
                        new CustomMidiEvent(new ShortMessage(ShortMessage.CONTROL_CHANGE, outputChannel, valueCc, value.to7bitsSignedValue()))
                );
            }
        } catch (InvalidMidiDataException e) {
            throw new MidiError(e);
        }
    }

    public static List<CustomMidiEvent> forgeSYSEX(int outputChannel, boolean sameNRPN, MidiDeviceController controller, MidiControllerValue value) {
        List<SysExTemplate> templates = controller.getSysExTemplates();
        if (templates == null || templates.isEmpty()) {
            throw new MidiError("No SysEx template configured for controller '%s'".formatted(controller.getName()));
        }
        try {
            MidiControllerValue mappedValue = controller.mapValue(value);
            List<CustomMidiEvent> events = new ArrayList<>(templates.size());
            for (SysExTemplate template : templates) {
                byte[] payload = template.forgePayload(mappedValue);
                events.add(new CustomMidiEvent(new SysexMessage(payload, payload.length)));
            }
            return events;
        } catch (InvalidMidiDataException e) {
            throw new MidiError(e);
        }
    }
}
