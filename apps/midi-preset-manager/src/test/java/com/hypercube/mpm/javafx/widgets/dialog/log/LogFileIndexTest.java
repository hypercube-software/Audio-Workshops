package com.hypercube.mpm.javafx.widgets.dialog.log;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class LogFileIndexTest {
    @TempDir
    Path tempDir;

    @Test
    void indexesAllLinesAndReadsBlocksOnDemand() throws IOException {
        Path log = tempDir.resolve("app.log");
        StringBuilder builder = new StringBuilder();
        for (int i = 0; i < 1000; i++) {
            builder.append("line%04d%n".formatted(i));
        }
        Files.writeString(log, builder.toString(), StandardCharsets.UTF_8);

        LogFileIndex index = LogFileIndex.build(log, 64);

        assertEquals(1000, index.lineCount());
        assertEquals(Files.size(log), index.endOffset());
        assertEquals("line0000", index.getLine(0)
                .text());
        assertEquals("line0063", index.getLine(63)
                .text());
        assertEquals("line0064", index.getLine(64)
                .text());
        assertEquals("line0999", index.getLine(999)
                .text());
        assertThrows(IndexOutOfBoundsException.class, () -> index.getLine(1000));
    }

    @Test
    void appendWaitsForTheEndOfAPartiallyWrittenLine() throws IOException {
        Path log = tempDir.resolve("app.log");
        Files.writeString(log, "one\ntwo\npartial", StandardCharsets.UTF_8);
        LogFileIndex index = LogFileIndex.build(log, 64);
        assertEquals(2, index.lineCount());

        assertEquals(0, index.appendNewLines());

        Files.writeString(log, " line\n", StandardCharsets.UTF_8, StandardOpenOption.APPEND);
        assertEquals(1, index.appendNewLines());
        assertEquals(3, index.lineCount());
        assertEquals("partial line", index.getLine(2)
                .text());
        assertEquals(Files.size(log), index.endOffset());
    }

    @Test
    void appendCrossesBlockBoundariesAndInvalidatesOnlyTheLastBlock() throws IOException {
        Path log = tempDir.resolve("app.log");
        Files.writeString(log, "l0\nl1\nl2\n", StandardCharsets.UTF_8);
        LogFileIndex index = LogFileIndex.build(log, 2);
        assertEquals(3, index.lineCount());
        assertEquals("l1", index.getLine(1)
                .text());
        assertEquals("l2", index.getLine(2)
                .text());

        Files.writeString(log, "l3\nl4\n", StandardCharsets.UTF_8, StandardOpenOption.APPEND);
        assertEquals(2, index.appendNewLines());

        assertEquals(5, index.lineCount());
        assertEquals("l3", index.getLine(3)
                .text());
        assertEquals("l4", index.getLine(4)
                .text());
    }

    @Test
    void emptyIndexStartsAtTheCurrentOffsetAndIndexesNewLines() throws IOException {
        Path log = tempDir.resolve("app.log");
        Files.writeString(log, "one\ntwo\n", StandardCharsets.UTF_8);
        LogFileIndex old = LogFileIndex.build(log, 64);

        LogFileIndex cleared = LogFileIndex.emptyAt(log, 64, old.endOffset());
        assertEquals(0, cleared.lineCount());
        assertEquals(old.endOffset(), cleared.endOffset());

        Files.writeString(log, "three\n", StandardCharsets.UTF_8, StandardOpenOption.APPEND);
        assertEquals(1, cleared.appendNewLines());
        assertEquals("three", cleared.getLine(0)
                .text());
    }

    @Test
    void classifiesLineLevelsInsideBlocks() throws IOException {
        Path log = tempDir.resolve("app.log");
        Files.writeString(log, """
                12:00:00.000 [main] INFO  logger - hello
                12:00:01.000 [main] WARN  logger - careful
                12:00:02.000 [main] ERROR logger - boom
                \tat com.foo.Bar.baz(Bar.java:1)
                """, StandardCharsets.UTF_8);

        LogFileIndex index = LogFileIndex.build(log, 2);

        assertEquals(LogLevel.NORMAL, index.getLine(0)
                .level());
        assertEquals(LogLevel.WARN, index.getLine(1)
                .level());
        assertEquals(LogLevel.ERROR, index.getLine(2)
                .level());
        assertEquals(LogLevel.ERROR, index.getLine(3)
                .level());
    }
}
