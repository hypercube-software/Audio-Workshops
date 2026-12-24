package com.hypercube.mpm.javafx.widgets.dialog;

import com.hypercube.mpm.config.SonoBusClientMode;
import javafx.util.StringConverter;

/**
 * Display the {@link SonoBusClientMode} values in a ComboBox.
 */
public final class SonoBusClientModeConverter extends StringConverter<SonoBusClientMode> {
    public static final SonoBusClientModeConverter INSTANCE = new SonoBusClientModeConverter();

    private SonoBusClientModeConverter() {
    }

    @Override
    public String toString(SonoBusClientMode mode) {
        return mode == null ? "" : mode.label();
    }

    @Override
    public SonoBusClientMode fromString(String value) {
        if (value != null) {
            String trimmed = value.trim();
            for (SonoBusClientMode mode : SonoBusClientMode.values()) {
                if (mode.name()
                        .equalsIgnoreCase(trimmed) || mode.label()
                        .equalsIgnoreCase(trimmed)) {
                    return mode;
                }
            }
        }
        return SonoBusClientMode.STANDALONE;
    }
}
