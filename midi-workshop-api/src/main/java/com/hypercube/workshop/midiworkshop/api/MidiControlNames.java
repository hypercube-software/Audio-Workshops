package com.hypercube.workshop.midiworkshop.api;

import com.hypercube.workshop.midiworkshop.api.errors.MidiConfigError;
import lombok.experimental.UtilityClass;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Properties;

/**
 * Resolves standard MIDI Control Change names from the {@code midi/cc-names.properties} resource.
 * <p>Unknown or vendor-specific controllers are left unnamed so the caller can display their CC
 * number instead of an invented name.</p>
 */
@UtilityClass
public class MidiControlNames {
    public static final String RESOURCE = "/midi/cc-names.properties";
    private static final Map<Integer, String> NAMES = loadNames();

    /**
     * @return the standard name of the CC, or empty when the CC is not listed in the resource
     */
    public static Optional<String> findName(int cc) {
        return Optional.ofNullable(NAMES.get(cc));
    }

    /**
     * @return the standard name of the CC, or {@code "CC 0x.."} when no standard name is known
     */
    public static String nameOrFallback(int cc) {
        return findName(cc).orElseGet(() -> "CC 0x%02X".formatted(cc));
    }

    private static Map<Integer, String> loadNames() {
        Properties properties = new Properties();
        try (InputStream stream = MidiControlNames.class.getResourceAsStream(RESOURCE)) {
            if (stream == null) {
                throw new MidiConfigError("Missing MIDI control names resource: " + RESOURCE);
            }
            try (Reader reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
                properties.load(reader);
            }
        } catch (IOException e) {
            throw new MidiConfigError("Unable to load MIDI control names resource: " + RESOURCE, e);
        }
        Map<Integer, String> names = new HashMap<>();
        for (String key : properties.stringPropertyNames()) {
            String value = properties.getProperty(key)
                    .trim();
            if (value.isEmpty()) {
                continue;
            }
            try {
                names.put(Integer.parseInt(key.trim()), value);
            } catch (NumberFormatException e) {
                throw new MidiConfigError("Invalid MIDI CC number in " + RESOURCE + ": " + key, e);
            }
        }
        return Map.copyOf(names);
    }
}
