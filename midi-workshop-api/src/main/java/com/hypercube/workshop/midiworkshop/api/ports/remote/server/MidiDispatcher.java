package com.hypercube.workshop.midiworkshop.api.ports.remote.server;

import com.hypercube.workshop.midiworkshop.api.CustomMidiEvent;
import com.hypercube.workshop.midiworkshop.api.errors.MidiError;
import com.hypercube.workshop.midiworkshop.api.ports.local.out.MidiOutPort;
import com.hypercube.workshop.midiworkshop.api.ports.remote.client.NetworkMidiOutPort;
import com.hypercube.workshop.midiworkshop.api.sysex.library.device.MidiDeviceDefinition;
import com.hypercube.workshop.midiworkshop.api.sysex.util.MidiEventBuilder;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
@RequiredArgsConstructor
public class MidiDispatcher {
    private final NetworkServer networkServer;
    /**
     * Output ports opened by the server itself: they are closed when the server stops.
     * <p>A port already open in the main application is not tracked here, so stopping the server
     * never closes a port still used by the UI. The port classes are multi-client via their open
     * counter, so closing the server reference keeps the UI reference alive.</p>
     */
    private final Set<MidiOutPort> openedOutputs = ConcurrentHashMap.newKeySet();

    public void onNewNetworkPacket(NetworkPacket packet) {
        try {
            MidiDeviceDefinition device = networkServer.getConfig()
                    .getDeviceByNetworkId(packet.session()
                            .getNetworkId());
            if (device == null || !networkServer.isDeviceAllowed(device)) {
                log.warn("Drop MIDI packet for disabled or unknown device (session {})", "%08X".formatted(packet.session()
                        .getNetworkId()));
                return;
            }

            networkServer.getConfig()
                    .midiPortsManager()
                    .getOutput(device.getOutputMidiDevice())
                    .ifPresentOrElse(port -> {
                        CustomMidiEvent evt = MidiEventBuilder.forgeCustomMidiEvent(packet.payload(), MidiOutPort.NO_TIME_STAMP);
                        log.info("Send {} to device {}", evt.getHexValues(), device.getDeviceName());
                        if (!(port instanceof NetworkMidiOutPort)) {
                            if (!port.isOpen()) {
                                port.open();
                                openedOutputs.add(port);
                            }
                            port.send(evt);
                        } else {
                            log.error("The port {} is not a MIDI port", port.getName());
                        }
                    }, () -> log.error("The port '{}' for device '{}' is not available. Did you switch on the device ?", device.getOutputMidiDevice(), device.getDeviceName()));
        } catch (MidiError e) {
            log.error("Unexpected error in MidiDispatcher", e);
        }
    }

    /**
     * Close the output ports opened by the server, releasing only the server open count so ports
     * still used by the main application remain open.
     */
    public void closeOpenedPorts() {
        openedOutputs.forEach(port -> {
            try {
                port.close();
            } catch (RuntimeException e) {
                log.error("Unable to close server output port '{}'", port.getName(), e);
            }
        });
        openedOutputs.clear();
    }
}
