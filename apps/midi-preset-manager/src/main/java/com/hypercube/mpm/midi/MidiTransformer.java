package com.hypercube.mpm.midi;

import com.hypercube.workshop.midiworkshop.api.CustomMidiEvent;
import com.hypercube.workshop.midiworkshop.api.MidiControlNames;
import com.hypercube.workshop.midiworkshop.api.sysex.library.device.ControllerValueType;
import com.hypercube.workshop.midiworkshop.api.sysex.library.device.MidiControllerValue;
import com.hypercube.workshop.midiworkshop.api.sysex.library.device.MidiDeviceController;
import com.hypercube.workshop.midiworkshop.api.sysex.library.device.MidiDeviceDefinition;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;

import javax.sound.midi.InvalidMidiDataException;
import javax.sound.midi.MidiMessage;
import javax.sound.midi.ShortMessage;
import java.util.*;
import java.util.function.Consumer;

/**
 * This class convert an incoming stream of controllers to a new one according to a specifications in {@link MidiDeviceDefinition#getControllers()}
 * <ul>
 *     <li>It is very important to understand <b>this class is statefull</b>. We need to keep track of what we receive to generate the output events</li>
 *     <li>For instance a 14 bits NRPN id, followed by a 14 bits NRPN value, take 4 MIDI events to be detected</li>
 *     <li>this mean the method {@link #transform(int, CustomMidiEvent)} can return an empty list before outputting something</li>
 * </ul>
 */
@Slf4j
public class MidiTransformer {
    /**
     * Which "jargon" we are reading for
     */
    @Getter
    private final MidiDeviceDefinition inputDevice;
    /**
     * Which "jargon" we are translating to
     */
    @Getter
    private final MidiDeviceDefinition outputDevice;
    /**
     * Used by the GUI to display CC/NRPN ids to the end user (it's just informative)
     */
    private final MidiTransformerListener listener;
    private final Consumer<MidiControllerValueEvent> valueListener;
    /**
     * Keep track of 14 bits controllers
     */
    private final MidiTransformerState midiTransformerState = new MidiTransformerState();
    /**
     * 14 bits to 7 bits CC mapping
     */
    private final Set<Integer> ccMSB = new HashSet<>();
    /**
     * 14 bits to 7 bits CC mapping
     * Gives the MSB CC id bound to an LSB CC id
     */
    private final Map<Integer, Integer> ccLSBtoMSB = new HashMap<>();
    /**
     * 14 bits to 7 bits CC mapping
     * Gives the MSB CC value bound to an MSB CC id
     */
    private final Map<Integer, Integer> ccMSBtoValue = new HashMap<>();
    /**
     * Which mapping must be applied given an incoming controller event
     */
    private final Map<MidiControllerId, MidiControllerMapping> mappings = new HashMap<>();
    /**
     * Try to not create an empty list on each call :-)
     */
    private final List<CustomMidiEvent> empty = List.of();

    public MidiTransformer(MidiDeviceDefinition inputDevice, MidiDeviceDefinition outputDevice, MidiTransformerListener listener) {
        this(inputDevice, outputDevice, listener, ModulationMatrixResolver.autoMappings(inputDevice, outputDevice), null);
    }

    public MidiTransformer(MidiDeviceDefinition inputDevice, MidiDeviceDefinition outputDevice, MidiTransformerListener listener,
                           List<MidiControllerMapping> controllerMappings) {
        this(inputDevice, outputDevice, listener, controllerMappings, null);
    }

    public MidiTransformer(MidiDeviceDefinition inputDevice, MidiDeviceDefinition outputDevice, MidiTransformerListener listener,
                           List<MidiControllerMapping> controllerMappings,
                           Consumer<MidiControllerValueEvent> valueListener) {
        this.inputDevice = inputDevice;
        this.outputDevice = outputDevice;
        this.listener = listener;
        this.valueListener = valueListener;
        controllerMappings.forEach(this::addControllerMapping);
    }

    /**
     * Update the hashmap according to the declared mapping
     */
    public void addControllerMapping(MidiControllerMapping mapping) {
        var src = mapping.getSrc();
        var dst = mapping.getDst();
        log.info("\tcontroller mapping: {} => {}", src.toString(), dst.toString());
        mappings.put(mapping.getId(), mapping);
        if (src.getType() == ControllerValueType.CC_MSB_LSB) {
            ccLSBtoMSB.put(src.getLSB(), src.getMSB());
            ccMSB.add(src.getMSB());
        }
    }

