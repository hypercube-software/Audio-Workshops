package com.hypercube.mpm.javafx.widgets.filter;

import javafx.event.Event;
import javafx.event.EventTarget;
import javafx.event.EventType;
import lombok.Getter;

@Getter
public class FilterChangedEvent extends Event {
    private final String filter;

    public FilterChangedEvent(Object view, EventTarget target, EventType<?> eventType, String filter) {
        super(view, target, eventType);
        this.filter = filter;
    }
}
