package com.hypercube.mpm.javafx.widgets.dialog.client;

import com.hypercube.mpm.config.ClientSettings;
import com.hypercube.mpm.config.SonoBusClientMode;
import com.hypercube.mpm.config.SonoBusJitterProfile;
import com.hypercube.mpm.config.SonoBusServerMode;
import com.hypercube.mpm.javafx.JavaFxTestSupport;
import com.hypercube.util.javafx.controller.DialogController;
import com.hypercube.util.javafx.controller.DialogIcon;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ClientSettingsDialogTest {
    @TempDir
    Path tempDir;

    @BeforeAll
    static void startJavaFX() throws Exception {
        JavaFxTestSupport.startToolkit();
    }

    @Test
    void initializesFromSettingsAndReturnsEditedSettings() throws Exception {
        Path executable = Files.createFile(tempDir.resolve("SonoBus.exe"));
        String executablePath = executable.toAbsolutePath()
                .toString();
        JavaFxTestSupport.runOnFxThread(() -> {
            ClientSettings current = new ClientSettings();
            current.setMpmHost("192.168.1.10");
            current.setSessionName("phonic-garden");
            current.setPassword("secret");
            current.setSonoBusExecutable(executablePath);
            var controller = DialogController.buildDialog(ClientSettingsDialog.class, null, DialogIcon.NONE, false);
            var view = controller.getView();
            controller.initialize(current);
            Button saveButton = findButton(view, "Save");
            Label errorLabel = findLabel(view, "errorLabel");
            assertNotNull(saveButton);
            assertNotNull(errorLabel);

            assertFalse(saveButton.isDisabled());
            assertEquals("192.168.1.10", controller.mpmHostField.getEditor()
                    .getText());
            assertEquals("10192", controller.mpmPortField.getText());
            assertEquals("10194", controller.sonoBusUdpPortField.getText());
            assertEquals("aoo.sonobus.net:10998", controller.sonoBusServerField.getText());
            assertFalse(controller.sonoBusServerField.isEditable());
            assertFalse(controller.sonoBusUdpPortField.isEditable());
            assertEquals("phonic-garden", controller.sessionNameField.getText());
            assertEquals("secret", controller.passwordField.getText());
            assertEquals(executablePath, controller.sonoBusExecutableField.getText());

            controller.mpmHostField.getEditor()
                    .setText("  ");
            assertTrue(saveButton.isDisabled());
            assertTrue(errorLabel.isVisible());
            assertEquals("MPM server host is required.", errorLabel.getText());

            controller.mpmHostField.getEditor()
                    .setText("192.168.1.10");
            controller.mpmPortField.setText("70000");
            assertTrue(saveButton.isDisabled());
            assertTrue(errorLabel.isVisible());

            controller.mpmPortField.setText("10200");
            assertEquals("10202", controller.sonoBusUdpPortField.getText());
            controller.serverModeCombo.setValue(SonoBusServerMode.PRIVATE);
            assertEquals("192.168.1.10:10999", controller.sonoBusServerField.getText());
            controller.jitterProfileCombo.setValue(SonoBusJitterProfile.RECORDING);
            controller.passwordField.setText("newpass");
            assertFalse(saveButton.isDisabled());
            saveButton.fire();
            assertNotNull(controller.getResult());
            assertEquals("192.168.1.10", controller.getResult()
                    .getMpmHost());
            assertEquals(10200, controller.getResult()
                    .getMpmPort());
            assertEquals(10202, controller.getResult()
                    .getSonoBusUdpPort());
            assertEquals(SonoBusServerMode.PRIVATE, controller.getResult()
                    .getSonoBusServerMode());
            assertEquals("192.168.1.10:10999", controller.getResult()
                    .getSonoBusServer());
            assertEquals("phonic-garden", controller.getResult()
                    .getSessionName());
            assertEquals("newpass", controller.getResult()
                    .getPassword());
            assertEquals(SonoBusJitterProfile.RECORDING, controller.getResult()
                    .getSonoBusJitterProfile());
            assertEquals(executablePath, controller.getResult()
                    .getSonoBusExecutable());
        });
    }

    @Test
    void publicModeIsTheDefault() throws Exception {
        JavaFxTestSupport.runOnFxThread(() -> {
            ClientSettings current = new ClientSettings();
            current.setMpmHost("phonic.example.com");
            current.setSessionName("phonic-garden");
            var controller = DialogController.buildDialog(ClientSettingsDialog.class, null, DialogIcon.NONE, false);
            var view = controller.getView();
            controller.initialize(current);
            Button saveButton = findButton(view, "Save");
            assertNotNull(saveButton);
            assertFalse(saveButton.isDisabled());
            assertEquals(SonoBusServerMode.PUBLIC, controller.serverModeCombo.getValue());
            assertEquals(SonoBusClientMode.STANDALONE, controller.sonoBusModeCombo.getValue());
            assertEquals("aoo.sonobus.net:10998", controller.sonoBusServerField.getText());
            saveButton.fire();
            assertNotNull(controller.getResult());
            assertEquals(SonoBusServerMode.PUBLIC, controller.getResult()
                    .getSonoBusServerMode());
            assertEquals(SonoBusClientMode.STANDALONE, controller.getResult()
                    .getSonoBusMode());
            assertEquals("aoo.sonobus.net:10998", controller.getResult()
                    .getSonoBusServer());
        });
    }

    @Test
    void vstModeIsPersistedAndDisablesStandaloneSonoBusFields() throws Exception {
        JavaFxTestSupport.runOnFxThread(() -> {
            ClientSettings current = new ClientSettings();
            current.setMpmHost("phonic.example.com");
            current.setSessionName("phonic-garden");
            current.setSonoBusMode(SonoBusClientMode.VST);
            var controller = DialogController.buildDialog(ClientSettingsDialog.class, null, DialogIcon.NONE, false);
            var view = controller.getView();
            controller.initialize(current);
            Button saveButton = findButton(view, "Save");
            assertNotNull(saveButton);
            assertFalse(saveButton.isDisabled());
            assertEquals(SonoBusClientMode.VST, controller.sonoBusModeCombo.getValue());
            assertTrue(controller.headlessCombo.isDisabled());
            assertTrue(controller.sonoBusExecutableField.isDisabled());

            controller.sonoBusModeCombo.setValue(SonoBusClientMode.STANDALONE);
            assertFalse(controller.headlessCombo.isDisabled());
            assertFalse(controller.sonoBusExecutableField.isDisabled());
            controller.sonoBusModeCombo.setValue(SonoBusClientMode.VST);
            saveButton.fire();
            assertNotNull(controller.getResult());
            assertEquals(SonoBusClientMode.VST, controller.getResult()
                    .getSonoBusMode());
        });
    }

    @Test
    void hostCombosSuggestPreviousHostNames() throws Exception {
        JavaFxTestSupport.runOnFxThread(() -> {
            ClientSettings current = new ClientSettings();
            current.setMpmHost("192.168.1.10");
            current.setSessionName("phonic-garden");
            var controller = DialogController.buildDialog(ClientSettingsDialog.class, null, DialogIcon.NONE, false);
            var view = controller.getView();
            controller.initialize(current, java.util.List.of("mpm.phonic-garden.com", "192.168.1.10"));
            Button saveButton = findButton(view, "Save");
            assertNotNull(saveButton);

            assertTrue(controller.mpmHostField.getItems()
                    .contains("mpm.phonic-garden.com"));
            assertTrue(controller.mpmHostField.getItems()
                    .contains("192.168.1.10"));
            assertTrue(controller.webSocketHostField.getItems()
                    .contains("mpm.phonic-garden.com"));

            controller.mpmHostField.setValue("mpm.phonic-garden.com");
            controller.webSocketHostField.getEditor()
                    .setText("ws.phonic-garden.com");
            saveButton.fire();
            assertNotNull(controller.getResult());
            assertEquals("mpm.phonic-garden.com", controller.getResult()
                    .getMpmHost());
            assertEquals("ws.phonic-garden.com", controller.getResult()
                    .getWebSocketHost());
        });
    }

    @Test
    void cancelReturnsNoResult() throws Exception {
        JavaFxTestSupport.runOnFxThread(() -> {
            ClientSettings current = new ClientSettings();
            current.setMpmHost("192.168.1.10");
            current.setSessionName("phonic-garden");
            var controller = DialogController.buildDialog(ClientSettingsDialog.class, null, DialogIcon.NONE, false);
            var view = controller.getView();
            Button cancelButton = findButton(view, "Cancel");
            assertNotNull(cancelButton);
            controller.initialize(current);
            cancelButton.fire();
            assertNull(controller.getResult());
        });
    }

    private static Button findButton(Parent parent, String text) {
        for (Node node : parent.getChildrenUnmodifiable()) {
            if (node instanceof Button button && text.equals(button.getText())) {
                return button;
            }
            if (node instanceof Parent child) {
                Button button = findButton(child, text);
                if (button != null) {
                    return button;
                }
            }
        }
        return null;
    }

    private static Label findLabel(Parent parent, String styleClass) {
        for (Node node : parent.getChildrenUnmodifiable()) {
            if (node instanceof Label label && label.getStyleClass()
                    .contains(styleClass)) {
                return label;
            }
            if (node instanceof Parent child) {
                Label label = findLabel(child, styleClass);
                if (label != null) {
                    return label;
                }
            }
        }
        return null;
    }
}
