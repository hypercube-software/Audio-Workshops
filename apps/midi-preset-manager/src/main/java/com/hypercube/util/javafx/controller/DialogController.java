package com.hypercube.util.javafx.controller;

import com.hypercube.mpm.javafx.error.ApplicationError;
import com.hypercube.mpm.javafx.widgets.dialog.MpmDialog;
import com.hypercube.mpm.javafx.widgets.dialog.MpmDialogLayout;
import com.hypercube.util.javafx.view.View;
import javafx.application.Platform;
import javafx.beans.value.ChangeListener;
import javafx.geometry.Rectangle2D;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.paint.Color;
import javafx.stage.Modality;
import javafx.stage.Screen;
import javafx.stage.Stage;
import javafx.stage.StageStyle;
import javafx.stage.Window;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;

import java.lang.reflect.InvocationTargetException;

@Slf4j
public class DialogController<V extends Node, M> extends Controller<V, M> {
    protected DialogIcon dialogIcon;
    @Getter
    protected Stage dialogStage;
    private double xOffset = 0;
    private double yOffset = 0;
    private com.hypercube.mpm.javafx.widgets.dialog.MpmDialogLayoutController layoutController;

    public static <C extends DialogController<?, ?>, ViewClass extends View<C>> C buildDialog(Class<ViewClass> viewClass, Window owner, DialogIcon dialogIcon, boolean modal) {
        try {
            // Creating the view will automatically load the FXML and create the controller for us
            ViewClass dialog = viewClass.getDeclaredConstructor()
                    .newInstance();
            Parent root = (Parent) dialog;
            boolean wrapped = false;
            MpmDialogLayout layout = null;
            if (dialog instanceof MpmDialog mpmDialog) {
                layout = new MpmDialogLayout();
                layout.getCtrl()
                        .setTitle(mpmDialog.getTitle());
                layout.getCtrl()
                        .setContent(mpmDialog);
                root = layout;
                wrapped = true;
            }
            Stage dialogStage = new Stage();
            dialogStage.initOwner(owner);
            dialogStage.setAlwaysOnTop(modal);
            dialogStage.initModality(modal ? Modality.APPLICATION_MODAL : Modality.NONE);
            dialogStage.initStyle(StageStyle.TRANSPARENT);
            dialogStage.setScene(new Scene(root, Color.TRANSPARENT));
            dialog.getCtrl().dialogStage = dialogStage;
            dialog.getCtrl().dialogIcon = dialogIcon;
            if (wrapped) {
                DialogController<?, ?> controller = (DialogController<?, ?>) dialog.getCtrl();
                controller.layoutController = layout.getCtrl();
                controller.makeDialogDraggable(root);
            }
            return dialog.getCtrl();
        } catch (InstantiationException | IllegalAccessException | InvocationTargetException |
                 NoSuchMethodException e) {
            throw new ApplicationError("Unable to create view class " + viewClass.getName(), e);
        }

    }

    /**
     * Build a non-modal window with the operating system decorations, so the user can move and
     * resize it like a regular window. Unlike {@link #buildDialog}, the content root is not
     * draggable: the title bar handles that.
     */
    public static <C extends DialogController<?, ?>, ViewClass extends View<C>> C buildWindow(Class<ViewClass> viewClass, Window owner) {
        try {
            ViewClass dialog = viewClass.getDeclaredConstructor()
                    .newInstance();
            Stage window = new Stage();
            window.initModality(Modality.NONE);
            window.initStyle(StageStyle.DECORATED);
            window.setScene(new Scene((Parent) dialog));
            // Do not initOwner: an owned window stays above its owner on Windows. Instead, close
            // this independent window when the main window is closed.
            if (owner != null) {
                ChangeListener<Boolean> ownerShowingListener = (observable, wasShowing, isShowing) -> {
                    if (!isShowing) {
                        window.close();
                    }
                };
                owner.showingProperty()
                        .addListener(ownerShowingListener);
                window.setOnHidden(event -> owner.showingProperty()
                        .removeListener(ownerShowingListener));
            }
            dialog.getCtrl().dialogStage = window;
            return dialog.getCtrl();
        } catch (InstantiationException | IllegalAccessException | InvocationTargetException |
                 NoSuchMethodException e) {
            throw new ApplicationError("Unable to create view class " + viewClass.getName(), e);
        }
    }

    public void setTitle(String title) {
        if (dialogStage != null) {
            dialogStage.setTitle(title);
        }
        if (layoutController != null) {
            layoutController.setTitle(title);
        }
    }

    public void show() {
        showStage(false);
    }

    public void showAndWait() {
        showStage(true);
    }

