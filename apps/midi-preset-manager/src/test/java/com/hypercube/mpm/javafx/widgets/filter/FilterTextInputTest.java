package com.hypercube.mpm.javafx.widgets.filter;

import com.hypercube.mpm.javafx.JavaFxTestSupport;
import com.hypercube.util.javafx.controller.ControllerHelper;
import com.hypercube.util.javafx.view.events.EventHelper;
import javafx.event.ActionEvent;
import javafx.scene.Scene;
import javafx.stage.Stage;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FilterTextInputTest {

    @BeforeAll
    static void startJavaFX() throws Exception {
        JavaFxTestSupport.startToolkit();
    }

    @Test
    void textIsSynchronizedWithTheInputAndClearButtonIsOnlyVisibleWhenNotEmpty() throws Exception {
        boolean previousLaunchMode = ControllerHelper.isNonSceneBuilderLaunch();
        ControllerHelper.setNonSceneBuilderLaunch(true);
        try {
            JavaFxTestSupport.runOnFxThread(() -> {
                FilterTextInput input = new FilterTextInput();
                input.setPromptText("Filter parameters...");
                Stage stage = new Stage();
                stage.setScene(new Scene(input, 300, 50));
                try {
                    stage.show();
                    FilterTextInputController controller = input.getCtrl();
                    assertEquals("", input.getText());
                    assertEquals("Filter parameters...", controller.textField.getPromptText());
                    assertFalse(controller.clearButton.isVisible());

                    input.setText("attack");
                    assertEquals("attack", controller.textField.getText());
                    assertTrue(controller.clearButton.isVisible());

                    controller.textField.setText("filter");
                    assertEquals("filter", input.getText());
                    assertTrue(controller.clearButton.isVisible());

                    List<String> events = new ArrayList<>();
                    input.addEventHandler(EventHelper.getEventType(FilterChangedEvent.class),
                            event -> events.add(event.getFilter()));

                    controller.onAction(new ActionEvent());
                    assertEquals(List.of("filter"), events);

                    controller.onClear(new ActionEvent());
                    assertEquals("", input.getText());
                    assertEquals("", controller.textField.getText());
                    assertFalse(controller.clearButton.isVisible());
                    assertEquals(List.of("filter", ""), events);
                } finally {
                    stage.close();
                }
            });
        } finally {
            ControllerHelper.setNonSceneBuilderLaunch(previousLaunchMode);
        }
    }
}
