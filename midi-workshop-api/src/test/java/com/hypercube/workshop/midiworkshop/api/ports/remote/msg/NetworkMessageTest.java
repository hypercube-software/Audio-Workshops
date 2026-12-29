package com.hypercube.workshop.midiworkshop.api.ports.remote.msg;

import com.hypercube.workshop.midiworkshop.api.CustomMidiEvent;
import org.junit.jupiter.api.Test;

import javax.sound.midi.ShortMessage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NetworkMessageTest {

    @Test
    void openSessionCarriesThePassword() throws Exception {
        OpenSesssionNetworkMessage original = new OpenSesssionNetworkMessage(NetWorkMessageOrigin.TCP, 0x12345678L, "secret");
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        original.serialize(out);

        NetworkMessage decoded = NetworkMessage.deserialize(NetWorkMessageOrigin.TCP, new ByteArrayInputStream(out.toByteArray()));

        OpenSesssionNetworkMessage open = assertInstanceOf(OpenSesssionNetworkMessage.class, decoded);
        assertEquals(0x12345678L, open.getNetworkId());
        assertEquals("secret", open.getPassword());
    }

    @Test
    void openSessionWithoutPassword() throws Exception {
        OpenSesssionNetworkMessage original = new OpenSesssionNetworkMessage(NetWorkMessageOrigin.TCP, 42);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        original.serialize(out);

        OpenSesssionNetworkMessage decoded = assertInstanceOf(OpenSesssionNetworkMessage.class,
                NetworkMessage.deserialize(NetWorkMessageOrigin.TCP, new ByteArrayInputStream(out.toByteArray())));

        assertNull(decoded.getPassword());
    }

    @Test
    void authenticationFailureCarriesAReason() throws Exception {
        SessionErrorNetworkMessage original = new SessionErrorNetworkMessage(NetWorkMessageOrigin.TCP, 7,
                NetworkMessageType.AUTHENTICATION_FAILED, "Invalid password");
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        original.serialize(out);

        SessionErrorNetworkMessage decoded = assertInstanceOf(SessionErrorNetworkMessage.class,
                NetworkMessage.deserialize(NetWorkMessageOrigin.TCP, new ByteArrayInputStream(out.toByteArray())));

        assertEquals(NetworkMessageType.AUTHENTICATION_FAILED, decoded.getType());
        assertEquals("Invalid password", decoded.getReason());
    }

    @Test
    void sessionMessageTypesKeepTheExistingWireOrdinals() {
        assertEquals(0, NetworkMessageType.OPEN_SESSION.ordinal());
        assertEquals(1, NetworkMessageType.CLOSE_SESSION.ordinal());
        assertEquals(2, NetworkMessageType.MIDI_EVENT.ordinal());
        assertEquals(3, NetworkMessageType.AUTHENTICATION_FAILED.ordinal());
        assertEquals(4, NetworkMessageType.SESSION_EXPIRED.ordinal());
        assertEquals(5, NetworkMessageType.QUERY_SESSION.ordinal());
        assertEquals(6, NetworkMessageType.SESSION_CONFIG.ordinal());
        assertEquals(7, NetworkMessageType.CLOCK_TEMPO.ordinal());
        assertEquals(8, NetworkMessageType.PING.ordinal());
        assertEquals(9, NetworkMessageType.PONG.ordinal());
        assertEquals(10, NetworkMessageType.PLAYOUT_DELAY.ordinal());
        assertTrue(NetworkMessageType.OPEN_SESSION.isNetworkId());
        assertFalse(NetworkMessageType.QUERY_SESSION.isNetworkId());
        assertFalse(NetworkMessageType.SESSION_CONFIG.isNetworkId());
        assertTrue(NetworkMessageType.CLOCK_TEMPO.isNetworkId());
        assertTrue(NetworkMessageType.PING.isNetworkId());
        assertTrue(NetworkMessageType.PONG.isNetworkId());
        assertTrue(NetworkMessageType.PLAYOUT_DELAY.isNetworkId());
    }

    @Test
    void playoutDelayRoundTrips() throws Exception {
        PlayoutDelayNetworkMessage original = new PlayoutDelayNetworkMessage(NetWorkMessageOrigin.TCP, 0x12345678L, 72L);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        original.serialize(out);

        PlayoutDelayNetworkMessage decoded = assertInstanceOf(PlayoutDelayNetworkMessage.class,
                NetworkMessage.deserialize(NetWorkMessageOrigin.TCP, new ByteArrayInputStream(out.toByteArray())));
        assertEquals(0x12345678L, decoded.getNetworkId());
        assertEquals(72L, decoded.getDelayMs());
    }

    @Test
    void pingAndPongRoundTrip() throws Exception {
        PingNetworkMessage ping = new PingNetworkMessage(NetWorkMessageOrigin.TCP, 0x01020304L, 77L);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ping.serialize(out);
        PingNetworkMessage decodedPing = assertInstanceOf(PingNetworkMessage.class,
                NetworkMessage.deserialize(NetWorkMessageOrigin.TCP, new ByteArrayInputStream(out.toByteArray())));
        assertEquals(0x01020304L, decodedPing.getNetworkId());
        assertEquals(77L, decodedPing.getPingId());

        PongNetworkMessage pong = new PongNetworkMessage(NetWorkMessageOrigin.TCP, 0x01020304L, 77L);
        ByteArrayOutputStream pongOut = new ByteArrayOutputStream();
        pong.serialize(pongOut);
        PongNetworkMessage decodedPong = assertInstanceOf(PongNetworkMessage.class,
                NetworkMessage.deserialize(NetWorkMessageOrigin.TCP, new ByteArrayInputStream(pongOut.toByteArray())));
        assertEquals(77L, decodedPong.getPingId());
    }

    @Test
    void clockTempoRoundTrips() throws Exception {
        ClockTempoNetworkMessage original = new ClockTempoNetworkMessage(NetWorkMessageOrigin.TCP, 0x12345678L,
                42L, true, 20_833_333L);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        original.serialize(out);

        ClockTempoNetworkMessage decoded = assertInstanceOf(ClockTempoNetworkMessage.class,
                NetworkMessage.deserialize(NetWorkMessageOrigin.TCP, new ByteArrayInputStream(out.toByteArray())));
        assertEquals(0x12345678L, decoded.getNetworkId());
        assertEquals(42L, decoded.getClockSequence());
        assertTrue(decoded.isActive());
        assertEquals(20_833_333L, decoded.getTickPeriodNanos());
    }

    @Test
    void midiEventCarriesTimestampAndSequence() throws Exception {
        CustomMidiEvent event = new CustomMidiEvent(new ShortMessage(ShortMessage.NOTE_ON, 0, 60, 100));
        MidiNetworkMessage original = new MidiNetworkMessage(NetWorkMessageOrigin.TCP, 7L, 0xFFFFFFFE_12345678L,
                0xFFFFFFFE_87654321L, event);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        original.serialize(out);

        MidiNetworkMessage decoded = assertInstanceOf(MidiNetworkMessage.class,
                NetworkMessage.deserialize(NetWorkMessageOrigin.TCP, new ByteArrayInputStream(out.toByteArray())));
        assertEquals(0x12345678L, decoded.getTimestampTicks());
        assertEquals(0x87654321L, decoded.getSequence());
        assertEquals(3, decoded.getEvent()
                .getMessage()
                .getLength());
    }

    @Test
    void querySessionRoundTripsWithoutNetworkId() throws Exception {
        QuerySessionNetworkMessage original = new QuerySessionNetworkMessage(NetWorkMessageOrigin.TCP, "secret", "phonic-garden");
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        original.serialize(out);
        byte[] bytes = out.toByteArray();

        // type + version + string lengths/payloads: no 4-byte networkId between type and version
        int expectedLength = 1 + 1 + (2 + "secret".length()) + (2 + "phonic-garden".length());
        assertEquals(expectedLength, bytes.length);
        assertEquals(NetworkMessageType.QUERY_SESSION.ordinal(), bytes[0]);
        assertEquals(SessionConfigNetworkMessage.PROTOCOL_VERSION, bytes[1]);

        QuerySessionNetworkMessage decoded = assertInstanceOf(QuerySessionNetworkMessage.class,
                NetworkMessage.deserialize(NetWorkMessageOrigin.TCP, new ByteArrayInputStream(bytes)));
        assertEquals(NetworkMessageType.QUERY_SESSION, decoded.getType());
        assertEquals(0L, decoded.getNetworkId());
        assertEquals(SessionConfigNetworkMessage.PROTOCOL_VERSION, decoded.getVersion());
        assertEquals("secret", decoded.getPassword());
        assertEquals("phonic-garden", decoded.getSessionName());
    }

    @Test
    void sessionConfigRoundTripsWithoutNetworkId() throws Exception {
        SessionConfigNetworkMessage original = SessionConfigNetworkMessage.ok("phonic-garden", List.of("Mininova", "Summit"));
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        original.serialize(out);
        byte[] bytes = out.toByteArray();

        assertEquals(NetworkMessageType.SESSION_CONFIG.ordinal(), bytes[0]);
        assertEquals(SessionConfigNetworkMessage.PROTOCOL_VERSION, bytes[1]);

        SessionConfigNetworkMessage decoded = assertInstanceOf(SessionConfigNetworkMessage.class,
                NetworkMessage.deserialize(NetWorkMessageOrigin.TCP, new ByteArrayInputStream(bytes)));
        assertEquals(NetworkMessageType.SESSION_CONFIG, decoded.getType());
        assertEquals(0L, decoded.getNetworkId());
        assertTrue(decoded.isOk());
        assertEquals("phonic-garden", decoded.getSessionName());
        assertEquals(List.of("Mininova", "Summit"), decoded.getDevices());
        assertEquals("", decoded.getErrorMessage());
        assertEquals("", decoded.getSonoBusServer());
        assertEquals(SonoBusMode.DISABLED, decoded.getSonoBusMode());
    }

    @Test
    void sessionConfigCarriesTheSonoBusEndpointAndMode() throws Exception {
        SessionConfigNetworkMessage original = SessionConfigNetworkMessage.ok("phonic-garden",
                List.of("Mininova"), "203.0.113.42:10999", SonoBusMode.DIRECT);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        original.serialize(out);

        SessionConfigNetworkMessage decoded = assertInstanceOf(SessionConfigNetworkMessage.class,
                NetworkMessage.deserialize(NetWorkMessageOrigin.WEBSOCKET, new ByteArrayInputStream(out.toByteArray())));

        assertTrue(decoded.isOk());
        assertEquals("203.0.113.42:10999", decoded.getSonoBusServer());
        assertEquals(SonoBusMode.DIRECT, decoded.getSonoBusMode());
    }

    @Test
    void sessionConfigCarriesTheSonoBusTunnelMode() throws Exception {
        SessionConfigNetworkMessage original = SessionConfigNetworkMessage.ok("phonic-garden",
                List.of("Mininova"), "", SonoBusMode.TUNNEL);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        original.serialize(out);

        SessionConfigNetworkMessage decoded = assertInstanceOf(SessionConfigNetworkMessage.class,
                NetworkMessage.deserialize(NetWorkMessageOrigin.WEBSOCKET, new ByteArrayInputStream(out.toByteArray())));

        assertTrue(decoded.isOk());
        assertEquals("", decoded.getSonoBusServer());
        assertEquals(SonoBusMode.TUNNEL, decoded.getSonoBusMode());
    }

    @Test
    void sessionConfigErrorCarriesStatusAndReason() throws Exception {
        SessionConfigNetworkMessage original = SessionConfigNetworkMessage.error(
                SessionConfigStatus.AUTHENTICATION_FAILED, "phonic-garden", "Invalid password");
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        original.serialize(out);

        SessionConfigNetworkMessage decoded = assertInstanceOf(SessionConfigNetworkMessage.class,
                NetworkMessage.deserialize(NetWorkMessageOrigin.TCP, new ByteArrayInputStream(out.toByteArray())));
        assertFalse(decoded.isOk());
        assertEquals(SessionConfigStatus.AUTHENTICATION_FAILED, decoded.getStatus());
        assertEquals("Invalid password", decoded.getErrorMessage());
        assertEquals("phonic-garden", decoded.getSessionName());
        assertTrue(decoded.getDevices()
                .isEmpty());
    }
}
