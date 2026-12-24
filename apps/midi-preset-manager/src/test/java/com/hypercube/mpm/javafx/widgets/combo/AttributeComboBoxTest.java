package com.hypercube.mpm.javafx.widgets.combo;

import com.hypercube.mpm.javafx.JavaFxTestSupport;
import com.hypercube.mpm.model.MainModel;
import com.hypercube.util.javafx.controller.ControllerHelper;
import javafx.scene.Scene;
import javafx.stage.Stage;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class AttributeComboBoxTest {
    @BeforeAll
    static void startJavaFX() throws Exception {
        JavaFxTestSupport.startToolkit();
    }

    @Test
    void doesNotDisplayASelectedValueMissingFromTheDataSource() throws Exception {
        boolean previousLaunchMode = ControllerHelper.isNonSceneBuilderLaunch();
        MainModel model = MainModel.getObservableInstance();
        List<String> previousDevices = model.getDevices();
        String previousSelectedDevice = model.getSelectedDevice();
        ControllerHelper.setNonSceneBuilderLaunch(true);
        try {
            model.setDevices(List.of("CS1x", "Fantom-XR"));
            model.setSelectedDevice("GhostSynth");
            JavaFxTestSupport.runOnFxThread(() -> {
                AttributeComboBox combo = new AttributeComboBox();
                Stage stage = new Stage();
                stage.setScene(new Scene(combo, 300, 100));
                try {
                    combo.setDataSource("model.devices");
                    combo.setSelectedItem("model.selectedDevice");
                    stage.show();
                    var controller = combo.getCtrl();

                    assertNull(controller.attributes.getSelectionModel()
                            .getSelectedItem());

                    model.setSelectedDevice("CS1x");
                    assertEquals("CS1x", controller.attributes.getSelectionModel()
                            .getSelectedItem());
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
