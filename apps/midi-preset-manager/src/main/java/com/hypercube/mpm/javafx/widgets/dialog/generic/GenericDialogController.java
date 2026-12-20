package com.hypercube.mpm.javafx.widgets.dialog.generic;

import com.hypercube.mpm.javafx.bootstrap.JavaFXApplication;
import com.hypercube.mpm.model.MainModel;
import com.hypercube.util.javafx.controller.DialogController;
import com.hypercube.util.javafx.controller.DialogIcon;
import com.hypercube.util.javafx.controller.JavaFXSpringController;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.Region;
import lombok.Getter;
import lombok.Setter;
import lombok.extern.slf4j.Slf4j;

import java.util.Optional;

@Slf4j
@JavaFXSpringController
public class GenericDialogController extends DialogController<GenericDialog, MainModel> {
    @Setter
    @Getter
    public Runnable onCloseCallback;
    @Getter
    public GenericDialogBehaviour behaviour = GenericDialogBehaviour.NORMAL;
    @Getter
    public boolean cancelled;
    @FXML
    Label textMessage;
    @FXML
    TextField textInput;
    @FXML
    Label textHeader;
    @FXML
    Button cancelButton;
    @FXML
    Region icon;

    public static boolean ask(String header, String message) {
        var dlg = DialogController.buildDialog(GenericDialog.class, JavaFXApplication.getMainStage(), DialogIcon.ASK, true);
        dlg.updateText(header, message);
        dlg.setBehaviour(GenericDialogBehaviour.CANCELLABLE);
        dlg.showAndWait();

        return !dlg.cancelled;
    }

    public static void info(String header, String message) {
        var dlg = DialogController.buildDialog(GenericDialog.class, JavaFXApplication.getMainStage(), DialogIcon.INFO, true);
        dlg.updateText(header, message);
        dlg.setBehaviour(GenericDialogBehaviour.NORMAL);
        dlg.showAndWait();
    }

    public static void error(String header, String message) {
        var dlg = DialogController.buildDialog(GenericDialog.class, JavaFXApplication.getMainStage(), DialogIcon.ERROR, true);
        dlg.updateText(header, message);
        dlg.setBehaviour(GenericDialogBehaviour.NORMAL);
        dlg.showAndWait();
    }

    public static void warn(String header, String message) {
        var dlg = DialogController.buildDialog(GenericDialog.class, JavaFXApplication.getMainStage(), DialogIcon.WARNING, true);
        dlg.updateText(header, message);
        dlg.setBehaviour(GenericDialogBehaviour.NORMAL);
        dlg.showAndWait();
    }

    public static Optional<String> input(String header, String message) {
        return input(header, message, null);
    }

    public static Optional<String> input(String header, String message, String initialValue) {
        var dlg = DialogController.buildDialog(GenericDialog.class, JavaFXApplication.getMainStage(), DialogIcon.INFO, true);
        dlg.updateText(header, message);
        dlg.setBehaviour(GenericDialogBehaviour.EDITABLE);
        dlg.getView()
                .setTextValue(initialValue);
        dlg.showAndWait();

        return Optional.ofNullable(dlg.getView()
                .getTextValue());
    }

    public void setBehaviour(GenericDialogBehaviour behaviour) {
        this.behaviour = behaviour;
        updateVisibleWidgets(behaviour);
    }

    public void updateText(String header, String msg) {
        runOnJavaFXThread(() -> {
            textHeader.setText(header);
            textMessage.setText(msg);
        });
    }

    @Override
    public void show() {
        updateIcon();
        super.show();
    }

    @Override
    public void showAndWait() {
        updateIcon();
        super.showAndWait();
    }

    @FXML
    public void onCloseButton(ActionEvent event) {
        cancelled = false;
        if (onCloseCallback != null) {
            onCloseCallback.run();
        }
        close();
    }

    @FXML
    public void onCancelButton(ActionEvent event) {
        cancelled = true;
        getView().setTextValue(null);
        close();
    }

    private void updateVisibleWidgets(GenericDialogBehaviour behaviour) {
        boolean showInputText = behaviour == GenericDialogBehaviour.EDITABLE;
        textInput.setVisible(showInputText);
        textInput.setManaged(showInputText);
        boolean showCancel = behaviour == GenericDialogBehaviour.EDITABLE || behaviour == GenericDialogBehaviour.CANCELLABLE;
        cancelButton.setVisible(showCancel);
        cancelButton.setManaged(showCancel);
        if (showInputText) {
            textInput.textProperty()
                    .bindBidirectional(getView().textValueProperty());
        }
    }

    private void updateIcon() {
        String styleClass = switch (dialogIcon) {
            case DialogIcon.WARNING -> "dialog-icon-warning";
            case INFO -> "dialog-icon-info";
            case ERROR -> "dialog-icon-error";
            case ASK -> "dialog-icon-ask";
            case NONE -> "dialog-icon-none";
        };
        icon.getStyleClass()
                .setAll("dialog-icon", styleClass);
    }
}
