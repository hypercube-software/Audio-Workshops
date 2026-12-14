package com.hypercube.mpm.javafx.widgets.dialog.log;

import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Bounded reader for the application log file.
 * <p>The reader never loads the whole file: tail pages are found by scanning backwards from the
 * end, older pages are read by byte range and live updates only read the bytes appended since the
 * previous poll. Only complete newline-terminated lines are returned, so a line still being
 * written is picked up by the next call.</p>
 */
public final class LogFileReader {
    private static final int BUFFER_SIZE = 8192;
    /**
     * Matches the level of the pattern configured in {@code logback.xml}:
     * {@code %d{HH:mm:ss.SSS} [%thread] %-5level %logger{36} - %msg%n}.
     */
    private static final Pattern LEVEL_PATTERN = Pattern.compile(
            "^\\d{2}:\\d{2}:\\d{2}\\.\\d{3} \\[[^]]*] (TRACE|DEBUG|INFO|WARN|ERROR)\\b");

    private LogFileReader() {
    }

    /**
     * Read the last complete lines of the file.
     */
    public static LogPage readTail(Path path, int maxLines) throws IOException {
        requirePositive(maxLines);
        try (RandomAccessFile file = new RandomAccessFile(path.toFile(), "r")) {
            long size = file.length();
            long completeEnd = findLastNewlineEnd(file, 0, size);
            if (completeEnd <= 0) {
                return new LogPage(List.of(), 0, 0);
            }
            long start = findStartOffset(file, completeEnd, maxLines);
            return readPage(file, start, completeEnd, LogLevel.NORMAL);
        }
    }

    /**
     * Read the last complete lines located before {@code beforeOffset}. The offset is expected to
     * be the start of the first line of the page currently displayed, and therefore to follow a
     * line terminator.
     */
    public static LogPage readBefore(Path path, long beforeOffset, int maxLines) throws IOException {
        requirePositive(maxLines);
        if (beforeOffset <= 0) {
            return new LogPage(List.of(), 0, 0);
        }
        try (RandomAccessFile file = new RandomAccessFile(path.toFile(), "r")) {
            long limit = Math.min(beforeOffset, file.length());
            long end = findLastNewlineEnd(file, 0, limit);
            if (end <= 0) {
                return new LogPage(List.of(), 0, 0);
            }
            long start = findStartOffset(file, end, maxLines);
            return readPage(file, start, end, LogLevel.NORMAL);
        }
    }

    /**
     * Read the complete lines appended after {@code fromOffset}.
     *
     * @param previousLevel severity of the last line already read, used to color continuation lines
     *                      such as stack traces
     */
    public static LogPage readDelta(Path path, long fromOffset, LogLevel previousLevel) throws IOException {
        try (RandomAccessFile file = new RandomAccessFile(path.toFile(), "r")) {
            long size = file.length();
            if (size <= fromOffset) {
                return new LogPage(List.of(), fromOffset, fromOffset);
            }
            long completeEnd = findLastNewlineEnd(file, fromOffset, size);
            if (completeEnd <= 0) {
                // A line is still being written, wait for its line terminator.
                return new LogPage(List.of(), fromOffset, fromOffset);
            }
            return readPage(file, fromOffset, completeEnd, previousLevel);
        }
    }

    private static void requirePositive(int maxLines) {
        if (maxLines <= 0) {
            throw new IllegalArgumentException("maxLines must be positive");
        }
    }

    /**
     * @return the offset just after the last newline found in {@code [from, to)}, or {@code -1}
     */
    private static long findLastNewlineEnd(RandomAccessFile file, long from, long to) throws IOException {
        if (to <= from) {
            return -1;
        }
        byte[] buffer = new byte[BUFFER_SIZE];
        long position = to;
        while (position > from) {
            int toRead = (int) Math.min(buffer.length, position - from);
            position -= toRead;
            file.seek(position);
            file.readFully(buffer, 0, toRead);
            for (int i = toRead - 1; i >= 0; i--) {
                if (buffer[i] == '\n') {
                    return position + i + 1;
                }
            }
        }
        return -1;
    }

    /**
     * Find the offset of the first of the last {@code maxLines} lines in {@code [0, endOffset)}.
     * {@code endOffset} must be just after a line terminator.
     */
    private static long findStartOffset(RandomAccessFile file, long endOffset, int maxLines) throws IOException {
        int newlinesSeen = 0;
        long position = endOffset;
        byte[] buffer = new byte[BUFFER_SIZE];
        while (position > 0) {
            int toRead = (int) Math.min(buffer.length, position);
            position -= toRead;
            file.seek(position);
            file.readFully(buffer, 0, toRead);
            for (int i = toRead - 1; i >= 0; i--) {
                if (buffer[i] == '\n') {
                    if (newlinesSeen == maxLines) {
                        return position + i + 1;
                    }
                    newlinesSeen++;
                }
            }
        }
        return 0;
    }

    private static LogPage readPage(RandomAccessFile file, long startOffset, long endOffset,
                                    LogLevel initialLevel) throws IOException {
        long length = endOffset - startOffset;
        if (length <= 0) {
            return new LogPage(List.of(), startOffset, endOffset);
        }
        if (length > Integer.MAX_VALUE) {
            throw new IOException("Log page is too large to display");
        }
        byte[] bytes = new byte[(int) length];
        file.seek(startOffset);
        file.readFully(bytes);
        return new LogPage(parseLines(bytes, startOffset, initialLevel), startOffset, endOffset);
    }

    /**
     * Parse complete newline-terminated lines from a byte range starting at {@code startOffset}.
     */
    static List<LogLine> parseLines(byte[] bytes, long startOffset, LogLevel initialLevel) {
        List<LogLine> lines = new ArrayList<>();
        LogLevel currentLevel = initialLevel;
        int lineStart = 0;
        for (int i = 0; i < bytes.length; i++) {
            if (bytes[i] != '\n') {
                continue;
            }
            int lineEnd = i;
            if (lineEnd > lineStart && bytes[lineEnd - 1] == '\r') {
                lineEnd--;
            }
            String text = new String(bytes, lineStart, lineEnd - lineStart, StandardCharsets.UTF_8);
            currentLevel = parseLevel(text, currentLevel);
            lines.add(new LogLine(text, currentLevel, startOffset + lineStart));
            lineStart = i + 1;
        }
        return lines;
    }

    private static LogLevel parseLevel(String line, LogLevel previousLevel) {
        Matcher matcher = LEVEL_PATTERN.matcher(line);
        if (!matcher.find()) {
            // Continuation line (stack trace, indented detail): keep the severity of the log event.
            return previousLevel;
        }
        return switch (matcher.group(1)) {
            case "ERROR" -> LogLevel.ERROR;
            case "WARN" -> LogLevel.WARN;
            default -> LogLevel.NORMAL;
        };
    }
}
