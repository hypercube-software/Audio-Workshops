package com.hypercube.util.javafx.controller;

import com.hypercube.mpm.javafx.error.ApplicationError;
import com.hypercube.mpm.javafx.widgets.dialog.MpmDialog;
import com.hypercube.mpm.javafx.widgets.dialog.MpmDialogLayout;
import com.hypercube.util.javafx.view.View;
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

import java.lang.reflect.InvocationTargetException;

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
            dialogStage.setAlwaysOnTop(modal);
            dialogStage.initModality(modal ? Modality.APPLICATION_MODAL : Modality.NONE);
            dialogStage.initStyle(StageStyle.TRANSPARENT);
            dialogStage.setScene(new Scene(root, Color.TRANSPARENT));
            dialogStage.initOwner(owner);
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
            centerOnScreen();
        }
        if (wait) {
            dialogStage.showAndWait();
        } else {
            dialogStage.show();
        }
    }

    /**
     * Center the dialog on the screen where its owner is currently displayed, or on the primary
     * screen when it has no owner.
     */
    private void centerOnScreen() {
        Screen screen = Screen.getPrimary();
        Window owner = dialogStage.getOwner();
        if (owner != null) {
            var ownerScreens = Screen.getScreensForRectangle(owner.getX(), owner.getY(), owner.getWidth(), owner.getHeight());
            if (!ownerScreens.isEmpty()) {
                screen = ownerScreens.getFirst();
            }
        }
        Rectangle2D bounds = screen.getVisualBounds();
        double x = bounds.getMinX() + Math.max(0, (bounds.getWidth() - dialogStage.getWidth()) / 2);
        double y = bounds.getMinY() + Math.max(0, (bounds.getHeight() - dialogStage.getHeight()) / 2);
        dialogStage.setX(x);
        dialogStage.setY(y);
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
