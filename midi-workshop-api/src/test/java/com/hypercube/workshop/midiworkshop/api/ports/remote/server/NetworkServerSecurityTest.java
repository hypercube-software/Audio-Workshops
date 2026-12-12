package com.hypercube.workshop.midiworkshop.api.ports.remote.server;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NetworkServerSecurityTest {

    @Test
    void authenticationCanBeDisabled() {
        NetworkServerSecurity security = new NetworkServerSecurity(null);
        assertFalse(security.isEnabled());
        assertTrue(security.authenticate(null));
        assertTrue(security.authenticate("anything"));
    }

    @Test
    void authenticationChecksThePassword() {
        NetworkServerSecurity security = new NetworkServerSecurity("secret");
        assertTrue(security.isEnabled());
        assertTrue(security.authenticate("secret"));
        assertFalse(security.authenticate("Secret"));
        assertFalse(security.authenticate(null));
    }

    @Test
    void passwordChangeIncrementsGeneration() {
        NetworkServerSecurity security = new NetworkServerSecurity("first");
        long first = security.getGeneration();
        long second = security.setPassword("second");

        assertTrue(second > first);
        assertFalse(security.authenticate("first"));
        assertTrue(security.authenticate("second"));
    }

    @Test
    void disablingAuthenticationAlsoIncrementsGeneration() {
        NetworkServerSecurity security = new NetworkServerSecurity("first");
        long first = security.getGeneration();
        long second = security.setPassword("");

        assertTrue(second > first);
        assertFalse(security.isEnabled());
        assertTrue(security.authenticate(null));
    }
}
