package com.hypercube.mpm.javafx.widgets.dialog.ports;

import com.hypercube.mpm.javafx.error.ApplicationError;
import com.hypercube.workshop.midiworkshop.api.ports.remote.client.NetworkMidiOutPort;
import com.hypercube.workshop.midiworkshop.api.sysex.library.device.MidiDeviceDefinition;
import lombok.experimental.UtilityClass;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.PrintWriter;
import java.nio.file.Files;
import java.util.List;

/**
 * Write the user overrides of a device definition in its {@code -user.yml} file.
 * <p>The file is updated line by line so the comments and the settings not managed by the ports
 * dialog are preserved.</p>
 */
@UtilityClass
public class DevicePortsYaml {
    public static final String INPUT_MIDI_DEVICE_YAML_DEFINITION = "inputMidiDevice:";
    public static final String OUTPUT_MIDI_DEVICE_YAML_DEFINITION = "outputMidiDevice:";
    public static final String DAW_MIDI_DEVICE_YAML_DEFINITION = "dawMidiDevice:";
    public static final String REMOTE_PASSWORD_YAML_DEFINITION = "remotePassword:";

    public void save(MidiDeviceDefinition device) {
        File definitionFile = device.getDefinitionFile();
        File userFile = new File(definitionFile.getAbsolutePath()
                .replace(".yml", "-user.yml"));
        if (!userFile.exists()) {
            writeNewFile(device, userFile);
        } else {
            updateExistingFile(device, userFile);
        }
    }

    private void writeNewFile(MidiDeviceDefinition device, File userFile) {
        try (PrintWriter out = new PrintWriter(userFile)) {
            out.println("deviceName: \"%s\"".formatted(device.getDeviceName()));
            out.println("brand: \"%s\"".formatted(device.getBrand()));
            out.println("#");
            out.println("# MIDI port used to receive messages from the device");
            out.println("#");
            writeInputMidiDevice(device, out);
            out.println("#");
            out.println("# MIDI port used to send messages to the device");
            out.println("#");
            writeOutputMidiDevice(device, out);
            out.println("#");
            out.println("# Password sent to the remote server when a network endpoint is configured");
            out.println("#");
            writeRemotePassword(device, out);
            out.println("#");
            out.println("# Virtual MIDI port used to convert back 8 bit CC from DAW to 16 CC to the device");
            out.println("#");
            writeDawMidiDevice(device, out);
        } catch (FileNotFoundException e) {
            throw new ApplicationError(e);
        }
    }

    private void updateExistingFile(MidiDeviceDefinition device, File userFile) {
        try {
            List<String> lines = Files.readAllLines(userFile.toPath());
            boolean inputMidiDeviceIsSet = false;
            boolean outputMidiDeviceIsSet = false;
            boolean dawMidiDeviceIsSet = false;
            boolean remotePasswordIsSet = false;
            for (String line : lines) {
                String lineCut = removeComment(line);
                if (lineCut.contains(INPUT_MIDI_DEVICE_YAML_DEFINITION)) {
                    inputMidiDeviceIsSet = true;
                } else if (lineCut.contains(OUTPUT_MIDI_DEVICE_YAML_DEFINITION)) {
                    outputMidiDeviceIsSet = true;
                } else if (lineCut.contains(DAW_MIDI_DEVICE_YAML_DEFINITION)) {
                    dawMidiDeviceIsSet = true;
                } else if (lineCut.contains(REMOTE_PASSWORD_YAML_DEFINITION)) {
                    remotePasswordIsSet = true;
                }
            }
            try (PrintWriter out = new PrintWriter(userFile)) {
                for (String line : lines) {
                    String lineCut = removeComment(line);
                    if (lineCut.contains(INPUT_MIDI_DEVICE_YAML_DEFINITION)) {
                        writeInputMidiDevice(device, out);
                    } else if (lineCut.contains(OUTPUT_MIDI_DEVICE_YAML_DEFINITION)) {
                        writeOutputMidiDevice(device, out);
                    } else if (lineCut.contains(DAW_MIDI_DEVICE_YAML_DEFINITION)) {
                        writeDawMidiDevice(device, out);
                    } else if (lineCut.contains(REMOTE_PASSWORD_YAML_DEFINITION)) {
                        writeRemotePassword(device, out);
                    } else {
                        out.println(line);
                    }
                }
                if (!inputMidiDeviceIsSet) {
                    writeInputMidiDevice(device, out);
                }
                if (!outputMidiDeviceIsSet) {
                    writeOutputMidiDevice(device, out);
                }
                if (!dawMidiDeviceIsSet) {
                    writeDawMidiDevice(device, out);
                }
                if (!remotePasswordIsSet) {
                    writeRemotePassword(device, out);
                }
            }
        } catch (IOException e) {
            throw new ApplicationError(e);
        }
    }

    private void writeInputMidiDevice(MidiDeviceDefinition device, PrintWriter out) {
        if (isRemote(device)) {
            // The input port is derived from the output endpoint when the library is loaded.
            out.println("inputMidiDevice: null");
        } else if (device.getInputMidiDevice() != null) {
            out.println("inputMidiDevice: \"%s\"".formatted(device.getInputMidiDevice()));
        } else {
            out.println("inputMidiDevice: null");
        }
    }

    private void writeOutputMidiDevice(MidiDeviceDefinition device, PrintWriter out) {
        if (isRemote(device)) {
            // Store only host:port: the device name is appended when the library is loaded.
            out.println("outputMidiDevice: \"%s\"".formatted(NetworkMidiOutPort.getRemoteEndpoint(device.getOutputMidiDevice())));
        } else if (device.getOutputMidiDevice() != null) {
            out.println("outputMidiDevice: \"%s\"".formatted(device.getOutputMidiDevice()));
        } else {
            out.println("outputMidiDevice: null");
        }
    }

    private void writeDawMidiDevice(MidiDeviceDefinition device, PrintWriter out) {
        if (device.getDawMidiDevice() != null) {
            out.println("dawMidiDevice: \"%s\"".formatted(device.getDawMidiDevice()));
        } else {
            out.println("dawMidiDevice: null");
        }
    }

    private void writeRemotePassword(MidiDeviceDefinition device, PrintWriter out) {
        if (device.getRemotePassword() != null) {
            out.println("remotePassword: \"%s\"".formatted(escapeYaml(device.getRemotePassword())));
        } else {
            out.println("remotePassword: null");
        }
    }

    private String escapeYaml(String value) {
        return value.replace("\\", "\\\\")
                .replace("\"", "\\\"");
    }

    private boolean isRemote(MidiDeviceDefinition device) {
        return NetworkMidiOutPort.isRemoteAddress(device.getOutputMidiDevice());
    }

    private String removeComment(String line) {
        int idx = line.indexOf("#");
        if (idx != -1) {
            return line.substring(0, idx);
        } else {
            return line;
        }
    }
}
