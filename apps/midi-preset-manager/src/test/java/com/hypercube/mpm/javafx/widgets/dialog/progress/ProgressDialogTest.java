package com.hypercube.mpm.javafx.widgets.dialog.progress;

import com.hypercube.mpm.javafx.JavaFxTestSupport;
import com.hypercube.util.javafx.controller.DialogController;
import com.hypercube.util.javafx.controller.DialogIcon;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ProgressDialogTest {

    @BeforeAll
    static void startJavaFX() throws Exception {
        JavaFxTestSupport.startToolkit();
    }

    @Test
    void patchDetailsAreHiddenByDefaultAndUpdatedWhenEnabled() throws Exception {
        JavaFxTestSupport.runOnFxThread(() -> {
            var controller = DialogController.buildDialog(ProgressDialog.class, null, DialogIcon.NONE, false);
            assertFalse(controller.patchDetails.isVisible());
            assertFalse(controller.patchDetails.isManaged());

            controller.enablePatchDetails();
            assertTrue(controller.patchDetails.isVisible());
            assertTrue(controller.patchDetails.isManaged());

            controller.updatePatchDetails(12, 234, "XG", "Ukulele", "XG 096", "Guitar", "006018");
            assertEquals("Preset 12/234", controller.textProgress.getText());
            assertEquals("XG", controller.modeValue.getText());
            assertEquals("Ukulele", controller.patchNameValue.getText());
            assertEquals("XG 096", controller.bankNameValue.getText());
            assertEquals("Guitar", controller.categoryValue.getText());
            assertEquals("006018", controller.presetCmdValue.getText());

            controller.updatePatchDetails(13, 234, null, null, null, null, "");
            assertEquals("Preset 13/234", controller.textProgress.getText());
            assertEquals("-", controller.modeValue.getText());
            assertEquals("-", controller.patchNameValue.getText());
            assertEquals("-", controller.bankNameValue.getText());
            assertEquals("-", controller.categoryValue.getText());
            assertEquals("-", controller.presetCmdValue.getText());
        });
    }
}
