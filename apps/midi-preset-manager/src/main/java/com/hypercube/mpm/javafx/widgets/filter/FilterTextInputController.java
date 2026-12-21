package com.hypercube.mpm.javafx.widgets.filter;

import com.hypercube.mpm.javafx.widgets.button.IconButton;
import com.hypercube.util.javafx.controller.Controller;
import com.hypercube.util.javafx.controller.JavaFXSpringController;
import com.hypercube.util.javafx.view.properties.PropertiesHelper;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.TextField;

/**
 * Reusable filter input with a clear cross button.
 * <p>Pressing Enter or clicking the clear button fires a {@link FilterChangedEvent}. The
 * {@code text} property always reflects the current content, including while the user types.</p>
 */
@JavaFXSpringController
public class FilterTextInputController extends Controller<FilterTextInput, Void> {
    private static final String DEFAULT_CLEAR_TOOLTIP = "Clear filter";

    @FXML
    TextField textField;
    @FXML
    IconButton clearButton;

    @Override
    public void onViewLoaded() {
        PropertiesHelper.onChange(getView().textProperty(), (oldValue, newValue) -> applyText(newValue));
        PropertiesHelper.onChange(getView().promptTextProperty(), (oldValue, newValue) -> applyPromptText(newValue));
        PropertiesHelper.onChange(getView().clearTooltipTextProperty(), (oldValue, newValue) -> applyClearTooltipText(newValue));
        PropertiesHelper.onChange(textField, (oldValue, newValue) -> onTextInputChanged(newValue));

        String initialText = getView().getText();
        if (initialText == null) {
            getView().setText("");
        } else {
            applyText(initialText);
        }
        applyPromptText(getView().getPromptText());
        applyClearTooltipText(getView().getClearTooltipText());
    }

    @FXML
    void onAction(ActionEvent event) {
        fireEvent(FilterChangedEvent.class, currentFilter());
    }

    @FXML
    void onClear(ActionEvent event) {
        textField.clear();
        fireEvent(FilterChangedEvent.class, currentFilter());
        textField.requestFocus();
    }

    private void onTextInputChanged(String newValue) {
        String text = normalize(newValue);
        if (!text.equals(getView().getText())) {
            getView().setText(text);
        }
        updateClearButtonVisibility(text);
    }

    private void applyText(String newValue) {
        String text = normalize(newValue);
        if (!text.equals(textField.getText())) {
            textField.setText(text);
        }
        updateClearButtonVisibility(text);
    }

    private void applyPromptText(String newValue) {
        textField.setPromptText(normalize(newValue));
    }

    private void applyClearTooltipText(String newValue) {
        String tooltip = newValue == null || newValue.isEmpty() ? DEFAULT_CLEAR_TOOLTIP : newValue;
        clearButton.setTooltipText(tooltip);
    }

    private void updateClearButtonVisibility(String text) {
        clearButton.setVisible(!text.isEmpty());
    }

    private String currentFilter() {
        return normalize(textField.getText());
    }

    private static String normalize(String value) {
        return value == null ? "" : value;
    }
}
