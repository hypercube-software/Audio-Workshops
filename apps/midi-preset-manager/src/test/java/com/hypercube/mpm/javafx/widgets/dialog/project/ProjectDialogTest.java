package com.hypercube.mpm.javafx.widgets.dialog.project;

import com.hypercube.mpm.app.DeviceStateManager;
import com.hypercube.mpm.config.ConfigurationService;
import com.hypercube.mpm.config.ProjectConfiguration;
import com.hypercube.mpm.javafx.JavaFxTestSupport;
import com.hypercube.mpm.javafx.widgets.button.IconButton;
import com.hypercube.mpm.javafx.widgets.dialog.MpmDialogLayout;
import com.hypercube.mpm.model.DeviceState;
import com.hypercube.mpm.model.DeviceStateId;
import com.hypercube.mpm.model.MainModel;
import com.hypercube.mpm.model.Patch;
import com.hypercube.util.javafx.controller.DialogController;
import com.hypercube.util.javafx.controller.DialogIcon;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Label;
import javafx.scene.layout.GridPane;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ProjectDialogTest {

    @BeforeAll
    static void startJavaFX() throws Exception {
        JavaFxTestSupport.startToolkit();
    }

    @Test
    void projectDialogFxmlLoadsAndBindsSelectionState() throws Exception {
        MainModel model = MainModel.getObservableInstance();
        DeviceState state = new DeviceState();
        state.setId(new DeviceStateId("TestDevice", "TestMode", 0));
        state.setCurrentPatch(new Patch(null, "TestDevice", "TestMode", "Bank", "Patch", "Category", "00", null, 0, 0));
        model.getDeviceStates()
                .put(state.getId(), state);

        try {
            runOnFxThread(() -> {
                ProjectDialogController controller = DialogController.buildDialog(ProjectDialog.class, null, DialogIcon.NONE, false);
                ProjectDialog dialog = controller.getView();
                assertNotNull(controller);
                assertNotNull(dialog.getTitle());
                assertEquals("Project Editor", dialog.getTitle());

                Parent root = controller.getDialogStage()
                        .getScene()
                        .getRoot();
                MpmDialogLayout layout = assertInstanceOf(MpmDialogLayout.class, root);
                assertInsets(layout.getPadding(), 20, 20, 20, 20);
                GridPane card = findGridPane(root, "mpmDialog");
                assertNotNull(card);
                assertInsets(card.getPadding(), 20, 24, 20, 24);
                Label title = findLabel(root, "dialogTitle");
                assertNotNull(title);
                assertEquals("Project Editor", title.getText());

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

    @Test
    void actionsRecallDeleteAndSaveSelectedStates() throws Exception {
        MainModel model = MainModel.getObservableInstance();
        DeviceState state = new DeviceState();
        state.setId(new DeviceStateId("ActionDevice", "ActionMode", 0));
        state.setCurrentPatch(new Patch(null, "ActionDevice", "ActionMode", "Bank", "Patch", "Category", "00", null, 0, 0));
        model.getDeviceStates()
                .put(state.getId(), state);

        try {
            runOnFxThread(() -> {
                ConfigurationService configurationService = mock(ConfigurationService.class);
                ProjectConfiguration configuration = mock(ProjectConfiguration.class);
                DeviceStateManager deviceStateManager = mock(DeviceStateManager.class);
                when(configurationService.getProjectConfiguration()).thenReturn(configuration);

                ProjectDialogController controller = DialogController.buildDialog(ProjectDialog.class, null, DialogIcon.NONE, false);
                injectField(controller, "configurationService", configurationService);
                injectField(controller, "deviceStateManager", deviceStateManager);
                ProjectDialog dialog = controller.getView();

                controller.getStatesList()
                        .getSelectionModel()
                        .select(state);

                IconButton recallButton = findButton(dialog, "Recall selection");
                IconButton deleteButton = findButton(dialog, "Delete");
                IconButton saveButton = findButton(dialog, "Save to disk");
                assertNotNull(recallButton);
                assertNotNull(deleteButton);
                assertNotNull(saveButton);

                recallButton.fire();
                verify(deviceStateManager).recallDeviceStates(List.of(state));

                deleteButton.fire();
                assertTrue(controller.getStatesList()
                        .getItems()
                        .isEmpty());
                assertTrue(deleteButton.isDisabled());
                assertTrue(recallButton.isDisabled());

                saveButton.fire();
                verify(configuration).removeSelectedPatches(List.of(state));
                verify(configurationService).saveConfig();
                assertNull(state.getCurrentPatch());
            });
        } finally {
            model.getDeviceStates()
                    .remove(state.getId());
        }
    }

    private static void injectField(Object target, String name, Object value) {
        try {
            Field field = target.getClass()
                    .getDeclaredField(name);
            field.setAccessible(true);
            field.set(target, value);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError("Unable to inject " + name, e);
        }
    }

    private static void runOnFxThread(Runnable action) throws Exception {
        JavaFxTestSupport.runOnFxThread(action::run);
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

    private static GridPane findGridPane(Parent parent, String styleClass) {
        for (Node node : parent.getChildrenUnmodifiable()) {
            if (node instanceof GridPane gridPane && gridPane.getStyleClass()
                    .contains(styleClass)) {
                return gridPane;
            }
            if (node instanceof Parent child) {
                GridPane gridPane = findGridPane(child, styleClass);
                if (gridPane != null) {
                    return gridPane;
                }
            }
        }
        return null;
    }

    private static void assertInsets(Insets insets, double top, double right, double bottom, double left) {
        assertNotNull(insets);
        assertEquals(top, insets.getTop());
        assertEquals(right, insets.getRight());
        assertEquals(bottom, insets.getBottom());
        assertEquals(left, insets.getLeft());
    }
}
