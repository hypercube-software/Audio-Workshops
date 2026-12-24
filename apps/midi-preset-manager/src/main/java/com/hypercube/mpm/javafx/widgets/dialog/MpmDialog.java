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
 * <p>This class is concrete on purpose: SceneBuilder loads a {@code <fx:root type="...">} FXML
 * without a pre-built root, so it instantiates the declared {@code type} directly with
 * {@code FXMLLoader}. An abstract base class would fail with an {@code InstantiationException}.
 * The application still uses the generated subclass (for example {@code ClientSettingsDialog}),
 * not this class.</p>
 */
@Getter
@Setter
public class MpmDialog extends GridPane {
    private String title;
}
