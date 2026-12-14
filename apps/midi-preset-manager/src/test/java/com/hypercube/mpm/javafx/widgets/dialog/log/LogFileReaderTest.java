package com.hypercube.mpm.javafx.widgets.dialog.log;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LogFileReaderTest {
    @TempDir
    Path tempDir;

    @Test
    void readsOnlyTheRequestedTail() throws IOException {
        Path log = tempDir.resolve("app.log");
        writeLines(log, 10);

        LogPage page = LogFileReader.readTail(log, 3);

        assertEquals(List.of("line7", "line8", "line9"), texts(page));
        assertTrue(page.hasOlder());
        assertEquals(7L * "line0\n".length(), page.startOffset());
        assertEquals(Files.size(log), page.endOffset());
    }

    @Test
    void olderPagesWalkBackToTheStart() throws IOException {
        Path log = tempDir.resolve("app.log");
        writeLines(log, 10);

        LogPage tail = LogFileReader.readTail(log, 3);
        LogPage older = LogFileReader.readBefore(log, tail.startOffset(), 4);
        LogPage oldest = LogFileReader.readBefore(log, older.startOffset(), 4);

        assertEquals(List.of("line3", "line4", "line5", "line6"), texts(older));
        assertEquals(List.of("line0", "line1", "line2"), texts(oldest));
        assertTrue(older.hasOlder());
        assertFalse(oldest.hasOlder());
        assertEquals(0, oldest.startOffset());
    }

    @Test
    void deltaIgnoresAnIncompleteLineUntilItIsTerminated() throws IOException {
        Path log = tempDir.resolve("app.log");
        Files.writeString(log, "one\ntwo\npar", StandardCharsets.UTF_8);
        LogPage tail = LogFileReader.readTail(log, 10);
        assertEquals(List.of("one", "two"), texts(tail));

        LogPage incomplete = LogFileReader.readDelta(log, tail.endOffset(), LogLevel.NORMAL);
        assertTrue(incomplete.lines()
                .isEmpty());
        assertEquals(tail.endOffset(), incomplete.endOffset());

        Files.writeString(log, "tial\n", StandardCharsets.UTF_8, StandardOpenOption.APPEND);
        LogPage complete = LogFileReader.readDelta(log, incomplete.endOffset(), LogLevel.NORMAL);
        assertEquals(List.of("partial"), texts(complete));
        assertEquals(8, complete.lines()
                .getFirst()
                .offset());
        assertEquals(Files.size(log), complete.endOffset());
    }

    @Test
    void classifiesLevelsAndInheritsLevelForContinuationLines() throws IOException {
        Path log = tempDir.resolve("app.log");
        Files.writeString(log, """
                12:00:00.000 [main] INFO  logger - hello
                12:00:01.000 [main] WARN  logger - careful
                \tat com.foo.Bar.baz(Bar.java:1)
                12:00:02.000 [main] ERROR logger - boom
                Caused by: java.lang.IllegalStateException: bad
                \tat com.foo.Bar.qux(Bar.java:2)
                12:00:03.000 [main] DEBUG logger - dbg
                """, StandardCharsets.UTF_8);

        LogPage page = LogFileReader.readTail(log, 100);

        assertEquals(List.of(
                LogLevel.NORMAL,
                LogLevel.WARN,
                LogLevel.WARN,
                LogLevel.ERROR,
                LogLevel.ERROR,
                LogLevel.ERROR,
                LogLevel.NORMAL), page.lines()
                .stream()
                .map(LogLine::level)
                .toList());
    }

    @Test
    void deltaInheritsTheLevelOfThePreviousPage() throws IOException {
        Path log = tempDir.resolve("app.log");
        Files.writeString(log, "12:00:00.000 [main] ERROR logger - boom\n", StandardCharsets.UTF_8);
        LogPage tail = LogFileReader.readTail(log, 10);
        assertEquals(LogLevel.ERROR, tail.lastLevel());

        Files.writeString(log, "\tat com.foo.Bar.baz(Bar.java:1)\n", StandardCharsets.UTF_8, StandardOpenOption.APPEND);
        LogPage delta = LogFileReader.readDelta(log, tail.endOffset(), tail.lastLevel());

        assertEquals(1, delta.lines()
                .size());
        assertEquals(LogLevel.ERROR, delta.lines()
                .getFirst()
                .level());
    }

    @Test
    void largeFileTailStaysBounded() throws IOException {
        Path log = tempDir.resolve("app.log");
        try (var writer = Files.newBufferedWriter(log, StandardCharsets.UTF_8)) {
            for (int i = 0; i < 20_000; i++) {
                writer.write("line-%05d payload%n".formatted(i));
            }
        }

        LogPage page = LogFileReader.readTail(log, 50);

        assertEquals(50, page.lines()
                .size());
        assertEquals("line-19950 payload", page.lines()
                .getFirst()
                .text());
        assertEquals("line-19999 payload", page.lines()
                .getLast()
                .text());
        assertTrue(page.hasOlder());
        assertEquals(Files.size(log), page.endOffset());
    }

    @Test
    void stripsCarriageReturnsWhileKeepingByteOffsets() throws IOException {
        Path log = tempDir.resolve("app.log");
        Files.writeString(log, "first\r\nsecond\r\nthird\r\n", StandardCharsets.UTF_8);

        LogPage page = LogFileReader.readTail(log, 2);

        assertEquals(List.of("second", "third"), texts(page));
        assertEquals(7, page.lines()
                .getFirst()
                .offset());
        assertEquals("second\r\nthird\r\n".length(), page.endOffset() - page.startOffset());
    }

    private void writeLines(Path log, int count) throws IOException {
        StringBuilder builder = new StringBuilder();
        for (int i = 0; i < count; i++) {
            builder.append("line").append(i).append('\n');
        }
        Files.writeString(log, builder.toString(), StandardCharsets.UTF_8);
    }

    private List<String> texts(LogPage page) {
        return page.lines()
                .stream()
                .map(LogLine::text)
                .toList();
    }
}
