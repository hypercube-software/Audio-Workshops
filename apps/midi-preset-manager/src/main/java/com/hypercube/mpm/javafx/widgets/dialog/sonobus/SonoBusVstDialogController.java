package com.hypercube.mpm.javafx.widgets.dialog.sonobus;

import com.hypercube.mpm.app.SonoBusLink;
import com.hypercube.mpm.config.ClientSettings;
import com.hypercube.util.javafx.controller.DialogController;
import com.hypercube.util.javafx.controller.DialogIcon;
import com.hypercube.util.javafx.controller.JavaFXSpringController;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import javafx.stage.Window;
import lombok.extern.slf4j.Slf4j;

import java.util.function.Function;

/**
 * Show the SonoBus connection link when the client uses the SonoBus VST plug-in instead of the
 * standalone application.
 * <p>The plug-in cannot load a {@code .sonobus} setup file (SonoBus disables that command outside
 * the standalone application), so MPM provides the SonoBus share link that fills the Connect page
 * through its Paste button.</p>
 */
@Slf4j
@JavaFXSpringController
public class SonoBusVstDialogController extends DialogController<SonoBusVstDialog, Void> {
    @FXML
    TextField linkField;
    @FXML
    Label copyStatusLabel;
    @FXML
    Label udpHintLabel;
    @FXML
    Label jitterHintLabel;

    private Function<String, Boolean> clipboardWriter = SonoBusVstDialogController::writeClipboard;
    private String link = "";

    public static void show(Window owner, ClientSettings settings) {
        var dlg = DialogController.buildDialog(SonoBusVstDialog.class, owner, DialogIcon.NONE, true);
        dlg.initialize(settings);
        dlg.showAndWait();
    }

    /**
     * Test hook: replace the system clipboard writer.
     */
    void setClipboardWriter(Function<String, Boolean> clipboardWriter) {
        this.clipboardWriter = clipboardWriter == null ? SonoBusVstDialogController::writeClipboard : clipboardWriter;
    }

    public void initialize(ClientSettings settings) {
        ClientSettings safeSettings = settings == null ? new ClientSettings() : settings;
        link = SonoBusLink.build(safeSettings);
        linkField.setText(link);
        udpHintLabel.setText("Optional: in the plug-in Options page (Ctrl+comma), enable \"Use Specific UDP Port\" and set %d."
                .formatted(safeSettings.getSonoBusUdpPort()));
        jitterHintLabel.setText("5. Audio jitter buffer: choose the mode that fits your usage on the server "
                + "participant in the plug-in (Manual, Auto or Auto+).");
        copyLink();
    }

    @FXML
    public void onCopy(ActionEvent event) {
        copyLink();
    }

    @FXML
    public void onClose(ActionEvent event) {
        close();
    }

    private void copyLink() {
        boolean copied;
        try {
            copied = Boolean.TRUE.equals(clipboardWriter.apply(link));
        } catch (RuntimeException e) {
            log.warn("Unable to copy the SonoBus link to the clipboard", e);
            copied = false;
        }
        if (copied) {
            copyStatusLabel.setText("Link copied to clipboard. In the plug-in Connect page, click the paste icon described below.");
        } else {
            copyStatusLabel.setText("Automatic copy failed. Select the link and press Ctrl+C, or click Copy.");
            linkField.requestFocus();
            linkField.selectAll();
        }
    }

    private static boolean writeClipboard(String text) {
        Clipboard clipboard = Clipboard.getSystemClipboard();
        if (clipboard == null) {
            return false;
        }
        ClipboardContent content = new ClipboardContent();
        content.putString(text);
        return clipboard.setContent(content);
    }
}
