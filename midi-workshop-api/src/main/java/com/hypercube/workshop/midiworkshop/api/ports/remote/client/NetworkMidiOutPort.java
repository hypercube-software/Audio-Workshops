package com.hypercube.workshop.midiworkshop.api.ports.remote.client;

import com.hypercube.workshop.midiworkshop.api.CustomMidiEvent;
import com.hypercube.workshop.midiworkshop.api.errors.MidiError;
import com.hypercube.workshop.midiworkshop.api.ports.local.out.MidiOutPort;
import com.hypercube.workshop.midiworkshop.api.ports.remote.NetworkIdBuilder;
import com.hypercube.workshop.midiworkshop.api.ports.remote.client.transport.MidiSession;
import com.hypercube.workshop.midiworkshop.api.ports.remote.client.transport.MidiSessionListener;
import com.hypercube.workshop.midiworkshop.api.ports.remote.client.transport.RemoteTransportRegistry;
import com.hypercube.workshop.midiworkshop.api.ports.remote.client.transport.SessionParameters;
import com.hypercube.workshop.midiworkshop.api.ports.remote.msg.SessionErrorNetworkMessage;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;

import javax.sound.midi.MidiMessage;
import javax.sound.midi.ShortMessage;
import java.io.IOException;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.regex.Pattern;

/**
 * Remote MIDI output port for one synthesizer. The transport itself (direct TCP+UDP or
 * multiplexed WebSocket) is provided by a {@link MidiSession}; this class only binds the MIDI
 * port lifecycle to that session and feeds {@link NetworkMidiInPort}.
 */
@Slf4j
public class NetworkMidiOutPort extends MidiOutPort {
    /**
     * A full remote device definition looks like {@code host:port:deviceName}, ex: {@code hypercube.serverpit.com:10192:DS-330}
     * <p>A hardware MIDI port name is never of this shape: it has no numeric port in the middle segment.</p>
     */
    private static final Pattern REMOTE_DEVICE_PATTERN = Pattern.compile("^([^:]+):(\\d+):(\\S.*)$");
    /**
     * A partial remote device definition looks like {@code host:port}, the device name is appended later
     * <p>This avoids confusing a hardware MIDI port name containing a colon (ex: {@code debug: port 1}) with a remote endpoint.</p>
     */
    private static final Pattern REMOTE_HOST_PORT_PATTERN = Pattern.compile("^([^:]+):(\\d+)$");
    private final String host;
    private final int port;
    private final String deviceName;
    /**
     * CRC32 of the deviceName
     */
    private final long networkId;
    /**
     * Something like "hypercube.serverpit.com:10192:DS-330"
     */
    private final String definition;
    /**
     * Application-wide listeners notified once a session is gracefully closed by the server.
     */
    private static final List<NetworkSessionCloseListener> gracefulCloseListeners = new CopyOnWriteArrayList<>();
    /**
     * Application-wide listeners notified of the MIDI playout delay advertised by the server.
     */
    private static final List<NetworkPlayoutDelayListener> playoutDelayListeners = new CopyOnWriteArrayList<>();
    /**
     * Input port receiving the MIDI messages from the network
     */
    @Getter
    private volatile NetworkMidiInPort networkMidiInPort;
    /**
     * Password sent once when the session is opened. {@code null} means no password.
     */
    private volatile String password;
    private volatile MidiSession session;
    private volatile MidiClockTempoTracker clockTempoTracker;

    private final MidiSessionListener sessionListener = new MidiSessionListener() {
        @Override
        public void onMidiEvent(CustomMidiEvent event) {
            NetworkMidiInPort input = networkMidiInPort;
            if (input != null) {
                input.onNewMidiEvent(event);
            }
        }

        @Override
        public void onSessionRejected(SessionErrorNetworkMessage error) {
            log.error("Network session rejected by '{}': {} ({})", getEndpoint(), error.getType(), error.getReason());
            close();
        }

        @Override
        public void onServerClosed() {
            closeFromServer();
        }

        @Override
        public void onPlayoutDelay(long delayMs) {
            notifyPlayoutDelay(delayMs);
        }
    };

    public NetworkMidiOutPort(String definition) {
        this(definition, NetworkClientCredentials.getPassword(definition));
    }

    public NetworkMidiOutPort(String definition, String password) {
        super(definition);
        this.definition = definition;
        String[] parts = definition.split(":");
        this.host = parts[0];
        this.port = Integer.parseInt(parts[1]);
        this.deviceName = parts[2];
        this.networkId = NetworkIdBuilder.getDeviceNetworkId(deviceName);
        this.password = password;
    }

    /**
     * Change the password used by the next session opening.
     */
    public void setPassword(String password) {
        this.password = password;
    }

    public static void addGracefulCloseListener(NetworkSessionCloseListener listener) {
        if (listener != null && !gracefulCloseListeners.contains(listener)) {
            gracefulCloseListeners.add(listener);
        }
    }

    public static void removeGracefulCloseListener(NetworkSessionCloseListener listener) {
        gracefulCloseListeners.remove(listener);
    }

    private void notifyGracefulClose() {
        for (NetworkSessionCloseListener listener : gracefulCloseListeners) {
            try {
                listener.onSessionClosedByServer(definition);
            } catch (RuntimeException e) {
                log.warn("Graceful close listener failed for {}", definition, e);
            }
        }
    }

    public static void addPlayoutDelayListener(NetworkPlayoutDelayListener listener) {
        if (listener != null && !playoutDelayListeners.contains(listener)) {
            playoutDelayListeners.add(listener);
        }
    }

