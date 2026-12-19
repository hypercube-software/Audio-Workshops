package com.hypercube.mpm.javafx.widgets.hexa;

import com.hypercube.mpm.javafx.JavaFxTestSupport;
import com.hypercube.util.javafx.controller.ControllerHelper;
import javafx.scene.Scene;
import javafx.scene.control.ListView;
import javafx.stage.Stage;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HexaDataViewerTest {

    @BeforeAll
    static void startJavaFX() throws Exception {
        JavaFxTestSupport.startToolkit();
    }

    @Test
    void dataIsSplitIntoRowsAndSelectionTextIsComputed() throws Exception {
        boolean previousLaunchMode = ControllerHelper.isNonSceneBuilderLaunch();
        ControllerHelper.setNonSceneBuilderLaunch(true);
        try {
            JavaFxTestSupport.runOnFxThread(() -> {
                HexaDataViewer viewer = new HexaDataViewer();
                Stage stage = new Stage();
                stage.setScene(new Scene(viewer, 800, 400));
                try {
                    stage.show();
                    @SuppressWarnings("unchecked")
                    ListView<byte[]> list = (ListView<byte[]>) viewer.lookup("#hexListView");
                    assertNotNull(list);

                    byte[] payload = new byte[30];
                    for (int i = 0; i < payload.length; i++) {
                        payload[i] = (byte) i;
                    }
                    viewer.setData(new DataViewerPayload(payload));

                    assertEquals(3, list.getItems()
                            .size());
                    assertEquals(HexaDataViewerController.ROW_SIZE, list.getItems()
                            .get(0).length);
                    assertEquals(HexaDataViewerController.ROW_SIZE, list.getItems()
                            .get(1).length);
                    assertEquals(2, list.getItems()
                            .get(2).length);
                    assertEquals(0, list.getItems()
                            .get(0)[0]);
                    assertEquals(13, list.getItems()
                            .get(0)[13]);
                    assertEquals(14, list.getItems()
                            .get(1)[0]);
                    assertEquals(29, list.getItems()
                            .get(2)[1]);

                    viewer.setGridHeight(5);
                    assertEquals(200.0, list.getPrefHeight());

                    viewer.setSelectionStart(3);
                    viewer.setSelectionEnd(6);
                    assertEquals("Selection: [$03,$06] or [03,06] Size: $04 04", viewer.getSelection());

                    // Reversed selection endpoints are normalized.
                    viewer.setSelectionStart(6);
                    viewer.setSelectionEnd(3);
                    assertEquals("Selection: [$03,$06] or [03,06] Size: $04 04", viewer.getSelection());

                    viewer.setSelectionEnd(-1);
                    assertEquals("", viewer.getSelection());

                    viewer.getCtrl()
                            .clear();
                    assertTrue(list.getItems()
                            .isEmpty());
                } finally {
                    stage.close();
                }
            });
        } finally {
            ControllerHelper.setNonSceneBuilderLaunch(previousLaunchMode);
        }
    }
}
