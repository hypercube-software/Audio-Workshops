package com.hypercube.mpm.app;

import com.hypercube.mpm.midi.MidiRouter;
import com.hypercube.workshop.midiworkshop.api.MidiPortsManager;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * Refresh everything that depends on the available MIDI ports after a hardware port scan.
 * <p>The device library is already loaded and is not reloaded: plugging a USB device only changes
 * the hardware ports. The refreshed state is derived from the in-memory library and the new
 * port instances.</p>
 */
@Service
@Slf4j
@RequiredArgsConstructor
public class MidiPortsRefreshService {
    private final MidiPortsManager midiPortsManager;
    private final DeviceStateManager deviceStateManager;
    private final MidiRouter midiRouter;
    private final NetworkServerService networkServerService;

    /**
     * Scan the hardware MIDI ports again and rebuild the model and MIDI routes accordingly.
     *
     * @return the differences detected by the scan
     */
    public MidiPortsManager.PortsScan refresh() {
        log.info("Refresh MIDI ports...");
        var scan = midiPortsManager.rescanHardwareDevices();
        refreshLibraryState();
        log.info("MIDI ports refreshed: {} added, {} removed input(s); {} added, {} removed output(s)",
                scan.addedInputs()
                        .size(),
                scan.removedInputs()
                        .size(),
                scan.addedOutputs()
                        .size(),
                scan.removedOutputs()
                        .size());
        return scan;
    }

    /**
     * Refresh the model and the MIDI routes after the device definitions have been edited, for
     * instance when ports are assigned to a device in the device ports dialog. The hardware ports
     * are already known, so they are not scanned or recreated.
     */
    public void refreshLibraryState() {
        log.info("Refresh MIDI state after device library edit...");
        boolean selectionCleared = deviceStateManager.refreshAfterPortsScan();
        if (selectionCleared) {
            midiRouter.changeMainDestination(null);
        }
        midiRouter.refreshPorts();
        networkServerService.refreshActiveSessions();
    }
}
