package com.hypercube.mpm.javafx.widgets.dialog.generic;

import com.hypercube.mpm.javafx.JavaFxTestSupport;
import com.hypercube.util.javafx.controller.DialogController;
import com.hypercube.util.javafx.controller.DialogIcon;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GenericDialogTest {

    @BeforeAll
    static void startJavaFX() throws Exception {
        JavaFxTestSupport.startToolkit();
    }

    @Test
    void behaviourControlsTheVisibleWidgetsAndInputTextIsBound() throws Exception {
        JavaFxTestSupport.runOnFxThread(() -> {
            var controller = DialogController.buildDialog(GenericDialog.class, null, DialogIcon.INFO, false);
            var dialog = controller.getView();

            controller.setBehaviour(GenericDialogBehaviour.NORMAL);
            assertFalse(controller.textInput.isVisible());
            assertFalse(controller.textInput.isManaged());
            assertFalse(controller.cancelButton.isVisible());
            assertFalse(controller.cancelButton.isManaged());

            controller.setBehaviour(GenericDialogBehaviour.CANCELLABLE);
            assertFalse(controller.textInput.isVisible());
            assertFalse(controller.textInput.isManaged());
            assertTrue(controller.cancelButton.isVisible());
            assertTrue(controller.cancelButton.isManaged());

            controller.setBehaviour(GenericDialogBehaviour.EDITABLE);
            assertTrue(controller.textInput.isVisible());
            assertTrue(controller.textInput.isManaged());
            assertTrue(controller.cancelButton.isVisible());
            assertTrue(controller.cancelButton.isManaged());

            controller.updateText("Header", "Message");
            assertEquals("Header", controller.textHeader.getText());
            assertEquals("Message", controller.textMessage.getText());

            controller.textInput.setText("new value");
            assertEquals("new value", dialog.getTextValue());

            AtomicBoolean callbackRun = new AtomicBoolean();
            controller.setOnCloseCallback(() -> callbackRun.set(true));
            controller.onCloseButton(null);
            assertFalse(controller.isCancelled());
            assertTrue(callbackRun.get());
        });
    }

    @Test
    void longMessagesWrapInsideTheDialogWidth() throws Exception {
        JavaFxTestSupport.runOnFxThread(() -> {
            var controller = DialogController.buildDialog(GenericDialog.class, null, DialogIcon.ERROR, false);
            var dialog = controller.getView();
            controller.setBehaviour(GenericDialogBehaviour.NORMAL);
            controller.updateText("Unable to start client",
                    "The client could not be started:\n"
                            + "Unable to query the MPM session at mpm.phonic-garden.com:443: "
                            + "WebSocket connection closed before the session config response");
            controller.show();
            try {
                dialog.applyCss();
                dialog.layout();

                assertTrue(controller.textMessage.isWrapText());
                assertTrue(controller.textMessage.getWidth() <= 500.0,
                        "message should stay inside the dialog width, got " + controller.textMessage.getWidth());
                assertTrue(controller.textMessage.getHeight() > 30.0,
                        "long message should wrap on several lines, got height " + controller.textMessage.getHeight());
                assertTrue(dialog.getWidth() < 700.0,
                        "dialog should not grow with the message length, got " + dialog.getWidth());
            } finally {
                controller.close();
            }
        });
    }

    @Test
    void cancelClearsTheInputValueAndMarksTheDialogCancelled() throws Exception {
        JavaFxTestSupport.runOnFxThread(() -> {
            var controller = DialogController.buildDialog(GenericDialog.class, null, DialogIcon.INFO, false);
            var dialog = controller.getView();
            controller.setBehaviour(GenericDialogBehaviour.EDITABLE);
            controller.updateText("Header", "Message");
            controller.textInput.setText("draft");

            controller.onCancelButton(null);

            assertTrue(controller.isCancelled());
            assertNull(dialog.getTextValue());
        });
    }
}
