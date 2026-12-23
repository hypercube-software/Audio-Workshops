package com.hypercube.mpm.app;

/**
 * Scope of a {@link ManagedSession}:
 * <ul>
 *     <li>{@link #ALL}: manual start from the menu, every synthesizer of the library is reachable;</li>
 *     <li>{@link #GRANTED}: started by the control API, only the granted synthesizers are reachable.</li>
 * </ul>
 */
public enum ManagedSessionScope {
    ALL,
    GRANTED
}