    /**
     * This is the main method, transforming on the fly incoming events to new ones.
     * <ul>
     *     <li>It has to go fast</li>
     *     <li>It is a state machine based on the state {@link #midiTransformerState}</li>
     * </ul>>
     */
    public List<CustomMidiEvent> transform(int outputChannel, CustomMidiEvent event) {

        MidiMessage msg = event.getMessage();

        byte[] inComingPayload = msg
                .getMessage();
        int command = inComingPayload[0] & 0xF0;
        if (inComingPayload.length != 3 || command == 0xF0 || command == 0xE0) {
            return List.of(event); // Active Sensing, Pitch bend, System or SysEx are untouched
        }
        int inputChannel = inComingPayload[0] & 0x0F;
        int data1 = inComingPayload.length > 1 ? inComingPayload[1] & 0xFF : 0;
        int data2 = inComingPayload.length > 2 ? inComingPayload[2] & 0xFF : 0;
        if (outputChannel == -1) {
            outputChannel = inputChannel;
        }
        try {
            if (command == ShortMessage.CONTROL_CHANGE) {
                if (data1 == 0x63) { // NRPN MSB PARAM
                    midiTransformerState.nrpnMSBParam = data2;
                } else if (data1 == 0x62) {  // NRPN LSB PARAM
                    midiTransformerState.nrpnLSBParam = data2;
                } else if (data1 == 0x06) {  // NRPN MSB VALUE
                    midiTransformerState.nrpnMSBValue = data2;
                    return onNRPNValue(outputChannel);
                } else if (data1 == 0x26) {  // NRPN LSB VALUE
                    midiTransformerState.nrpnLSBValue = data2;
                    return onNRPNValue(outputChannel);
                } else {
                    int ccId = data1; // MSB or LSB, we don't know yet
                    int ccValue7Bits = data2;
                    Integer msbId = ccLSBtoMSB.get(ccId);
                    if (msbId != null) {
                        // ccId is the LSB, we can map the 14 bits CC to 7 bits now
                        return onDoubleCC(outputChannel, msbId, ccId, ccValue7Bits);
                    } else if (ccMSB.contains(ccId)) {
                        // ccId is the MSB, we store its value for later
                        ccMSBtoValue.put(ccId, ccValue7Bits); // save this cc for the DoubleCC recognition
                    } else {
                        return onSingleCC(outputChannel, ccId, ccValue7Bits);
                    }
                }
            } else {
                // Typically notes
                return List.of(new CustomMidiEvent(new ShortMessage(command, outputChannel, data1, data2)));
            }
        } catch (InvalidMidiDataException e) {
            log.error("Unexpected error", e);
        }
        return empty;
    }

    /**
     * Notify the GUI for a newly detected controller
     */
    private void notifyListener(String msg) {
        Optional.ofNullable(listener)
                .ifPresent(l -> l.onControllerEvent("%s %s".formatted(Optional.ofNullable(inputDevice)
                        .map(MidiDeviceDefinition::getDeviceName)
                        .orElse("?"), msg)));
    }

    private String inputControllerName(ControllerValueType type, int id, String fallback) {
        if (inputDevice != null && inputDevice.getControllers() != null) {
            for (MidiDeviceController controller : inputDevice.getControllers()) {
                if (controller != null && controller.getType() == type && controller.getId() == id) {
                    return controller.getName();
                }
            }
        }
        return fallback;
    }

    private void notifyControllerValue(MidiControllerMapping mapping, MidiControllerValue inputValue, MidiControllerValue outputValue) {
        if (valueListener == null) {
            return;
        }
        var src = mapping.getSrc();
        var dst = mapping.getDst();
        int sourceValue = src.isSigned() ? inputValue.to32bitsSignedValue() : inputValue.to32BitsUnsignedValue();
        int targetValue = dst.isSigned() ? outputValue.to32bitsSignedValue() : outputValue.to32BitsUnsignedValue();
        try {
            valueListener.accept(new MidiControllerValueEvent(
                    Optional.ofNullable(inputDevice)
                            .map(MidiDeviceDefinition::getDeviceName)
                            .orElse(null),
                    src,
                    sourceValue,
                    Optional.ofNullable(outputDevice)
                            .map(MidiDeviceDefinition::getDeviceName)
                            .orElse(null),
                    dst,
                    targetValue));
        } catch (RuntimeException e) {
            log.warn("Unable to notify controller value for {}", dst.getName(), e);
        }
    }

    /**
     * Called when a 7 bits CC is detected
     */
    private List<CustomMidiEvent> onSingleCC(int outputChannel, int ccId, int lsbValue) throws InvalidMidiDataException {
        var mapping = mappings.get(new MidiControllerId(ControllerValueType.CC, ccId));
        String name = mapping != null
                ? mapping.getSrc()
                        .getName()
                : inputControllerName(ControllerValueType.CC, ccId, MidiControlNames.nameOrFallback(ccId));
        notifyListener("%s = %d".formatted(name, lsbValue));
        return Optional.ofNullable(mapping)
                .map(m -> mapAndRescaleControllerValue(outputChannel, m, new MidiControllerValue(0, lsbValue)))
                .orElse(empty);
    }

