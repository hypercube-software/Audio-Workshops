package com.hypercube.mpm.javafx.widgets.dialog.remote;

import com.hypercube.mpm.javafx.JavaFxTestSupport;
import com.hypercube.util.javafx.controller.DialogController;
import com.hypercube.util.javafx.controller.DialogIcon;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RemoteAccessDialogTest {

    @BeforeAll
    static void startJavaFX() throws Exception {
        JavaFxTestSupport.startToolkit();
    }

    @Test
    void validatesDraftAndUpdatesBindingsInTheLoadedFxml() throws Exception {
        JavaFxTestSupport.runOnFxThread(() -> {
            var controller = DialogController.buildDialog(RemoteAccessDialog.class, null, DialogIcon.NONE, false);
            var dialog = controller.getView();
            Button okButton = findButton(dialog, "Ok");
            Label errorLabel = findLabel(dialog, "errorLabel");
            assertNotNull(okButton);
            assertNotNull(errorLabel);

            // The model starts invalid: Ok is disabled and the error is shown.
            assertTrue(okButton.isDisabled());
            assertTrue(errorLabel.isVisible());
            assertEquals("Host is required.", errorLabel.getText());

            // A host without a port is still invalid.
            controller.hostField.setText("hypercube.serverpit.com");
            assertTrue(okButton.isDisabled());
            assertTrue(errorLabel.isVisible());
            assertEquals("Port must be a number between 1 and 65535.", errorLabel.getText());

            // A valid host and port commit the model and enable Ok.
            controller.portField.setText("10192");
            controller.passwordField.setText(" secret ");
            assertFalse(okButton.isDisabled());
            assertFalse(errorLabel.isVisible());
            assertFalse(errorLabel.isManaged());
            assertEquals("hypercube.serverpit.com", controller.getModel()
                    .getHost());
            assertEquals(10192, controller.getModel()
                    .getPort());
            assertEquals("secret", controller.getModel()
                    .getPassword());

            // An invalid port keeps the last committed values and disables Ok again.
            controller.portField.setText("70000");
            assertTrue(okButton.isDisabled());
            assertTrue(errorLabel.isVisible());
            assertEquals("Port must be a number between 1 and 65535.", errorLabel.getText());
            assertEquals(10192, controller.getModel()
                    .getPort());

            // Restoring a valid port and confirming returns the credentials.
            controller.portField.setText("10192");
            assertFalse(okButton.isDisabled());
            okButton.fire();
            assertEquals(new RemoteAccess("hypercube.serverpit.com", 10192, "secret"), controller.getResult());
        });
    }

    @Test
    void initializePrefillsTheFormAndCancelReturnsNoResult() throws Exception {
        JavaFxTestSupport.runOnFxThread(() -> {
            var controller = DialogController.buildDialog(RemoteAccessDialog.class, null, DialogIcon.NONE, false);
            var dialog = controller.getView();
            Button okButton = findButton(dialog, "Ok");
            Button cancelButton = findButton(dialog, "Cancel");
            assertNotNull(okButton);
            assertNotNull(cancelButton);

            controller.initialize("midi.example.com", "10192", "secret");

            assertEquals("midi.example.com", controller.hostField.getText());
            assertEquals("10192", controller.portField.getText());
            assertEquals("secret", controller.passwordField.getText());
            assertFalse(okButton.isDisabled());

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
