package com.hypercube.mpm.javafx.widgets.dialog.log;

import java.io.IOException;
import java.io.InputStream;
import java.io.RandomAccessFile;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Sparse line index of a log file for lazy random access from a virtualized list.
 * <p>Only the byte offset of every {@value #DEFAULT_BLOCK_LINES}th line is kept in memory, so the
 * index stays tiny even for a large file. Lines are read by block from disk on demand and the
 * last blocks read are cached with a small LRU cache.</p>
 */
public final class LogFileIndex {
    public static final int DEFAULT_BLOCK_LINES = 256;
    private static final int CACHE_BLOCKS = 32;

    private final Path path;
    private final int blockLines;
    private final List<Long> checkpoints = new ArrayList<>();
    private final Map<Integer, List<LogLine>> blockCache = new LinkedHashMap<>(CACHE_BLOCKS + 1, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<Integer, List<LogLine>> eldest) {
            return size() > CACHE_BLOCKS;
        }
    };
    private int lineCount;
    private long endOffset;

    private LogFileIndex(Path path, int blockLines) {
        this.path = path;
        this.blockLines = blockLines;
        checkpoints.add(0L);
    }

    /**
     * Create an empty index starting at {@code startOffset}: only lines appended after that offset are
     * indexed. This lets the log viewer clear its display without truncating the log file still
     * written by the logger.
     */
    public static LogFileIndex emptyAt(Path path, int blockLines, long startOffset) {
        if (blockLines <= 0) {
            throw new IllegalArgumentException("blockLines must be positive");
        }
        if (startOffset < 0) {
            throw new IllegalArgumentException("startOffset must not be negative");
        }
        LogFileIndex index = new LogFileIndex(path, blockLines);
        index.checkpoints.set(0, startOffset);
        index.endOffset = startOffset;
        return index;
    }

    /**
     * Scan the file once to count its complete lines and record sparse block checkpoints.
     * This operation is meant to run off the JavaFX thread.
     */
    public static LogFileIndex build(Path path, int blockLines) throws IOException {
        if (blockLines <= 0) {
            throw new IllegalArgumentException("blockLines must be positive");
        }
        LogFileIndex index = new LogFileIndex(path, blockLines);
        byte[] buffer = new byte[64 * 1024];
        long position = 0;
        try (InputStream stream = Files.newInputStream(path)) {
            int read;
            while ((read = stream.read(buffer)) != -1) {
                for (int i = 0; i < read; i++) {
                    long absolute = position++;
                    if (buffer[i] == '\n') {
                        index.lineCount++;
                        index.endOffset = absolute + 1;
                        if (index.lineCount % blockLines == 0) {
                            index.checkpoints.add(index.endOffset);
                        }
                    }
                }
            }
        }
        return index;
    }

    /**
     * @return the number of complete newline-terminated lines in the indexed file
     */
    public int lineCount() {
        return lineCount;
    }

    /**
     * @return byte offset just after the last complete line
     */
    public long endOffset() {
        return endOffset;
    }

    /**
     * Read one line by its global line index, loading its block from disk if necessary.
     */
    public LogLine getLine(int index) throws IOException {
        if (index < 0 || index >= lineCount) {
            throw new IndexOutOfBoundsException("Line index " + index + " out of bounds [0, " + lineCount + ")");
        }
        int block = index / blockLines;
        int localIndex = index % blockLines;
        List<LogLine> lines = blockCache.get(block);
        if (lines == null || localIndex >= lines.size()) {
            lines = loadBlock(block);
            blockCache.put(block, lines);
        }
        if (localIndex >= lines.size()) {
            throw new IOException("Unable to read line " + index + " from " + path);
        }
        return lines.get(localIndex);
    }

    /**
     * Index new bytes appended to the file since the last scan.
     *
     * @return the number of complete lines added
     */
    public int appendNewLines() throws IOException {
        long size = Files.size(path);
        if (size <= endOffset) {
            return 0;
        }
        long delta = size - endOffset;
        if (delta > Integer.MAX_VALUE) {
            throw new IOException("Log delta is too large to index incrementally");
        }
        byte[] bytes = new byte[(int) delta];
        try (RandomAccessFile file = new RandomAccessFile(path.toFile(), "r")) {
            file.seek(endOffset);
            file.readFully(bytes);
        }
        int lastNewline = -1;
        for (int i = bytes.length - 1; i >= 0; i--) {
            if (bytes[i] == '\n') {
                lastNewline = i;
                break;
            }
        }
        if (lastNewline < 0) {
            return 0;
        }
        int oldLineCount = lineCount;
        int changedFromBlock = oldLineCount / blockLines;
        int added = 0;
        for (int i = 0; i <= lastNewline; i++) {
            if (bytes[i] == '\n') {
                lineCount++;
                added++;
                if (lineCount % blockLines == 0) {
                    checkpoints.add(endOffset + i + 1);
                }
            }
        }
        endOffset += lastNewline + 1L;
        blockCache.keySet()
                .removeIf(block -> block >= changedFromBlock);
        return added;
    }

    private List<LogLine> loadBlock(int block) throws IOException {
        if (block < 0 || block >= checkpoints.size()) {
            throw new IOException("No checkpoint for log block " + block);
        }
        long start = checkpoints.get(block);
        long end = block + 1 < checkpoints.size() ? checkpoints.get(block + 1) : endOffset;
        if (end <= start) {
            return List.of();
        }
        long length = end - start;
        if (length > Integer.MAX_VALUE) {
            throw new IOException("Log block is too large to display");
        }
        byte[] bytes = new byte[(int) length];
        try (RandomAccessFile file = new RandomAccessFile(path.toFile(), "r")) {
            file.seek(start);
            file.readFully(bytes);
        }
        return LogFileReader.parseLines(bytes, start, LogLevel.NORMAL);
    }
}
