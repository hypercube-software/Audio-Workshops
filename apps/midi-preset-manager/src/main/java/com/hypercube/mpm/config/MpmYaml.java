package com.hypercube.mpm.config;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.hypercube.mpm.javafx.error.ApplicationError;
import lombok.experimental.UtilityClass;
import tools.jackson.core.JacksonException;
import tools.jackson.dataformat.yaml.YAMLMapper;
import tools.jackson.dataformat.yaml.YAMLWriteFeature;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Central YAML conventions and line helpers for MPM.
 * <p>Lists are indented by two spaces under their key, matching the factory device library:</p>
 * <pre>
 * controllers:
 *   - "01 | Modulation | CC | 0 | 127"
 * </pre>
 * <p>The Jackson mappers are configured with the same indentation, while the line helpers let the
 * {@code -user.yml} writers update a single block without losing comments or unknown settings.</p>
 */
@UtilityClass
public class MpmYaml {
    public static final String INDENT = "  ";
    private static final Pattern ROOT_KEY = Pattern.compile("^[A-Za-z_][A-Za-z0-9_-]*\\s*:.*");
    /**
     * Device header fields in the same order as {@code devices-library/Template.yml}. We only
     * reorder this header so blocks such as {@code controllers} or {@code macros} keep their
     * original place and comments.
     */
    private static final List<String> DEVICE_HEADER_FIELDS = List.of(
            "deviceName",
            "brand",
            "presetFormat",
            "presetNaming",
            "inputMidiDevice",
            "outputMidiDevice",
            "remotePassword",
            "dawMidiDevice");

    /**
     * Build a Jackson YAML mapper using the shared indentation rules.
     */
    public YAMLMapper.Builder builder() {
        return YAMLMapper.builder()
                .enable(YAMLWriteFeature.INDENT_ARRAYS_WITH_INDICATOR)
                .changeDefaultPropertyInclusion(inclusion -> inclusion.withValueInclusion(JsonInclude.Include.NON_NULL));
    }

    /**
     * Write a YAML value to a temporary file next to {@code file}, then replace the target atomically.
     */
    public void writeAtomically(File file, YAMLMapper mapper, Object value) {
        try {
            writeAtomically(file, mapper.writeValueAsString(value));
        } catch (JacksonException e) {
            throw new ConfigError("Unable to serialize " + file.getAbsolutePath(), e);
        }
    }

