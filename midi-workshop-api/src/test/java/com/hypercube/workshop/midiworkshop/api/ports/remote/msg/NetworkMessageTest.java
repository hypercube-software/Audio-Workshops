package com.hypercube.workshop.midiworkshop.api.ports.remote.msg;

import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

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
}
