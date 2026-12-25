package com.hypercube.mpm.javafx.widgets.dialog;

import com.hypercube.mpm.config.SonoBusJitterProfile;
import javafx.util.StringConverter;

/**
 * Display the {@link SonoBusJitterProfile} values in a ComboBox.
 */
public final class SonoBusJitterProfileConverter extends StringConverter<SonoBusJitterProfile> {
    public static final SonoBusJitterProfileConverter INSTANCE = new SonoBusJitterProfileConverter();

    private SonoBusJitterProfileConverter() {
    }

    @Override
    public String toString(SonoBusJitterProfile profile) {
        return profile == null ? "" : profile.label();
    }

    @Override
    public SonoBusJitterProfile fromString(String value) {
        if (value == null) {
            return null;
        }
        String normalized = value.trim()
                .toLowerCase();
        if (normalized.startsWith("recording")) {
            return SonoBusJitterProfile.RECORDING;
        }
        if (normalized.startsWith("auto+")) {
            return SonoBusJitterProfile.AUTO_PLUS;
        }
        if (normalized.startsWith("auto")) {
            return SonoBusJitterProfile.AUTO;
        }
        return SonoBusJitterProfile.LIVE;
    }
}
