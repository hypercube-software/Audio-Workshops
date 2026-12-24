package com.hypercube.mpm.javafx.widgets.dialog;

import javafx.util.StringConverter;

/**
 * Display the SonoBus headless flag as "Shown" or "Headless" in a ComboBox.
 */
public final class HeadlessModeConverter extends StringConverter<Boolean> {
    public static final HeadlessModeConverter INSTANCE = new HeadlessModeConverter();

    private HeadlessModeConverter() {
    }

    @Override
    public String toString(Boolean headless) {
        if (headless == null) {
            return "";
        }
        return headless ? "Headless" : "Shown";
    }

    @Override
    public Boolean fromString(String value) {
        return value != null && value.trim()
                .equalsIgnoreCase("Headless");
    }
}
