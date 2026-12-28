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
    private static final byte[] TIMING_CLOCK = new byte[]{(byte) 0xF8};
    private final NetworkServer networkServer;
    /**
     * Output ports opened by the server itself: they are closed when the server stops.
     * <p>A port already open in the main application is not tracked here, so stopping the server
     * never closes a port still used by the UI. The port classes are multi-client via their open
     * counter, so closing the server reference keeps the UI reference alive.</p>
     */
    private final Set<MidiOutPort> openedOutputs = ConcurrentHashMap.newKeySet();

    public void onNewNetworkPacket(NetworkPacket packet) {
        sendPayload(packet.session(), packet.payload());
    }

    /**
     * Send a locally generated MIDI clock tick to the device bound to the session.
     */
    public void sendClock(NetworkServerSession session) {
        sendPayload(session, TIMING_CLOCK);
    }

    private void sendPayload(NetworkServerSession session, byte[] payload) {
        try {
            if (networkServer.getSessions()
                    .get(session.getNetworkId()) != session) {
                return;
            }
            MidiDeviceDefinition device = networkServer.getConfig()
                    .getDeviceByNetworkId(session.getNetworkId());
            if (device == null || !networkServer.isDeviceAllowed(device)) {
                log.debug("Drop MIDI event for disabled or unknown device (session {})", "%08X".formatted(session.getNetworkId()));
                return;
            }
            networkServer.getConfig()
                    .midiPortsManager()
                    .getOutput(device.getOutputMidiDevice())
                    .ifPresentOrElse(port -> {
                        if (port instanceof NetworkMidiOutPort) {
                            log.error("The port {} is not a MIDI port", port.getName());
                            return;
                        }
                        CustomMidiEvent evt = MidiEventBuilder.forgeCustomMidiEvent(payload, MidiOutPort.NO_TIME_STAMP);
                        // A port can be shared by the event scheduler and the local clock generator;
                        // synchronize so bytes from both streams are never interleaved.
                        synchronized (port) {
                            if (!port.isOpen()) {
                                port.open();
                                openedOutputs.add(port);
                            }
                            port.send(evt);
                        }
                        log.debug("Send {} to device {}", evt.getHexValues(), device.getDeviceName());
                    }, () -> log.error("The port '{}' for device '{}' is not available. Did you switch on the device ?",
                            device.getOutputMidiDevice(), device.getDeviceName()));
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
