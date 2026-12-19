package com.hypercube.mpm.javafx.widgets.patch;

import com.hypercube.mpm.javafx.JavaFxTestSupport;
import com.hypercube.mpm.javafx.event.PatchScoreChangedEvent;
import com.hypercube.mpm.javafx.event.ScoreChangedEvent;
import com.hypercube.mpm.model.Patch;
import com.hypercube.util.javafx.controller.ControllerHelper;
import com.hypercube.util.javafx.view.events.EventHelper;
import javafx.event.Event;
import javafx.scene.Scene;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.stage.Stage;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PatchScoreTest {

    @BeforeAll
    static void startJavaFX() throws Exception {
        JavaFxTestSupport.startToolkit();
    }

    @Test
    void scorePropertyUpdatesStarVisibilityAndOpacity() throws Exception {
        boolean previousLaunchMode = ControllerHelper.isNonSceneBuilderLaunch();
        ControllerHelper.setNonSceneBuilderLaunch(true);
        try {
            JavaFxTestSupport.runOnFxThread(() -> {
                PatchScore scoreView = new PatchScore();
                Stage stage = new Stage();
                stage.setScene(new Scene(scoreView, 200, 50));
                try {
                    stage.show();
                    var controller = scoreView.getCtrl();

                    scoreView.setScore("3");
                    assertTrue(controller.star1.isVisible());
                    assertTrue(controller.star3.isVisible());
                    assertOpacity(controller.star1, "1.000000");
                    assertOpacity(controller.star3, "1.000000");
                    assertOpacity(controller.star4, "0.200000");
                    assertOpacity(controller.star5, "0.200000");

                    scoreView.setScore("0");
                    assertOpacity(controller.star1, "0.200000");
                    assertOpacity(controller.star5, "0.200000");

                    scoreView.setScore("-1");
                    assertFalse(controller.star1.isVisible());
                    assertFalse(controller.star5.isVisible());
                } finally {
                    stage.close();
                }
            });
        } finally {
            ControllerHelper.setNonSceneBuilderLaunch(previousLaunchMode);
        }
    }

    @Test
    void clicksChangeThePatchScoreAndFireDomainEvents() throws Exception {
        boolean previousLaunchMode = ControllerHelper.isNonSceneBuilderLaunch();
        ControllerHelper.setNonSceneBuilderLaunch(true);
        try {
            JavaFxTestSupport.runOnFxThread(() -> {
                PatchScore scoreView = new PatchScore();
                Stage stage = new Stage();
                stage.setScene(new Scene(scoreView, 200, 50));
                try {
                    stage.show();
                    var controller = scoreView.getCtrl();
                    Patch patch = new Patch();
                    patch.setName("Pad");
                    patch.setScore(4);

                    AtomicReference<Patch> changedPatch = new AtomicReference<>();
                    scoreView.addEventHandler(EventHelper.getEventType(PatchScoreChangedEvent.class), event -> changedPatch.set(event.getPatch()));

                    controller.update(patch);
                    assertOpacity(controller.star4, "1.000000");
                    assertOpacity(controller.star5, "0.200000");

                    click(controller.star2);
                    assertEquals(2, patch.getScore());
                    assertSame(patch, changedPatch.get());
                    assertOpacity(controller.star2, "1.000000");
                    assertOpacity(controller.star3, "0.200000");

                    // Clicking the current score clears it.
                    click(controller.star2);
                    assertEquals(0, patch.getScore());
                    assertSame(patch, changedPatch.get());
                    assertOpacity(controller.star1, "0.200000");

                    controller.update(null);
                    assertFalse(controller.star1.isVisible());

                    // Without a patch, the widget behaves as a score filter.
                    AtomicReference<Integer> scoreFilter = new AtomicReference<>();
                    scoreView.addEventHandler(EventHelper.getEventType(ScoreChangedEvent.class), event -> scoreFilter.set(event.getScore()));
                    click(controller.star3);
                    assertEquals(3, scoreFilter.get());
                } finally {
                    stage.close();
                }
            });
        } finally {
            ControllerHelper.setNonSceneBuilderLaunch(previousLaunchMode);
        }
    }

    private static void click(javafx.scene.Node node) {
        Event.fireEvent(node, new MouseEvent(MouseEvent.MOUSE_CLICKED, 0, 0, 0, 0,
                MouseButton.PRIMARY, 1, false, false, false, false, true, false, false, true, false, false, null));
    }

    private static void assertOpacity(javafx.scene.image.ImageView star, String opacity) {
        assertTrue(star.getStyle()
                .contains("-fx-opacity: " + opacity + ";"), star.getStyle());
    }
}
