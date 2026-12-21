package com.hypercube.mpm.javafx.widgets.patch;

import com.hypercube.mpm.javafx.JavaFxTestSupport;
import com.hypercube.mpm.javafx.event.SelectionChangedEvent;
import com.hypercube.mpm.javafx.widgets.WidgetIdentifiers;
import com.hypercube.mpm.javafx.widgets.button.IconButton;
import com.hypercube.mpm.model.DeviceState;
import com.hypercube.mpm.model.DeviceStateId;
import com.hypercube.mpm.model.MainModel;
import com.hypercube.mpm.model.Patch;
import com.hypercube.util.javafx.controller.ControllerHelper;
import com.hypercube.util.javafx.model.ModelHelper;
import com.hypercube.util.javafx.view.events.EventHelper;
import javafx.event.Event;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.TableRow;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.stage.Stage;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class PatchSelectorTest {

    @BeforeAll
    static void startJavaFX() throws Exception {
        JavaFxTestSupport.startToolkit();
    }

    @Test
    void clickingAlreadySelectedPatchFiresSelectionEvent() throws Exception {
        boolean previousLaunchMode = ControllerHelper.isNonSceneBuilderLaunch();
        ControllerHelper.setNonSceneBuilderLaunch(true);
        MainModel model = MainModel.getObservableInstance();
        try {
            JavaFxTestSupport.runOnFxThread(() -> {
                model.getDeviceStates()
                        .clear();
                model.setCurrentDeviceState(null);
                DeviceState state = ModelHelper.forgeMMVM(new DeviceState());
                state.setId(new DeviceStateId("TestDevice", "TestMode", 0));
                Patch p1 = new Patch(null, "TestDevice", "TestMode", "Bank", "First", "Category", "00", null, 0, 0);
                Patch p2 = new Patch(null, "TestDevice", "TestMode", "Bank", "Second", "Category", "01", null, 0, 0);
                state.setCurrentSearchOutput(List.of(p1, p2));
                state.setCurrentPatch(p1);
                model.getDeviceStates()
                        .put(state.getId(), state);
                model.setCurrentDeviceState(state);

                PatchSelector selector = new PatchSelector();
                Stage stage = new Stage();
                stage.setScene(new Scene(selector, 600, 400));
                try {
                    stage.show();
                    selector.applyCss();
                    selector.layout();
                    PatchSelectorController controller = selector.getCtrl();
                    controller.patchList.getSelectionModel()
                            .select(p1);

                    AtomicReference<Patch> selected = new AtomicReference<>();
                    selector.addEventHandler(EventHelper.getEventType(SelectionChangedEvent.class), event -> {
                        if (WidgetIdentifiers.WIDGET_ID_PATCH.equals(event.getWidgetId())) {
                            selected.set((Patch) event.getSelectedItems()
                                    .getFirst());
                        }
                    });

                    TableRow<?> row = controller.patchList.lookupAll(".table-row-cell")
                            .stream()
                            .filter(TableRow.class::isInstance)
                            .map(TableRow.class::cast)
                            .filter(r -> r.getIndex() == 0)
                            .findFirst()
                            .orElseThrow();
                    fireMouse(row, MouseEvent.MOUSE_PRESSED);
                    fireMouse(row, MouseEvent.MOUSE_RELEASED);
                    fireMouse(row, MouseEvent.MOUSE_CLICKED);

                    assertEquals(p1, selected.get());
                    assertEquals(1, controller.patchList.getSelectionModel()
                            .getSelectedIndices()
                            .size());
                } finally {
                    stage.close();
                }
            });
        } finally {
            JavaFxTestSupport.runOnFxThread(() -> {
                model.getDeviceStates()
                        .clear();
                model.setCurrentDeviceState(null);
            });
            ControllerHelper.setNonSceneBuilderLaunch(previousLaunchMode);
        }
    }

    @Test
    void clickingStarsDoesNotFirePatchSelectionEvent() throws Exception {
        boolean previousLaunchMode = ControllerHelper.isNonSceneBuilderLaunch();
        ControllerHelper.setNonSceneBuilderLaunch(true);
        MainModel model = MainModel.getObservableInstance();
        try {
            JavaFxTestSupport.runOnFxThread(() -> {
                model.getDeviceStates()
                        .clear();
                model.setCurrentDeviceState(null);
                DeviceState state = ModelHelper.forgeMMVM(new DeviceState());
                state.setId(new DeviceStateId("TestDevice", "TestMode", 0));
                Patch p1 = new Patch(null, "TestDevice", "TestMode", "Bank", "First", "Category", "00", null, 0, 0);
                state.setCurrentSearchOutput(List.of(p1));
                state.setCurrentPatch(p1);
                model.getDeviceStates()
                        .put(state.getId(), state);
                model.setCurrentDeviceState(state);

                PatchSelector selector = new PatchSelector();
                Stage stage = new Stage();
                stage.setScene(new Scene(selector, 600, 400));
                try {
                    stage.show();
                    selector.applyCss();
                    selector.layout();
                    PatchSelectorController controller = selector.getCtrl();
                    controller.patchList.getSelectionModel()
                            .select(p1);

                    AtomicReference<Patch> selected = new AtomicReference<>();
                    selector.addEventHandler(EventHelper.getEventType(SelectionChangedEvent.class), event -> {
                        if (WidgetIdentifiers.WIDGET_ID_PATCH.equals(event.getWidgetId())) {
                            selected.set((Patch) event.getSelectedItems()
                                    .getFirst());
                        }
                    });

                    TableRow<?> row = controller.patchList.lookupAll(".table-row-cell")
                            .stream()
                            .filter(TableRow.class::isInstance)
                            .map(TableRow.class::cast)
                            .filter(r -> r.getIndex() == 0)
                            .findFirst()
                            .orElseThrow();
                    Node star = row.lookupAll("*")
                            .stream()
                            .filter(node -> node.getParent() instanceof PatchScore)
                            .findFirst()
                            .orElseThrow();
                    fireMouse(star, MouseEvent.MOUSE_PRESSED);
                    fireMouse(star, MouseEvent.MOUSE_RELEASED);
                    fireMouse(star, MouseEvent.MOUSE_CLICKED);

                    assertNull(selected.get());
                } finally {
                    stage.close();
                }
            });
        } finally {
            JavaFxTestSupport.runOnFxThread(() -> {
                model.getDeviceStates()
                        .clear();
                model.setCurrentDeviceState(null);
            });
            ControllerHelper.setNonSceneBuilderLaunch(previousLaunchMode);
        }
    }

    @Test
    void clearSearchButtonClearsPatchNameFilter() throws Exception {
        boolean previousLaunchMode = ControllerHelper.isNonSceneBuilderLaunch();
        ControllerHelper.setNonSceneBuilderLaunch(true);
        MainModel model = MainModel.getObservableInstance();
        String previousFilter = model.getCurrentPatchNameFilter();
        try {
            JavaFxTestSupport.runOnFxThread(() -> {
                model.getDeviceStates()
                        .clear();
                model.setCurrentDeviceState(null);
                DeviceState state = ModelHelper.forgeMMVM(new DeviceState());
                state.setId(new DeviceStateId("TestDevice", "TestMode", 0));
                Patch p1 = new Patch(null, "TestDevice", "TestMode", "Bank", "First", "Category", "00", null, 0, 0);
                state.setCurrentSearchOutput(List.of(p1));
                state.setCurrentPatch(p1);
                model.getDeviceStates()
                        .put(state.getId(), state);
                model.setCurrentDeviceState(state);

                PatchSelector selector = new PatchSelector();
                Stage stage = new Stage();
                stage.setScene(new Scene(selector, 600, 400));
                try {
                    stage.show();
                    selector.applyCss();
                    selector.layout();
                    PatchSelectorController controller = selector.getCtrl();
                    controller.searchFilter.setText("first");
                    assertEquals("first", model.getCurrentPatchNameFilter());
                    IconButton clearButton = (IconButton) controller.searchFilter.lookup(".filter-clear");
                    assertEquals(true, clearButton.isVisible());

                    clearButton.fire();

                    assertEquals("", controller.searchFilter.getText());
                    assertEquals("", model.getCurrentPatchNameFilter());
                    assertEquals(false, clearButton.isVisible());
                } finally {
                    stage.close();
                }
            });
        } finally {
            JavaFxTestSupport.runOnFxThread(() -> {
                model.getDeviceStates()
                        .clear();
                model.setCurrentDeviceState(null);
                model.setCurrentPatchNameFilter(previousFilter);
            });
            ControllerHelper.setNonSceneBuilderLaunch(previousLaunchMode);
        }
    }

    private static void fireMouse(javafx.scene.Node node, javafx.event.EventType<MouseEvent> type) {
        Event.fireEvent(node, new MouseEvent(type, 0, 0, 0, 0,
                MouseButton.PRIMARY, 1, false, false, false, false, true, false, false, true, false, false, null));
    }
}
