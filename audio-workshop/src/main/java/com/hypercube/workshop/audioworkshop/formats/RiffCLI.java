package com.hypercube.workshop.audioworkshop.formats;

import com.hypercube.workshop.audioworkshop.files.riff.RiffFileInfo;
import com.hypercube.workshop.audioworkshop.files.riff.RiffReader;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.shell.core.command.annotation.Command;
import org.springframework.shell.core.command.annotation.Option;
import org.springframework.stereotype.Component;

import java.io.File;
import java.io.IOException;

@Slf4j
@Component
@AllArgsConstructor
public class RiffCLI {
    @Command(name = "parse-npr", description = "Load a file")
    public void parseNpr(@Option(shortName = 'i') File file) throws IOException {
        try (RiffReader riffReader = new RiffReader(file, false)) {
            RiffFileInfo riffFileInfo = riffReader.parse();
        }
    }
}

