package com.hypercube.mpm.javafx.widgets.dialog.remote;

import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RemoteAccessModelTest {

    @Test
    void commitsAValidForm() {
        var model = new RemoteAccessModel();

        model.updateFromDraft(" hypercube.serverpit.com ", "10192", " secret ");

        assertFalse(model.isInvalid());
        assertNull(model.getErrorMessage());
        assertEquals(Optional.of(new RemoteAccess("hypercube.serverpit.com", 10192, "secret")), model.toRemoteAccess());
    }

    @Test
    void anInvalidPortKeepsTheLastCommittedState() {
        var model = new RemoteAccessModel();
        model.updateFromDraft("host", "10192", "secret");

        model.updateFromDraft("host", "70000", "changed");

        assertTrue(model.isInvalid());
        assertEquals("Port must be a number between 1 and 65535.", model.getErrorMessage());
        assertEquals(10192, model.getPort());
        assertEquals("secret", model.getPassword());
        assertTrue(model.toRemoteAccess()
                .isEmpty());
    }

    @Test
    void aBlankHostIsReportedAndNotCommitted() {
        var model = new RemoteAccessModel();
        model.updateFromDraft("host", "10192", "secret");

        model.updateFromDraft("   ", "10192", "secret");

        assertTrue(model.isInvalid());
        assertEquals("Host is required.", model.getErrorMessage());
        assertEquals("host", model.getHost());
        assertEquals(Optional.empty(), model.toRemoteAccess());
    }

    @Test
    void aBlankPasswordIsAllowed() {
        var model = new RemoteAccessModel();

        model.updateFromDraft("host", "10192", "   ");

        assertFalse(model.isInvalid());
        assertEquals(Optional.of(new RemoteAccess("host", 10192, null)), model.toRemoteAccess());
    }

    @Test
    void aNewModelIsInvalid() {
        var model = new RemoteAccessModel();

        assertTrue(model.isInvalid());
        assertEquals("Host is required.", model.getErrorMessage());
        assertTrue(model.toRemoteAccess()
                .isEmpty());
    }
}
