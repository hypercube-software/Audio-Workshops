package com.hypercube.mpm.javafx.widgets.dialog.log;

/**
 * One line of the application log file.
 *
 * @param text   the line without its line terminator
 * @param level  severity used to color the line
 * @param offset byte offset of the line in the log file
 */
public record LogLine(String text, LogLevel level, long offset) {
}
