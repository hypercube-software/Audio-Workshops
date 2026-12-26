package com.hypercube.mpm.config;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import lombok.Getter;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

/**
 * Global MPM settings stored in {@code mpm-settings.yml}.
 */
@Getter
@Setter
@JsonPropertyOrder({"totalRecallOnStart", "modulationMatrices", "remoteAccess"})
@JsonIgnoreProperties(ignoreUnknown = true)
public class MpmSettings {
    private boolean totalRecallOnStart = true;
    private List<ModulationMatrix> modulationMatrices = new ArrayList<>();
    private RemoteAccessSettings remoteAccess = new RemoteAccessSettings();
}