    public static void removePlayoutDelayListener(NetworkPlayoutDelayListener listener) {
        playoutDelayListeners.remove(listener);
    }

    private void notifyPlayoutDelay(long delayMs) {
        for (NetworkPlayoutDelayListener listener : playoutDelayListeners) {
            try {
                listener.onPlayoutDelay(definition, delayMs);
            } catch (RuntimeException e) {
                log.warn("Playout delay listener failed for {}", definition, e);
            }
        }
    }

    private void notifyPlayoutDelaySessionClosed() {
        for (NetworkPlayoutDelayListener listener : playoutDelayListeners) {
            try {
                listener.onSessionClosed(definition);
            } catch (RuntimeException e) {
                log.warn("Playout delay listener failed for {}", definition, e);
            }
        }
    }

    public static boolean isRemoteAddress(String name) {
        if (name == null) {
            return false;
        }
        return REMOTE_DEVICE_PATTERN.matcher(name)
                .matches();
    }

    /**
     * Build a full remote device definition from its parts.
     *
     * @param host       server host name or IP address
     * @param port       server TCP/UDP port in direct mode, public WebSocket port (usually 443) in HTTP mode
     * @param deviceName name of the device in the MIDI device library
     * @return a definition like {@code host:port:deviceName}
     */
    public static String remoteDefinition(String host, int port, String deviceName) {
        return "%s:%d:%s".formatted(host, port, deviceName);
    }

    /**
     * Extract the {@code host:port} endpoint from a full remote definition.
     *
     * @param definition a definition like {@code host:port:deviceName}
     * @return the endpoint, or {@code null} when the definition is not a remote address
     */
    public static String getRemoteEndpoint(String definition) {
        if (!isRemoteAddress(definition)) {
            return null;
        }
        // The device name may contain colons, the host cannot: split only on the first two separators.
        String[] parts = definition.split(":", 3);
        return "%s:%s".formatted(parts[0], parts[1]);
    }

    /**
     * True when the given value looks like a partial remote endpoint {@code host:port} (numeric port).
     * <p>A hardware MIDI port name containing a colon (ex: {@code debug: port 1}) is NOT considered remote.</p>
     */
    public static boolean isRemoteHostPort(String name) {
        if (name == null) {
            return false;
        }
        return REMOTE_HOST_PORT_PATTERN.matcher(name)
                .matches();
    }

    @Override
    public boolean isOpen() {
        return getOpenCount() > 0;
    }

    @Override
    public void send(MidiMessage msg, long timestamp) {
        MidiSession current = session;
        if (current == null) {
            if (!isOpen()) {
                throw new MidiError("Open the device before sending anything");
            }
            log.debug("Connection to {} is being restored, MIDI event dropped", name);
            return;
        }
        int status = msg.getStatus();
        MidiClockTempoTracker tracker = clockTempoTracker;
        if (status == ShortMessage.TIMING_CLOCK) {
            // Raw F8 ticks stay local: the server regenerates its own clock from the tempo.
            if (tracker != null) {
                tracker.onClockTick();
            }
            return;
        }
        if ((status == ShortMessage.START || status == ShortMessage.CONTINUE) && tracker != null) {
            tracker.onTransportStart();
        }
        try {
            current.sendMidi(new CustomMidiEvent(msg));
        } catch (RuntimeException e) {
            if (!isOpen()) {
                throw e;
            }
            log.warn("Unable to send MIDI message to {}: {}", getEndpoint(), e.getMessage());
        }
    }

    @Override
    protected void effectiveOpen() throws IOException {
        ensureNetworkMidiInPort();
        MidiClockTempoTracker tracker = new MidiClockTempoTracker((active, period) -> {
            MidiSession current = session;
            if (current != null) {
                current.sendClockTempo(active, period);
            }
        });
        clockTempoTracker = tracker;
        try {
            session = RemoteTransportRegistry.openSession(host, port,
                    new SessionParameters(networkId, password, definition), sessionListener);
        } catch (RuntimeException e) {
            clockTempoTracker = null;
            tracker.close();
            closeNetworkMidiInPort();
            throw e;
        }
    }

    @Override
    protected void effectiveClose() {
        log.info("Close network connection from {}", name);
        MidiSession current = session;
        session = null;
        MidiClockTempoTracker tracker = clockTempoTracker;
        clockTempoTracker = null;
        if (tracker != null) {
            tracker.close();
        }
        closeNetworkMidiInPort();
        if (current != null) {
            current.close();
        }
        notifyPlayoutDelaySessionClosed();
    }

    private void closeNetworkMidiInPort() {
        NetworkMidiInPort port = networkMidiInPort;
        if (port != null) {
            try {
                port.close();
            } catch (RuntimeException e) {
                log.warn("Unable to close network input for {}", definition, e);
            }
        }
    }

    /**
     * The network input port is kept across reconnections so its MIDI listeners and firewall
     * survive a server restart.
     */
    private void ensureNetworkMidiInPort() {
        if (networkMidiInPort == null) {
            networkMidiInPort = new NetworkMidiInPort(definition, this);
        }
        if (networkMidiInPort.getOpenCount() == 0) {
            networkMidiInPort.open();
        }
    }

    private void closeFromServer() {
        try {
            while (isOpen()) {
                close();
            }
        } finally {
            notifyGracefulClose();
        }
    }

    private String getEndpoint() {
        return "%s:%d".formatted(host, port);
    }
}
