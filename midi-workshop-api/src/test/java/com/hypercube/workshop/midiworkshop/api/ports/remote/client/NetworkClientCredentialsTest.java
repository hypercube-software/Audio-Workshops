package com.hypercube.workshop.midiworkshop.api.ports.remote.client;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class NetworkClientCredentialsTest {
    private static final String DEFINITION = "hypercube.serverpit.com:10192:DS-330";
    private static final String OTHER_DEFINITION = "192.168.1.5:10192:TG-500";

    @BeforeEach
    void setUp() {
        NetworkClientCredentials.clear();
    }

    @AfterEach
    void tearDown() {
        NetworkClientCredentials.clear();
    }

    @Test
    void defaultPasswordIsUsedWhenNoDefinitionMatches() {
        NetworkClientCredentials.setPassword("default");

        assertEquals("default", NetworkClientCredentials.getPassword(DEFINITION));
        assertEquals("default", NetworkClientCredentials.getPassword());
    }

    @Test
    void definitionPasswordWinsOverTheDefaultOne() {
        NetworkClientCredentials.setPassword("default");
        NetworkClientCredentials.setPassword(DEFINITION, "secret");
        NetworkClientCredentials.setPassword(OTHER_DEFINITION, "other");

        assertEquals("secret", NetworkClientCredentials.getPassword(DEFINITION));
        assertEquals("other", NetworkClientCredentials.getPassword(OTHER_DEFINITION));
        assertEquals("default", NetworkClientCredentials.getPassword("unknown:10192:Device"));
    }

    @Test
    void aBlankPasswordRemovesTheBinding() {
        NetworkClientCredentials.setPassword(DEFINITION, "secret");
        NetworkClientCredentials.setPassword(DEFINITION, null);

        assertNull(NetworkClientCredentials.getPassword(DEFINITION));
    }

    @Test
    void clearForgetsEverything() {
        NetworkClientCredentials.setPassword("default");
        NetworkClientCredentials.setPassword(DEFINITION, "secret");

        NetworkClientCredentials.clear();

        assertNull(NetworkClientCredentials.getPassword());
        assertNull(NetworkClientCredentials.getPassword(DEFINITION));
    }
}