    private void showStage(boolean wait) {
        if (dialogStage == null) {
            return;
        }
        if (!dialogStage.isShowing()) {
            dialogStage.sizeToScene();
            centerOnOwnerOrScreen(dialogStage);
            // Windows can reposition an owned transparent stage when its native peer is created.
            // Reposition once the stage is shown, while it is still invisible to avoid a flash.
            dialogStage.setOpacity(0);
            dialogStage.setOnShown(event -> Platform.runLater(() -> {
                centerOnOwnerOrScreen(dialogStage);
                dialogStage.setOpacity(1);
            }));
        }
        if (wait) {
            dialogStage.showAndWait();
        } else {
            dialogStage.show();
        }
    }

    /**
     * Center the stage over its owner window, clamped to the visual bounds of the owner's screen.
     * Without a visible owner, fall back to centering on the primary screen.
     */
    public static void centerOnOwnerOrScreen(Stage stage) {
        if (stage == null) {
            return;
        }
        Window owner = stage.getOwner();
        double dialogWidth = dialogWidth(stage);
        double dialogHeight = dialogHeight(stage);
        if (owner == null || !owner.isShowing() || owner.getWidth() <= 0 || owner.getHeight() <= 0) {
            centerOnScreen(stage, Screen.getPrimary(), dialogWidth, dialogHeight);
            return;
        }
        Screen screen = screenFor(owner);
        Rectangle2D bounds = screen.getVisualBounds();
        double x = owner.getX() + (owner.getWidth() - dialogWidth) / 2;
        double y = owner.getY() + (owner.getHeight() - dialogHeight) / 2;
        x = Math.max(bounds.getMinX(), Math.min(bounds.getMaxX() - dialogWidth, x));
        y = Math.max(bounds.getMinY(), Math.min(bounds.getMaxY() - dialogHeight, y));
        stage.setX(x);
        stage.setY(y);
        log.info("Center dialog '{}' at ({}, {}) size {}x{} over owner ({}, {}) size {}x{}",
                stage.getTitle(), x, y, dialogWidth, dialogHeight,
                owner.getX(), owner.getY(), owner.getWidth(), owner.getHeight());
    }

    private static double dialogWidth(Stage stage) {
        double width = stage.getWidth();
        if (width > 0) {
            return width;
        }
        Parent root = stage.getScene() == null ? null : stage.getScene()
                .getRoot();
        if (root == null) {
            return 0;
        }
        root.applyCss();
        root.layout();
        return root.getLayoutBounds()
                .getWidth();
    }

    private static double dialogHeight(Stage stage) {
        double height = stage.getHeight();
        if (height > 0) {
            return height;
        }
        Parent root = stage.getScene() == null ? null : stage.getScene()
                .getRoot();
        if (root == null) {
            return 0;
        }
        root.applyCss();
        root.layout();
        return root.getLayoutBounds()
                .getHeight();
    }

    private static void centerOnScreen(Stage stage, Screen screen, double dialogWidth, double dialogHeight) {
        Rectangle2D bounds = screen.getVisualBounds();
        double x = bounds.getMinX() + Math.max(0, (bounds.getWidth() - dialogWidth) / 2);
        double y = bounds.getMinY() + Math.max(0, (bounds.getHeight() - dialogHeight) / 2);
        stage.setX(x);
        stage.setY(y);
        log.info("Center dialog '{}' on screen at ({}, {}) size {}x{} (screen visual bounds {}x{} at {}, {})",
                stage.getTitle(), x, y, dialogWidth, dialogHeight,
                bounds.getWidth(), bounds.getHeight(), bounds.getMinX(), bounds.getMinY());
    }

    private static Screen screenFor(Window window) {
        double centerX = window.getX() + window.getWidth() / 2;
        double centerY = window.getY() + window.getHeight() / 2;
        var screens = Screen.getScreensForRectangle(centerX, centerY, 1, 1);
        return screens.isEmpty() ? Screen.getPrimary() : screens.getFirst();
    }

    public void close() {
        if (dialogStage != null) {
            dialogStage.close();
        }
    }

    @Override
    public void onViewLoaded() {
        if (!(getView() instanceof MpmDialog)) {
            makeDialogDraggable(getView());
        }
    }

    private void makeDialogDraggable(Node node) {
        node.setOnMousePressed(event -> {
            if (!isBorderlessStage()) {
                return;
            }
            xOffset = event.getSceneX();
            yOffset = event.getSceneY();
        });

        node.setOnMouseDragged(event -> {
            if (!isBorderlessStage()) {
                return;
            }
            dialogStage.setX(event.getScreenX() - xOffset);
            dialogStage.setY(event.getScreenY() - yOffset);
        });
    }

    private boolean isBorderlessStage() {
        return dialogStage != null && dialogStage.getStyle() == StageStyle.TRANSPARENT;
    }
}
