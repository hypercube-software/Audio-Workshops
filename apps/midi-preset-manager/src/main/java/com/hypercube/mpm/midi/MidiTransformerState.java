package com.hypercube.mpm.midi;

import com.hypercube.workshop.midiworkshop.api.errors.MidiError;
import com.hypercube.workshop.midiworkshop.api.sysex.library.device.ControllerValueType;

import java.util.HashMap;
import java.util.Map;

/**
 * This class keep track of the currently selected NRPN or RPN, the MSB/LSB values waiting to be
 * blended, and the last parameter sent to the device.
 */
public class MidiTransformerState {
    public int nrpnMSBParam;
    public int nrpnLSBParam;
    public int nrpnMSBValue;
    public int nrpnLSBValue;
    public int rpnMSBParam;
    public int rpnLSBParam;
    public int rpnMSBValue;
    public int rpnLSBValue;
    public int currentOutputParamId;
    public ControllerValueType currentOutputParamType;
    private boolean rpnSelected;
    private Map<Integer, Integer> ccMSB = new HashMap<>();

    public MidiTransformerState() {
        reset();
    }

    public boolean isRpnSelected() {
        return rpnSelected;
    }

    public void selectNRPN() {
        rpnSelected = false;
    }

    public void selectRPN() {
        rpnSelected = true;
    }

    public boolean value14BitReady() {
        return rpnSelected
                ? rpnMSBValue != -1 && rpnLSBValue != -1
                : nrpnMSBValue != -1 && nrpnLSBValue != -1;
    }

    public void reset() {
        resetParamId();
        nrpnMSBValue = -1;
        nrpnLSBValue = -1;
        rpnMSBValue = -1;
        rpnLSBValue = -1;
        currentOutputParamId = -1;
        currentOutputParamType = null;
        ccMSB.forEach((k, v) -> ccMSB.put(k, -1));
    }

    public void resetParamId() {
        nrpnMSBParam = -1;
        nrpnLSBParam = -1;
        rpnMSBParam = -1;
        rpnLSBParam = -1;
        rpnSelected = false;
    }

    public void consumeParamValue() {
        if (rpnSelected) {
            if (value14BitReady()) {
                rpnLSBValue = -1;
                rpnMSBValue = -1;
            } else {
                rpnLSBValue = -1;
            }
        } else {
            if (value14BitReady()) {
                nrpnLSBValue = -1;
                nrpnMSBValue = -1;
            } else {
                nrpnLSBValue = -1;
            }
        }
    }

    public int getActiveParamId() {
        return rpnSelected ? getRpnId() : getNrpnId();
    }

    public int getActiveRealParamId() {
        return rpnSelected ? getRealRpnId() : getRealNrpnId();
    }

    public boolean isActiveParamId14Bits() {
        return rpnSelected ? is14BitsRpnId() : is14BitsNrpnId();
    }

    public boolean hasActiveMsbParam() {
        return rpnSelected ? rpnMSBParam != -1 : nrpnMSBParam != -1;
    }

    public int getActiveMsbValue() {
        return rpnSelected ? rpnMSBValue : nrpnMSBValue;
    }

    public int getActiveLsbValue() {
        return rpnSelected ? rpnLSBValue : nrpnLSBValue;
    }

    public void setActiveMsbValue(int value) {
        if (rpnSelected) {
            rpnMSBValue = value;
        } else {
            nrpnMSBValue = value;
        }
    }

    public void setActiveLsbValue(int value) {
        if (rpnSelected) {
            rpnLSBValue = value;
        } else {
            nrpnLSBValue = value;
        }
    }

    public int getNrpnId() {
        if (is14BitsNrpnId()) {
            return (nrpnMSBParam << 8) | nrpnLSBParam;
        } else if (nrpnMSBParam != -1) {
            return nrpnMSBParam; // some devices use MSB only as ID (Novation Summit)
        } else {
            return nrpnLSBParam;
        }
    }

    public int getRealNrpnId() {
        if (is14BitsNrpnId()) {
            return (nrpnMSBParam << 7) | nrpnLSBParam;
        } else if (nrpnMSBParam != -1) {
            return nrpnMSBParam;
        } else {
            return nrpnLSBParam;
        }
    }

    public boolean is14BitsNrpnId() {
        return nrpnMSBParam != -1 && nrpnLSBParam != -1;
    }

    public int getRpnId() {
        if (is14BitsRpnId()) {
            return (rpnMSBParam << 8) | rpnLSBParam;
        } else if (rpnMSBParam != -1) {
            return rpnMSBParam;
        } else {
            return rpnLSBParam;
        }
    }

    public int getRealRpnId() {
        if (is14BitsRpnId()) {
            return (rpnMSBParam << 7) | rpnLSBParam;
        } else if (rpnMSBParam != -1) {
            return rpnMSBParam;
        } else {
            return rpnLSBParam;
        }
    }

    public boolean is14BitsRpnId() {
        return rpnMSBParam != -1 && rpnLSBParam != -1;
    }

    public int getValue14Bits() {
        return rpnSelected
                ? ((rpnMSBValue << 7) | rpnLSBValue) & 0x3FFF
                : ((nrpnMSBValue << 7) | nrpnLSBValue) & 0x3FFF;
    }

    /**
     * Rescale the received NRPN or RPN value to 7 bits
     */
    public int getValue7Bits() {
        int msbValue = getActiveMsbValue();
        int lsbValue = getActiveLsbValue();
        if (msbValue != -1 && lsbValue != -1) {
            // we just drop LSB value
            return msbValue;
        } else if (msbValue != -1) {
            return msbValue; // Novation Summit use only MSB value
        } else if (lsbValue != -1) {
            return lsbValue;
        } else {
            throw new MidiError("no NRPN/RPN value available yet");
        }
    }
}