    /**
     * Write {@code content} to a temporary file next to {@code file}, then replace the target atomically.
     */
    public void writeAtomically(File file, String content) {
        try {
            Path target = file.toPath()
                    .toAbsolutePath();
            Path parent = target.getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            Path temp = Files.createTempFile(parent, file.getName() + ".", ".tmp");
            try {
                Files.writeString(temp, content, StandardCharsets.UTF_8);
                try {
                    Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
                } catch (AtomicMoveNotSupportedException e) {
                    Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING);
                }
            } catch (IOException | RuntimeException e) {
                try {
                    Files.deleteIfExists(temp);
                } catch (IOException ignored) {
                    // Best effort cleanup; the original error is more useful
                }
                throw e;
            }
        } catch (IOException e) {
            throw new ConfigError("Unable to write " + file.getAbsolutePath(), e);
        }
    }

    public List<String> readLines(File file) {
        try {
            return new ArrayList<>(Files.readAllLines(file.toPath(), StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw new ApplicationError(e);
        }
    }

    public void writeLines(File file, List<String> lines) {
        try {
            if (file.getParentFile() != null) {
                Files.createDirectories(file.getParentFile()
                        .toPath());
            }
            String content = String.join(System.lineSeparator(), lines);
            if (!lines.isEmpty()) {
                content += System.lineSeparator();
            }
            Files.writeString(file.toPath(), content, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new ApplicationError(e);
        }
    }

    public String escape(String value) {
        return value.replace("\\", "\\\\")
                .replace("\"", "\\\"");
    }

    public String quoted(String value) {
        return "\"%s\"".formatted(escape(value == null ? "" : value));
    }

    /**
     * @return the {@code key: "value"} line, or {@code null} when the value is absent so callers
     * can omit null entries from the YAML file
     */
    public String scalar(String key, String value) {
        return value == null ? null : "%s: %s".formatted(key, quoted(value));
    }

    public String quotedScalar(String key, String value) {
        return "%s: %s".formatted(key, quoted(value));
    }

    public String unquote(String value) {
        if (value.length() >= 2 && value.startsWith("\"") && value.endsWith("\"")) {
            return value.substring(1, value.length() - 1)
                    .replace("\\\"", "\"")
                    .replace("\\\\", "\\");
        }
        if (value.length() >= 2 && value.startsWith("'") && value.endsWith("'")) {
            return value.substring(1, value.length() - 1)
                    .replace("''", "'");
        }
        return value;
    }

    public boolean isRootKey(String line) {
        if (line == null || line.isEmpty() || Character.isWhitespace(line.charAt(0))) {
            return false;
        }
        return ROOT_KEY.matcher(line)
                .matches();
    }

    public boolean hasKey(List<String> lines, String key) {
        String prefix = key + ":";
        return lines.stream()
                .anyMatch(line -> removeComment(line).trim()
                        .startsWith(prefix));
    }

    public String removeComment(String line) {
        int index = line.indexOf("#");
        return index != -1 ? line.substring(0, index) : line;
    }

    /**
     * Put the device header fields at the top of a device YAML file, in the order used by the
     * device template ({@code deviceName}, {@code brand}, {@code presetFormat}, ...). Preceding
     * comments move with their field and all other blocks are kept as-is.
     */
    public List<String> reorderDeviceHeader(List<String> lines) {
        record Section(List<String> leading, String key, List<String> content) {
        }
        List<Section> sections = new ArrayList<>();
        List<String> pending = new ArrayList<>();
        Section current = null;
        for (String line : lines) {
            if (isRootKey(line)) {
                int separator = line.indexOf(':');
                String key = separator == -1 ? line.trim() : line.substring(0, separator)
                        .trim();
                current = new Section(new ArrayList<>(pending), key, new ArrayList<>(List.of(line)));
                pending.clear();
                sections.add(current);
            } else if (current != null && !line.isEmpty() && Character.isWhitespace(line.charAt(0))) {
                current.content()
                        .add(line);
            } else {
                pending.add(line);
            }
        }
        List<String> result = new ArrayList<>();
        List<Section> header = new ArrayList<>();
        List<Section> rest = new ArrayList<>();
        for (Section section : sections) {
            (DEVICE_HEADER_FIELDS.contains(section.key()) ? header : rest).add(section);
        }
        header.sort(Comparator.comparingInt(section -> DEVICE_HEADER_FIELDS.indexOf(section.key())));
        header.forEach(section -> {
            result.addAll(section.leading());
            result.addAll(section.content());
        });
        rest.forEach(section -> {
            result.addAll(section.leading());
            result.addAll(section.content());
        });
        result.addAll(pending);
        return result;
    }

    /**
     * Append a top-level list block with the shared two-space indentation.
     */
    public void appendBlock(List<String> lines, String key, Collection<String> values) {
        if (values == null || values.isEmpty()) {
            return;
        }
        if (!lines.isEmpty() && !lines.getLast()
                .isBlank()) {
            lines.add("");
        }
        lines.add(key + ":");
        for (String value : values) {
            lines.add(INDENT + "- " + quoted(value));
        }
    }

    /**
     * Remove a top-level block (the key line and its indented or list lines), keeping the lines
     * before and after it.
     */
    public List<String> removeBlock(List<String> lines, String key) {
        List<String> result = new ArrayList<>();
        boolean inBlock = false;
        String keyPrefix = key + ":";
        for (String line : lines) {
            if (!inBlock) {
                if (removeComment(line).trim()
                        .startsWith(keyPrefix)) {
                    inBlock = true;
                } else {
                    result.add(line);
                }
                continue;
            }
            if (isRootKey(line)) {
                inBlock = false;
                result.add(line);
            }
        }
        while (!result.isEmpty() && result.getLast()
                .isBlank()) {
            result.removeLast();
        }
        return result;
    }

    /**
     * Read the string items of a top-level list block, unquoting them.
     */
    public List<String> blockValues(List<String> lines, String key) {
        List<String> result = new ArrayList<>();
        boolean inBlock = false;
        String keyPrefix = key + ":";
        for (String line : lines) {
            if (!inBlock) {
                if (removeComment(line).trim()
                        .startsWith(keyPrefix)) {
                    inBlock = true;
                }
                continue;
            }
            if (isRootKey(line)) {
                break;
            }
            String trimmed = line.trim();
            if (!trimmed.startsWith("-")) {
                continue;
            }
            String value = unquote(trimmed.substring(1)
                    .trim());
            if (!value.isEmpty()) {
                result.add(value);
            }
        }
        return result;
    }
}
