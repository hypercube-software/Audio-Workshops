package com.hypercube.util.javafx.view.properties;

import javafx.beans.property.SimpleStringProperty;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PropertiesHelperTest {

    @Test
    void biConsumerReceivesOldAndNewValues() {
        var property = new SimpleStringProperty("a");
        var events = new ArrayList<String>();

        PropertiesHelper.onChange(property, (oldValue, newValue) -> events.add(oldValue + "->" + newValue));
        property.set("b");
        property.set("c");

        assertEquals(List.of("a->b", "b->c"), events);
    }
}
