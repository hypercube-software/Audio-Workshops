package com.hypercube.mpm.model;

import com.hypercube.util.javafx.model.ModelHelper;
import com.hypercube.util.javafx.model.NotObservable;
import com.hypercube.workshop.midiworkshop.api.presets.MidiPresetCategory;
import lombok.Getter;
import lombok.Setter;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Getter
@Setter
public class MainModel {
    private static MainModel observableInstance = null;
    @NotObservable
    private final Map<DeviceStateId, DeviceState> deviceStates = new HashMap<>();
    private List<String> devices = new ArrayList<>();

    private List<String> midiInPorts = new ArrayList<>();
    private List<String> selectedInputPorts = new ArrayList<>();

    private List<String> midiThruPorts = new ArrayList<>();
    private List<String> selectedOutputPorts = new ArrayList<>();
    private List<String> selectedEditorPorts = new ArrayList<>();

    private List<String> deviceModes = new ArrayList<>();
    private List<MidiPresetCategory> modeCategories = new ArrayList<>();
    private List<Integer> modeChannels = new ArrayList<>();
    private List<String> modeBanks = new ArrayList<>();
    private DeviceState currentDeviceState;
    private String currentPatchNameFilter;
    private int currentPatchScoreFilter;
    private String selectedDevice;
    /**
     * Gives some info about the current search output
     */
    private String info;
    /**
     * Gives some info about the latest MIDI event received
     */
    private String eventInfo;
    /**
     * Current MIDI clock tempo displayed in the status bar (empty when no clock is active).
     */
    private String tempoInfo = "";
    /**
     * True when the MIDI network server is listening.
     */
    private boolean serverListening;
    /**
     * MIDI playout delay in milliseconds displayed over the server indicator (empty when
     * unknown).
     */
    private String playoutDelayInfo = "";
    /**
     * True when the standalone client SonoBus process is running.
     */
    private boolean sonoBusClientRunning;
    /**
     * True when a remote client session is running with the SonoBus VST plug-in mode.
     */
    private boolean sonoBusVstClientRunning;

    public static MainModel getObservableInstance() {
        if (observableInstance == null) {
            observableInstance = ModelHelper.forgeMMVM(new MainModel());
        }
        return observableInstance;
    }
}
