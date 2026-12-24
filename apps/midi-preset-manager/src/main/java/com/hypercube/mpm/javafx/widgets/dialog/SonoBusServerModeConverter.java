package com.hypercube.mpm.javafx.widgets.dialog;

import com.hypercube.mpm.config.SonoBusServerMode;
import javafx.util.StringConverter;

/**
 * Display the {@link SonoBusServerMode} values as "Public" and "Private" in a ComboBox.
 */
public final class SonoBusServerModeConverter extends StringConverter<SonoBusServerMode> {
    public static final SonoBusServerModeConverter INSTANCE = new SonoBusServerModeConverter();

    private SonoBusServerModeConverter() {
    }

    @Override
    public String toString(SonoBusServerMode mode) {
        return mode == null ? "" : mode.label();
    }

    @Override
    public SonoBusServerMode fromString(String value) {
        if (value == null) {
            return null;
        }
        return value.trim()
                .toLowerCase()
                .equals("private") ? SonoBusServerMode.PRIVATE : SonoBusServerMode.PUBLIC;
    }
}