    /**
     * Called when a 14 bits CC is detected
     */
    private List<CustomMidiEvent> onDoubleCC(int outputChannel, int msbId, int lsbId, int lsbValue) throws InvalidMidiDataException {
        int msbValue = ccMSBtoValue.get(msbId); // retrieve the first CC
        int value14bits = (msbValue << 7) + lsbValue; // merge it with the second CC
        int ccId = msbId << 8 | lsbId;
        var mapping = mappings.get(new MidiControllerId(ControllerValueType.CC_MSB_LSB, ccId));
        String name = mapping != null
                ? mapping.getSrc()
                        .getName()
                : inputControllerName(ControllerValueType.CC_MSB_LSB, ccId,
                        MidiControlNames.nameOrFallback(msbId));
        notifyListener("%s = %d".formatted(name, value14bits));
        return Optional.ofNullable(mapping)
                .map(m -> mapAndRescaleControllerValue(outputChannel, m, new MidiControllerValue(msbValue, lsbValue)))
                .orElse(empty);
    }

    /**
     * Called when a 14 bits or 7 bits NRPN is detected
     * <p>
     * It is important to understand that some devices don't send NRPN id for each NRPN values
     * <p>they just send the id one time because it is just enough
     * <p>Also some devices just send the MSB value, some just the LSB value, some both (14 bits values)
     * <ul>
     *     <li>MSB value is known to be coarse value</li>
     *     <li>LSB value is known to be fine value</li>
     * </ul>
     */
    private List<CustomMidiEvent> onNRPNValue(int outputChannel) throws InvalidMidiDataException {
        int nrpnId = midiTransformerState.getNrpnId();
        int value7bits = midiTransformerState.getValue7Bits();
        int value = midiTransformerState.value14BitReady() ? midiTransformerState.getValue14Bits() : value7bits;

        if (nrpnId != -1) {
            if (midiTransformerState.is14BitsNrpnId()) {
                String name = inputControllerName(ControllerValueType.NRPN_MSB_LSB, nrpnId,
                        inputControllerName(ControllerValueType.NRPN_MSB, nrpnId,
                                "NRPN 0x%04X".formatted(midiTransformerState.getRealNrpnId())));
                notifyListener("%s = %d".formatted(name, value));
            } else {
                ControllerValueType nrpnType = midiTransformerState.nrpnMSBParam != -1
                        ? ControllerValueType.NRPN_MSB
                        : ControllerValueType.NRPN_LSB;
                String name = inputControllerName(nrpnType, nrpnId,
                        "NRPN 0x%02X".formatted(midiTransformerState.getRealNrpnId()));
                notifyListener("%s = %d".formatted(name, value));
            }
        }
        if (midiTransformerState.value14BitReady()) {
            var mapping = mappings.get(new MidiControllerId(ControllerValueType.NRPN_MSB_LSB, nrpnId));
            return Optional.ofNullable(mapping)
                    .map(m -> {
                        int msbValue = midiTransformerState.nrpnMSBValue;
                        int lsbValue = midiTransformerState.nrpnLSBValue;
                        midiTransformerState.consumeNRPNValue();
                        return mapAndRescaleControllerValue(outputChannel, m, new MidiControllerValue(msbValue, lsbValue));
                    })
                    .orElse(empty);
        } else {
            var mapping = mappings.get(new MidiControllerId(ControllerValueType.NRPN_MSB, nrpnId));
            if (mapping == null) {
                mapping = mappings.get(new MidiControllerId(ControllerValueType.NRPN_LSB, nrpnId));
            }
            return Optional.ofNullable(mapping)
                    .map(m -> {
                        midiTransformerState.consumeNRPNValue();
                        return mapAndRescaleControllerValue(outputChannel, m, new MidiControllerValue(0, value));
                    })
                    .orElse(empty);
        }

    }

    /**
     * Once the controller is detected, we rescale its value to the target one
     */
    private List<CustomMidiEvent> mapAndRescaleControllerValue(int outputChannel, MidiControllerMapping mapping, MidiControllerValue inputValue) {
        int controllerId = mapping.getDst()
                .getId();
        var value = mapping.rescaleValue(inputValue);
        notifyControllerValue(mapping, inputValue, value);
        boolean sameNRPN = midiTransformerState.currentOutputNRPN == controllerId;
        if (!sameNRPN && mapping.getDst()
                .isNRPN()) {
            midiTransformerState.currentOutputNRPN = controllerId;
        }
        return switch (mapping.getDst()
                .getType()) {
            case CC -> MidiControllerFactory.forge7BitsCC(outputChannel, controllerId, value);
            case CC_MSB_LSB -> MidiControllerFactory.forge14BitsCC(outputChannel, controllerId, value);
            case NRPN_MSB ->
                    MidiControllerFactory.forge7bitsNRPN(outputChannel, sameNRPN, controllerId, value, ControllerValueType.NRPN_MSB);
            case NRPN_LSB ->
                    MidiControllerFactory.forge7bitsNRPN(outputChannel, sameNRPN, controllerId, value, ControllerValueType.NRPN_LSB);
            case NRPN_MSB_LSB -> MidiControllerFactory.forge14bitsNRPN(outputChannel, sameNRPN, controllerId, value);
            case SYSEX -> MidiControllerFactory.forgeSYSEX(outputChannel, sameNRPN, mapping.getDst(), value);
        };

    }


}
