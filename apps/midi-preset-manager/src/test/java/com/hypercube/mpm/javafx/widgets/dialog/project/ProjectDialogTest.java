package com.hypercube.mpm.javafx.widgets.dialog.project;

import com.hypercube.mpm.javafx.widgets.button.IconButton;
import com.hypercube.mpm.model.DeviceState;
import com.hypercube.mpm.model.DeviceStateId;
import com.hypercube.mpm.model.MainModel;
import com.hypercube.mpm.model.Patch;
import javafx.application.Platform;
import javafx.scene.Node;
import javafx.scene.Parent;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ProjectDialogTest {

    @BeforeAll
    static void startJavaFX() throws InterruptedException {
        CountDownLatch latch = new CountDownLatch(1);
        try {
            Platform.startup(latch::countDown);
        } catch (IllegalStateException alreadyStarted) {
            latch.countDown();
        }
        assertTrue(latch.await(10, TimeUnit.SECONDS), "JavaFX toolkit did not start");
    }

    @Test
    void projectDialogFxmlLoadsAndBindsSelectionState() throws InterruptedException {
        MainModel model = MainModel.getObservableInstance();
        DeviceState state = new DeviceState();
        state.setId(new DeviceStateId("TestDevice", "TestMode", 0));
        state.setCurrentPatch(new Patch(null, "TestDevice", "TestMode", "Bank", "Patch", "Category", "00", null, 0, 0));
        model.getDeviceStates()
                .put(state.getId(), state);

        try {
            runOnFxThread(() -> {
                ProjectDialog dialog = new ProjectDialog();
                assertNotNull(dialog.getCtrl());
                assertNotNull(dialog.getCtrl()
                        .getStatesList());

                IconButton deleteButton = findButton(dialog, "Delete");
                IconButton recallButton = findButton(dialog, "Recall selection");
                assertNotNull(deleteButton);
                assertNotNull(recallButton);
                assertTrue(deleteButton.isDisabled());
                assertTrue(recallButton.isDisabled());

                dialog.getCtrl()
                        .getStatesList()
                        .getSelectionModel()
                        .selectFirst();
                assertFalse(deleteButton.isDisabled());
                assertFalse(recallButton.isDisabled());
            });
        } finally {
            model.getDeviceStates()
                    .remove(state.getId());
        }
    }

    private static void runOnFxThread(Runnable action) throws InterruptedException {
        CountDownLatch latch = new CountDownLatch(1);
        AtomicReference<Throwable> failure = new AtomicReference<>();
        Platform.runLater(() -> {
            try {
                action.run();
            } catch (Throwable t) {
                failure.set(t);
            } finally {
                latch.countDown();
            }
        });
        assertTrue(latch.await(10, TimeUnit.SECONDS), "JavaFX action timed out");
        if (failure.get() != null) {
            throw new AssertionError("ProjectDialog test failed on the JavaFX thread", failure.get());
        }
    }

    private static IconButton findButton(Parent parent, String text) {
        for (Node node : parent.getChildrenUnmodifiable()) {
            if (node instanceof IconButton button && text.equals(button.getText())) {
                return button;
            }
            if (node instanceof Parent child) {
                IconButton button = findButton(child, text);
                if (button != null) {
                    return button;
                }
            }
        }
        return null;
    }
}
