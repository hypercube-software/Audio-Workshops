package com.hypercube.mpm.javafx.widgets.attribute;

import com.hypercube.mpm.javafx.JavaFxTestSupport;
import com.hypercube.mpm.model.MainModel;
import com.hypercube.util.javafx.controller.ControllerHelper;
import javafx.scene.Scene;
import javafx.scene.control.SelectionMode;
import javafx.stage.Stage;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AttributeSelectorTest {

    @BeforeAll
    static void startJavaFX() throws Exception {
        JavaFxTestSupport.startToolkit();
    }

    @Test
    void widgetPropertiesDriveTitleButtonsAndSelectionMode() throws Exception {
        boolean previousLaunchMode = ControllerHelper.isNonSceneBuilderLaunch();
        ControllerHelper.setNonSceneBuilderLaunch(true);
        try {
            JavaFxTestSupport.runOnFxThread(() -> {
                AttributeSelector selector = new AttributeSelector();
                Stage stage = new Stage();
                stage.setScene(new Scene(selector, 300, 300));
                try {
                    stage.show();
                    var controller = selector.getCtrl();

                    selector.setTitle("Banks");
                    assertEquals("Banks", controller.label.getText());

                    // The edit buttons default to hidden when editButtons is false.
                    assertFalse(controller.addButton.isVisible());
                    assertFalse(controller.addButton.isManaged());
                    assertFalse(controller.removeButton.isVisible());
                    assertFalse(controller.removeButton.isManaged());

                    selector.setEditButtons(true);
                    assertTrue(controller.addButton.isVisible());
                    assertTrue(controller.addButton.isManaged());
                    assertTrue(controller.removeButton.isVisible());
                    assertTrue(controller.removeButton.isManaged());

                    selector.setEditButtons(false);
                    assertFalse(controller.addButton.isVisible());
                    assertFalse(controller.addButton.isManaged());

                    selector.setAllowMultiSelection("true");
                    assertEquals(SelectionMode.MULTIPLE, controller.attributes.getSelectionModel()
                            .getSelectionMode());
                    selector.setAllowMultiSelection("false");
                    assertEquals(SelectionMode.SINGLE, controller.attributes.getSelectionModel()
                            .getSelectionMode());
                } finally {
                    stage.close();
                }
            });
        } finally {
            ControllerHelper.setNonSceneBuilderLaunch(previousLaunchMode);
        }
    }

    @Test
    void dataSourceAndSelectedItemsFollowTheObservableModel() throws Exception {
        boolean previousLaunchMode = ControllerHelper.isNonSceneBuilderLaunch();
        MainModel model = MainModel.getObservableInstance();
        List<String> previousDevices = model.getDevices();
        String previousSelectedDevice = model.getSelectedDevice();
        ControllerHelper.setNonSceneBuilderLaunch(true);
        try {
            model.setDevices(List.of("MPK-261", "Micron", "Blofeld"));
            model.setSelectedDevice("Micron");
            JavaFxTestSupport.runOnFxThread(() -> {
                AttributeSelector selector = new AttributeSelector();
                Stage stage = new Stage();
                stage.setScene(new Scene(selector, 300, 300));
                try {
                    selector.setDataSource("model.devices");
                    selector.setSelectedItems("model.selectedDevice");
                    selector.setAllowMultiSelection("true");
                    stage.show();
                    var controller = selector.getCtrl();

                    assertEquals(3, controller.attributes.getItems()
                            .size());
                    assertEquals("MPK-261", controller.attributes.getItems()
                            .get(0));
                    assertEquals("Micron", controller.attributes.getSelectionModel()
                            .getSelectedItem());

                    // A programmatic model change updates the view selection.
                    model.setSelectedDevice("Blofeld");
                    assertEquals("Blofeld", controller.attributes.getSelectionModel()
                            .getSelectedItem());

                    // A programmatic list change updates the list items.
                    model.setDevices(List.of("MPK-261", "Micron"));
                    assertEquals(2, controller.attributes.getItems()
                            .size());
                } finally {
                    stage.close();
                }
            });
        } finally {
            model.setDevices(previousDevices);
            model.setSelectedDevice(previousSelectedDevice);
            ControllerHelper.setNonSceneBuilderLaunch(previousLaunchMode);
        }
    }
}
