package com.hypercube.util.javafx.yaml;

import tools.jackson.databind.BeanDescription;
import tools.jackson.databind.SerializationConfig;
import tools.jackson.databind.ser.BeanPropertyWriter;
import tools.jackson.databind.ser.ValueSerializerModifier;

import java.util.List;
import java.util.stream.Collectors;

public class ObservableSerializer extends ValueSerializerModifier {
    private final String suffixToIgnore = "Property";

    @Override
    public List<BeanPropertyWriter> changeProperties(SerializationConfig config,
                                                     BeanDescription.Supplier beanDesc,
                                                     List<BeanPropertyWriter> beanProperties) {
        return beanProperties.stream()
                .filter(property -> !property.getName()
                        .endsWith(this.suffixToIgnore))
                .collect(Collectors.toList());
    }
}
