package com.hypercube.workshop.midiworkshop.api.ports.remote.msg;

import com.hypercube.workshop.midiworkshop.api.errors.MidiError;
import lombok.Getter;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.List;

/**
 * Server response carrying the list of synthesizers a client must activate as remote devices
 * and how the client must connect SonoBus.
 * <p>This message has no {@code networkId}: it is the response to
 * {@link QuerySessionNetworkMessage}.</p>
 * <p>{@code sonoBusServer} is the direct SonoBus connection server endpoint ({@code host:port})
 * the client should use when {@code sonoBusMode} is {@link SonoBusMode#DIRECT}.</p>
 */
@Getter
public class SessionConfigNetworkMessage extends NetworkMessage {
    public static final int PROTOCOL_VERSION = 2;
    private int version = PROTOCOL_VERSION;
    private SessionConfigStatus status = SessionConfigStatus.OK;
    private String errorMessage;
    private String sessionName;
    private List<String> devices = List.of();
    private String sonoBusServer = "";
    private SonoBusMode sonoBusMode = SonoBusMode.DISABLED;

    public SessionConfigNetworkMessage(NetWorkMessageOrigin origin, SessionConfigStatus status, String errorMessage,
                                       String sessionName, List<String> devices) {
        this(origin, status, errorMessage, sessionName, devices, "", SonoBusMode.DISABLED);
    }

    public SessionConfigNetworkMessage(NetWorkMessageOrigin origin, SessionConfigStatus status, String errorMessage,
                                       String sessionName, List<String> devices, String sonoBusServer) {
        this(origin, status, errorMessage, sessionName, devices, sonoBusServer, SonoBusMode.DIRECT);
    }

    public SessionConfigNetworkMessage(NetWorkMessageOrigin origin, SessionConfigStatus status, String errorMessage,
                                       String sessionName, List<String> devices, String sonoBusServer,
                                       SonoBusMode sonoBusMode) {
        super(origin, NetworkMessageType.SESSION_CONFIG, 0L);
        this.status = status;
        this.errorMessage = errorMessage;
        this.sessionName = sessionName;
        this.devices = devices == null ? List.of() : List.copyOf(devices);
        this.sonoBusServer = sonoBusServer == null ? "" : sonoBusServer;
        this.sonoBusMode = sonoBusMode == null ? SonoBusMode.DISABLED : sonoBusMode;
    }

    SessionConfigNetworkMessage(NetWorkMessageOrigin origin) {
        super(origin, NetworkMessageType.SESSION_CONFIG, 0L);
    }

    public static SessionConfigNetworkMessage ok(String sessionName, List<String> devices) {
        return ok(sessionName, devices, "", SonoBusMode.DISABLED);
    }

    public static SessionConfigNetworkMessage ok(String sessionName, List<String> devices, String sonoBusServer) {
        return ok(sessionName, devices, sonoBusServer, SonoBusMode.DIRECT);
    }

    public static SessionConfigNetworkMessage ok(String sessionName, List<String> devices, String sonoBusServer,
                                                 SonoBusMode sonoBusMode) {
        return new SessionConfigNetworkMessage(NetWorkMessageOrigin.TCP, SessionConfigStatus.OK, null, sessionName, devices,
                sonoBusServer, sonoBusMode);
    }

    public static SessionConfigNetworkMessage error(SessionConfigStatus status, String sessionName, String errorMessage) {
        return new SessionConfigNetworkMessage(NetWorkMessageOrigin.TCP, status, errorMessage, sessionName, List.of(), "",
                SonoBusMode.DISABLED);
    }

    public boolean isOk() {
        return status == SessionConfigStatus.OK;
    }

    @Override
    public void serialize(OutputStream out) {
        try {
            serializeHeader(out);
            writeInt8(out, version);
            writeInt8(out, status.ordinal());
            writeString(out, errorMessage);
            writeString(out, sessionName);
            writeInt16(out, devices.size());
            for (String device : devices) {
                writeString(out, device);
            }
            writeString(out, sonoBusServer);
            writeInt8(out, sonoBusMode.ordinal());
        } catch (IOException e) {
            throw new MidiError(e);
        }
    }

    @Override
    protected void completeDeserialize(InputStream in) throws IOException {
        super.completeDeserialize(in);
        version = readInt8(in);
        int statusOrdinal = readInt8(in);
        SessionConfigStatus[] statuses = SessionConfigStatus.values();
        if (statusOrdinal < 0 || statusOrdinal >= statuses.length) {
            throw new IOException("Unknown session config status: " + statusOrdinal);
        }
        status = statuses[statusOrdinal];
        errorMessage = readString(in);
        sessionName = readString(in);
        int count = readInt16(in);
        List<String> names = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            names.add(readString(in));
        }
        devices = List.copyOf(names);
        sonoBusServer = readString(in);
        int sonoBusModeOrdinal = readInt8(in);
        SonoBusMode[] modes = SonoBusMode.values();
        if (sonoBusModeOrdinal < 0 || sonoBusModeOrdinal >= modes.length) {
            throw new IOException("Unknown SonoBus mode: " + sonoBusModeOrdinal);
        }
        sonoBusMode = modes[sonoBusModeOrdinal];
    }
}
