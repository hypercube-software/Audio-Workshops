package com.hypercube.workshop.midiworkshop.sysex.kurzweil;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.shell.core.command.annotation.Command;
import org.springframework.shell.core.command.annotation.CommandGroup;
import org.springframework.shell.core.command.annotation.Option;
import org.springframework.stereotype.Component;

import java.nio.file.Path;

@Component
@CommandGroup(name = "Kurzweil CLI")
@Slf4j
@RequiredArgsConstructor
public class KurzweilCli {
    private final KurzweilExplorer kurzweilExplorer;

    @Command(name = "extract-kurzweil-programs", description = "Extract Kurzweil Programs")
    public void extractKurzweilPrograms(@Option(shortName = 'd', description = "Device Name") String deviceName) {
        kurzweilExplorer.listProgramBanks(deviceName);
    }

    @Command(name = "get-kurzweil-sample", description = "Extract Kurzweil sample")
    public void getKurzweilSample(@Option(shortName = 'd', description = "Device Name") String deviceName, @Option(shortName = 's', description = "Sample Id") int sampleId) {
        kurzweilExplorer.getSample(deviceName, sampleId);
    }

    @Command(name = "get-kurzweil-object", description = "Extract Kurzweil object")
    public void getKurzweilObject(@Option(shortName = 'd', description = "Device Name") String deviceName,
                                  @Option(shortName = 't', description = "Object type in decimal") int type,
                                  @Option(shortName = 'i', description = "Object id in decimal") int id) {
        kurzweilExplorer.loadObject(deviceName, type, id);
    }

    @Command(name = "dir-kurzweil-objects", description = "Dir Kurzweil Bank")
    public void dirKurzweilObjects(@Option(shortName = 'd', description = "Device Name") String deviceName,
                                   @Option(shortName = 't', description = "Object type in decimal") int type,
                                   @Option(shortName = 'b', description = "Bank number in decimal") int bank) {
        kurzweilExplorer.dirBank(deviceName, type, bank);
    }

    @Command(name = "send-kurzweil-patch", description = "Send Kurzweil Patch")
    public void sendKurzweilPatch(@Option(shortName = 'd', description = "Device Name") String deviceName,
                                  @Option(shortName = 'f', description = "SysEx file") String filename
    ) {
        kurzweilExplorer.sendPatch(deviceName, Path.of(filename));
    }
}
