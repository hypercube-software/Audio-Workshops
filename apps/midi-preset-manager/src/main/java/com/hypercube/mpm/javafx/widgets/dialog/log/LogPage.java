package com.hypercube.mpm.javafx.widgets.dialog.log;

import java.util.List;

/**
 * A bounded set of lines read from the log file.
 *
 * @param lines       the lines in file order
 * @param startOffset byte offset of the first line of the page
 * @param endOffset   byte offset just after the last complete line read
 */
public record LogPage(List<LogLine> lines, long startOffset, long endOffset) {
    public LogPage {
        lines = List.copyOf(lines);
    }

    public boolean hasOlder() {
        return startOffset > 0;
    }

    /**
     * @return the severity of the last line read, or {@link LogLevel#NORMAL} for an empty page
     */
    public LogLevel lastLevel() {
        return lines.isEmpty() ? LogLevel.NORMAL : lines.getLast()
                .level();
    }
}
