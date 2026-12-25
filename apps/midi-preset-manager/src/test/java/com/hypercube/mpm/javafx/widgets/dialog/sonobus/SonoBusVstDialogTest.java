package com.hypercube.mpm.javafx.widgets.dialog.sonobus;

import com.hypercube.mpm.app.SonoBusLink;
import com.hypercube.mpm.config.ClientSettings;
import com.hypercube.mpm.javafx.JavaFxTestSupport;
import com.hypercube.util.javafx.controller.DialogController;
import com.hypercube.util.javafx.controller.DialogIcon;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SonoBusVstDialogTest {
    @BeforeAll
    static void startJavaFX() throws Exception {
        JavaFxTestSupport.startToolkit();
    }

    private ClientSettings clientSettings() {
        ClientSettings settings = new ClientSettings();
        settings.setMpmHost("phonic.example.com");
        settings.setMpmPort(10200);
        settings.setSessionName("phonic-garden");
        settings.setPassword("secret");
        settings.setSonoBusUsername("Guest");
        return settings;
    }

    @Test
    void showsTheConnectionDetailsAndCopiesTheLinkOnOpen() throws Exception {
        JavaFxTestSupport.runOnFxThread(() -> {
            ClientSettings settings = clientSettings();
            var controller = DialogController.buildDialog(SonoBusVstDialog.class, null, DialogIcon.NONE, false);
            AtomicReference<String> copied = new AtomicReference<>();
            controller.setClipboardWriter(text -> {
                copied.set(text);
                return true;
            });
            controller.initialize(settings);

            String expectedLink = SonoBusLink.build(settings);
            assertEquals(expectedLink, controller.linkField.getText());
            assertEquals(expectedLink, copied.get());
            assertEquals("10202", controller.udpHintLabel.getText()
                    .replaceAll(".*set ([0-9]+)\\..*", "$1"));
            assertTrue(controller.copyStatusLabel.getText()
                    .contains("Link copied"));
        });
    }

    @Test
    void jitterHintLeavesTheChoiceToTheUserInThePlugin() throws Exception {
        JavaFxTestSupport.runOnFxThread(() -> {
            ClientSettings settings = clientSettings();
            var controller = DialogController.buildDialog(SonoBusVstDialog.class, null, DialogIcon.NONE, false);
            controller.setClipboardWriter(text -> true);
            controller.initialize(settings);
            assertTrue(controller.jitterHintLabel.getText()
                    .contains("Manual, Auto or Auto+"));
            assertFalse(controller.jitterHintLabel.getText()
                    .contains("150 ms"));
        });
    }

    @Test
    void showsAFallbackMessageWhenTheClipboardFails() throws Exception {
        JavaFxTestSupport.runOnFxThread(() -> {
            ClientSettings settings = clientSettings();
            var controller = DialogController.buildDialog(SonoBusVstDialog.class, null, DialogIcon.NONE, false);
            controller.setClipboardWriter(text -> {
                throw new IllegalStateException("clipboard unavailable");
            });
            controller.initialize(settings);

            assertTrue(controller.copyStatusLabel.getText()
                    .contains("Automatic copy failed"));
            assertEquals(SonoBusLink.build(settings), controller.linkField.getText());
            assertTrue(controller.linkField.getStyleClass()
                    .contains("readOnlyField"));
        });
    }

    @Test
    void manualCopyReportsSuccessAfterAClipboardFailure() throws Exception {
        JavaFxTestSupport.runOnFxThread(() -> {
            ClientSettings settings = clientSettings();
            var controller = DialogController.buildDialog(SonoBusVstDialog.class, null, DialogIcon.NONE, false);
            controller.setClipboardWriter(text -> false);
            controller.initialize(settings);
            assertTrue(controller.copyStatusLabel.getText()
                    .contains("Automatic copy failed"));

            controller.setClipboardWriter(text -> true);
            controller.onCopy(null);
            assertTrue(controller.copyStatusLabel.getText()
                    .contains("Link copied"));
        });
    }
}
