package com.hypercube.mpm.javafx.widgets.dialog;

import com.hypercube.util.javafx.controller.Controller;
import com.hypercube.util.javafx.controller.JavaFXSpringController;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;

@JavaFXSpringController
public class MpmDialogLayoutController extends Controller<MpmDialogLayout, Void> {
    @FXML
    Label titleLabel;
    @FXML
    StackPane contentPane;

    public void setTitle(String title) {
        titleLabel.setText(title);
    }

    public void setContent(Node content) {
        contentPane.getChildren()
                .setAll(content);
    }
}
