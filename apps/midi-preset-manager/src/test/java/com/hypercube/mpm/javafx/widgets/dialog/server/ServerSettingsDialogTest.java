package com.hypercube.mpm.javafx.widgets.dialog.server;

import com.hypercube.mpm.config.ServerSettings;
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

class ServerSettingsDialogTest {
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
            ServerSettings current = new ServerSettings();
            current.setSessionName("phonic-garden");
            current.setSonoBusExecutable(executablePath);
            var controller = DialogController.buildDialog(ServerSettingsDialog.class, null, DialogIcon.NONE, false);
            var dialog = controller.getView();
            controller.initialize(current, "Save");
            Button okButton = findButton(dialog, "Save");
            Label errorLabel = findLabel(dialog, "errorLabel");
            assertNotNull(okButton);
            assertNotNull(errorLabel);

            assertFalse(okButton.isDisabled());
            assertEquals("10192", controller.mpmPortField.getText());
            assertEquals("10193", controller.apiPortField.getText());
            assertEquals("55207", controller.sonoBusUdpPortField.getText());
            assertEquals("phonic-garden", controller.sessionNameField.getText());
            assertEquals("127.0.0.1:10999", controller.sonoBusServerField.getText());
            assertEquals(executablePath, controller.sonoBusExecutableField.getText());

            controller.mpmPortField.setText("70000");
            assertTrue(okButton.isDisabled());
            assertTrue(errorLabel.isVisible());

            controller.mpmPortField.setText("10192");
            controller.passwordField.setText("newpass");
            controller.sessionNameField.setText("my-session");
            assertFalse(okButton.isDisabled());
            okButton.fire();
            assertNotNull(controller.getResult());
            assertEquals(10192, controller.getResult()
                    .getMpmPort());
            assertEquals("newpass", controller.getResult()
                    .getPassword());
            assertEquals("my-session", controller.getResult()
                    .getSessionName());
            assertEquals(executablePath, controller.getResult()
                    .getSonoBusExecutable());
        });
    }

    @Test
    void locateOpensInTheFolderOfTheCurrentExecutable() throws Exception {
        Path executable = tempDir.resolve("SonoBus")
                .resolve("SonoBus.exe");
        Files.createDirectories(executable.getParent());
        Files.writeString(executable, "");
        assertNull(ServerSettingsDialogController.initialDirectory(null));
        assertNull(ServerSettingsDialogController.initialDirectory(""));
        assertNull(ServerSettingsDialogController.initialDirectory(tempDir.resolve("missing")
                .resolve("SonoBus.exe")
                .toString()));
        assertEquals(executable.getParent()
                .toFile(), ServerSettingsDialogController.initialDirectory(executable.toString()));
        assertEquals(executable.getParent()
                .toFile(), ServerSettingsDialogController.initialDirectory(executable.getParent()
                .toString()));
    }

    @Test
    void cancelReturnsNoResult() throws Exception {
        JavaFxTestSupport.runOnFxThread(() -> {
            ServerSettings current = new ServerSettings();
            current.setSessionName("phonic-garden");
            var controller = DialogController.buildDialog(ServerSettingsDialog.class, null, DialogIcon.NONE, false);
            var dialog = controller.getView();
            Button cancelButton = findButton(dialog, "Cancel");
            assertNotNull(cancelButton);
            controller.initialize(current, "Save");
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
