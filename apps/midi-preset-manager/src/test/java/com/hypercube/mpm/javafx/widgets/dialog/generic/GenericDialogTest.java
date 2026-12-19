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
