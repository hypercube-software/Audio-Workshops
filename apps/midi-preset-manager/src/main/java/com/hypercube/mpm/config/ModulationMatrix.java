package com.hypercube.mpm.config;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import lombok.Getter;
import lombok.Setter;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Controller mappings between a source device and a target device.
 * <p>The mappings are stored as a YAML sequence of single-entry maps, for instance:</p>
 * <pre>
 * modulationMatrices:
 *   - sourceDevice: "MPK-261"
 *     targetDevice: "Micron"
 *     mappings:
 *       - "Modulation": "FM 1"
 *       - "Modulation": "VCA Attack"
 * </pre>
 * <p>A source controller may appear in several entries to drive several target parameters (1 to N
 * mapping).</p>
 */
@Getter
@Setter
@JsonPropertyOrder({"sourceDevice", "targetDevice", "mappings"})
public class ModulationMatrix {
    private String sourceDevice;
    private String targetDevice;
    private List<Map<String, String>> mappings = new ArrayList<>();

    public ModulationMatrix() {
    }

    public ModulationMatrix(String sourceDevice, String targetDevice, List<Map<String, String>> mappings) {
        this.sourceDevice = sourceDevice;
        this.targetDevice = targetDevice;
        this.mappings = new ArrayList<>(mappings);
    }

    /**
     * @return the mappings as an ordered source controller name to target controller name map.
     * This view collapses 1-to-N mappings: when a source appears several times, only its last
     * target is kept. Use {@link #getMappings()} when every binding must be preserved.
     */
    public Map<String, String> asMap() {
        Map<String, String> result = new LinkedHashMap<>();
        if (mappings == null) {
            return result;
        }
        for (Map<String, String> entry : mappings) {
            if (entry == null) {
                continue;
            }
            entry.forEach((source, target) -> {
                if (source != null && target != null) {
                    result.put(source, target);
                }
            });
        }
        return result;
    }
}
