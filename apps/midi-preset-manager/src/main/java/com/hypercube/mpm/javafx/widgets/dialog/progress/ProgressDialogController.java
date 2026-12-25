package com.hypercube.mpm.javafx.widgets.dialog.progress;

import com.hypercube.mpm.javafx.error.ApplicationError;
import com.hypercube.mpm.model.MainModel;
import com.hypercube.util.javafx.controller.DialogController;
import com.hypercube.util.javafx.controller.JavaFXSpringController;
import com.hypercube.util.javafx.view.properties.SceneListener;
import com.hypercube.workshop.midiworkshop.api.thread.CancelNotifier;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.Timeline;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.layout.GridPane;
import javafx.util.Duration;
import lombok.Getter;
import lombok.Setter;
import lombok.extern.slf4j.Slf4j;

import java.util.Optional;

@Slf4j
@JavaFXSpringController
public class ProgressDialogController extends DialogController<ProgressDialog, MainModel> implements SceneListener {

    @FXML
    ProgressBar progressBar;
    @FXML
    Label textProgress;
    @FXML
    Label textHeader;
    @FXML
    GridPane patchDetails;
    @FXML
    Label modeValue;
    @FXML
    Label patchNameValue;
    @FXML
    Label bankNameValue;
    @FXML
    Label categoryValue;
    @FXML
    Label presetCmdValue;
    @FXML
    Button cancelButton;

    @Getter
    private boolean attachedToScene;
    @Getter
    @Setter
    private CancelNotifier cancelNotifier;

    /**
     * Configure the dialog as a non-cancellable busy indicator with an indeterminate progress bar.
     */
    public void configureBusy(String header, String message) {
        runOnJavaFXThread(() -> {
            textHeader.setText(header);
            textProgress.setText(message);
            progressBar.setProgress(ProgressBar.INDETERMINATE_PROGRESS);
            cancelButton.setVisible(false);
            cancelButton.setManaged(false);
        });
    }

    public void updateTextHeader(String msg) {
        runOnJavaFXThread(() -> {
            textHeader.setText(msg);
        });
    }

    /**
     * Show the structured patch details block. Call before the dialog is displayed so the stage
     * sizes itself to include the block.
     */
    public void enablePatchDetails() {
        runOnJavaFXThread(() -> {
            patchDetails.setVisible(true);
            patchDetails.setManaged(true);
        });
    }

    /**
     * Update the current patch counter and the structured patch details.
     */
    public void updatePatchDetails(int currentCount, int totalCount, String mode, String patchName, String bankName,
                                   String category, String presetCommand) {
        runOnJavaFXThread(() -> {
            textProgress.setText("Preset %d/%d".formatted(currentCount, totalCount));
            modeValue.setText(displayValue(mode));
            patchNameValue.setText(displayValue(patchName));
            bankNameValue.setText(displayValue(bankName));
            categoryValue.setText(displayValue(category));
            presetCmdValue.setText(displayValue(presetCommand));
        });
    }

    private String displayValue(String value) {
        return value == null || value.isEmpty() ? "-" : value;
    }

    @FXML
    public void onCancel(ActionEvent event) {
        Optional.ofNullable(cancelNotifier)
                .ifPresent(CancelNotifier::cancel);
    }

    /**
     * Update the progress without changing the message
     *
     * @param percent in the range [0-1]
     */
    public void updateProgress(double percent) {
        updateProgress(percent, null);
    }

    /**
     * Update the progress
     *
     * @param percent in the range [0-1]
     * @param msg     if not null,  update the message
     */
    public void updateProgress(double percent, String msg) {
        if (percent > 1) {
            throw new ApplicationError("ProgressBar need a value in the range [0,1]");
        }
        runOnJavaFXThread(() -> {
            animateProgress(percent, 500);
            if (msg != null) {
                textProgress.setText(msg);
            }
        });
    }

    public void animateProgress(double targetProgress, int durationMs) {
        Duration duration = Duration.millis(durationMs);
        KeyValue keyValue = new KeyValue(progressBar.progressProperty(), targetProgress);
        KeyFrame keyFrame = new KeyFrame(duration, keyValue);
        Timeline timeline = new Timeline(keyFrame);
        timeline.play();
    }

    @Override
    public void onSceneAttach(Scene newValue) {
        attachedToScene = true;
    }

    @Override
    public void onSceneDetach(Scene oldValue) {
        attachedToScene = false;
    }
}
