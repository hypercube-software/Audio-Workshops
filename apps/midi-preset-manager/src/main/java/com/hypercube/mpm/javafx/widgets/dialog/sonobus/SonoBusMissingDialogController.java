package com.hypercube.mpm.javafx.widgets.dialog.sonobus;

import com.hypercube.mpm.app.SonoBusService;
import com.hypercube.mpm.javafx.bootstrap.JavaFXApplication;
import com.hypercube.mpm.javafx.widgets.dialog.server.ServerSettingsDialogController;
import com.hypercube.util.javafx.controller.DialogController;
import com.hypercube.util.javafx.controller.DialogIcon;
import com.hypercube.util.javafx.controller.JavaFXSpringController;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Hyperlink;
import javafx.stage.Window;
import lombok.Getter;

import java.io.File;
import java.util.Optional;

@JavaFXSpringController
public class SonoBusMissingDialogController extends DialogController<SonoBusMissingDialog, Void> {
    @FXML
    Hyperlink downloadLink;

    @Getter
    private File result;

    public static Optional<File> ask(Window owner) {
        var dlg = DialogController.buildDialog(SonoBusMissingDialog.class, owner, DialogIcon.NONE, true);
        dlg.showAndWait();
        return Optional.ofNullable(dlg.getResult());
    }

    @Override
    public void onViewLoaded() {
        super.onViewLoaded();
        downloadLink.setText(SonoBusService.INSTALL_URL);
    }

    @FXML
    public void onDownload(ActionEvent event) {
        var hostServices = JavaFXApplication.getLauncherHostServices();
        if (hostServices != null) {
            hostServices.showDocument(SonoBusService.INSTALL_URL);
        }
    }

    @FXML
    public void onLocate(ActionEvent event) {
        File selected = ServerSettingsDialogController.chooseSonoBusExecutable(getDialogStage(), null);
        if (selected != null && selected.isFile()) {
            result = selected;
            close();
        }
    }

    @FXML
    public void onCancel(ActionEvent event) {
        result = null;
        close();
    }
}
