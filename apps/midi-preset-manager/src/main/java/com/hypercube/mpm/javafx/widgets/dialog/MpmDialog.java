package com.hypercube.mpm.javafx.widgets.dialog;

import javafx.scene.layout.GridPane;
import lombok.Getter;
import lombok.Setter;

/**
 * Base content grid for editing dialogs.
 * <p>The dialog frame (shadow, card, title, standard padding) is provided by
 * {@link MpmDialogLayout} when {@code DialogController.buildDialog} opens the dialog. A dialog
 * FXML extends this class, declares its content rows only and sets its {@code title} attribute;
 * it must not redeclare the shadow, card, title label or outer padding.</p>
 */
@Getter
@Setter
public abstract class MpmDialog extends GridPane {
    private String title;
}
