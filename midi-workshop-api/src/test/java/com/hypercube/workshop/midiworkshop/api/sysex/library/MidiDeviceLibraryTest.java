package com.hypercube.workshop.midiworkshop.api.sysex.library;

import com.hypercube.workshop.midiworkshop.api.errors.MidiConfigError;
import com.hypercube.workshop.midiworkshop.api.midi.firewall.MidiFirewallRule;
import com.hypercube.workshop.midiworkshop.api.ports.remote.client.NetworkClientCredentials;
import com.hypercube.workshop.midiworkshop.api.sysex.library.device.ControllerValueType;
import com.hypercube.workshop.midiworkshop.api.sysex.library.device.MidiControllerValue;
import com.hypercube.workshop.midiworkshop.api.sysex.library.device.MidiDeviceController;
import com.hypercube.workshop.midiworkshop.api.sysex.library.device.MidiDeviceDefinition;
import com.hypercube.workshop.midiworkshop.api.sysex.library.importer.PatchImporter;
import com.hypercube.workshop.midiworkshop.api.sysex.library.io.MidiDeviceRequester;
import com.hypercube.workshop.midiworkshop.api.sysex.macro.CommandMacro;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.Arrays;
import java.util.Objects;

import static org.junit.jupiter.api.Assertions.*;

@Slf4j
class MidiDeviceLibraryTest {
    public static final String DEVICE_NAME = "TG-500";
    public static final File APP_CONFIGFILE = new File("MyAppConfigFile");
    MidiDeviceLibrary midiDeviceLibrary;
    PatchImporter patchImporter;

    @BeforeEach
    void init() {
        MidiDeviceRequester midiDeviceRequester = new MidiDeviceRequester();
        midiDeviceLibrary = new MidiDeviceLibrary(midiDeviceRequester);
        // The library is loaded from a fresh copy in target/ so that imports never pollute
        // the source tree: a 'mvn clean' guarantees us to restart from a clean slate.
        File sourceLibrary = new File("./src/test/resources/devices-library");
        File targetLibrary = new File("./target/test-library/devices-library");
        try {
            deleteRecursively(new File("./target/test-library"));
            copyYamlFiles(sourceLibrary, targetLibrary);
        } catch (IOException e) {
            throw new IllegalStateException("Unable to copy test library to " + targetLibrary, e);
        }
        File applicationFolder = new File("./target/test-library");
        midiDeviceLibrary.load(applicationFolder);
        patchImporter = new PatchImporter(midiDeviceLibrary, midiDeviceRequester);
    }

    private void copyYamlFiles(File source, File target) throws IOException {
        Files.createDirectories(target.toPath());
        File[] children = source.listFiles();
        if (children != null) {
            for (File child : children) {
                String name = child.getName();
                if (name.endsWith(".yml") || name.endsWith(".yaml")) {
                    Files.copy(child.toPath(), new File(target, name).toPath(), StandardCopyOption.REPLACE_EXISTING);
                }
            }
        }
    }

    private void deleteRecursively(File file) {
        if (!file.exists()) {
            return;
        }
        File[] children = file.listFiles();
        if (children != null) {
            Arrays.stream(children)
                    .forEach(this::deleteRecursively);
        }
        file.delete();
    }

    private static byte[] k2600Frame(int command, int... body) {
        return k2600FrameForDevice(0x00, command, body);
    }

    private static byte[] k2600FrameForDevice(int deviceId, int command, int... body) {
        byte[] frame = new byte[6 + body.length];
        frame[0] = (byte) 0xF0;
        frame[1] = 0x07;
        frame[2] = (byte) deviceId;
        frame[3] = 0x78;
        frame[4] = (byte) command;
        for (int i = 0; i < body.length; i++) {
            frame[5 + i] = (byte) body[i];
        }
        frame[frame.length - 1] = (byte) 0xF7;
        return frame;
    }

    @Test
    void load() {
        // WHEN
        MidiDeviceDefinition midiDeviceDefinition = midiDeviceLibrary.getDevice(DEVICE_NAME)
                .get();

        // THEN
        assertEquals(DEVICE_NAME, midiDeviceDefinition.getDeviceName());
        assertEquals(2500, midiDeviceDefinition.getOutputBandWidth());
        assertEquals(21, midiDeviceDefinition.getMacros()
                .size());
    }

    @Test
    void loadFirewall() {
        // GIVEN
        MidiDeviceDefinition device = midiDeviceLibrary.getDevice("Mininova")
                .orElseThrow();

        // THEN
        assertTrue(device.getFirewall()
                .isEnabled());
        assertEquals(1, device.getFirewall()
                .getRules()
                .size());
        MidiFirewallRule matched = device.getFirewall()
                .match(new byte[]{(byte) 0xF0, 0x00, 0x20, 0x29, 0x00, 0x71, 0x00, 0x1E, 0x00, 0x00, 0x01, 0x01, 0x06, 0x09,
                        (byte) 0xF7})
                .orElseThrow();
        assertEquals("Firmware update container", matched.getName());
        // A normal edit-buffer request must not be blocked.
        assertTrue(device.getFirewall()
                .match(new byte[]{(byte) 0xF0, 0x00, 0x20, 0x29, 0x03, 0x01, 0x7F, 0x40, 0x00, 0x00, 0x00, 0x00, 0x00,
                        (byte) 0xF7})
                .isEmpty());
    }

    @Test
    void loadMpk261Firewall() {
        // GIVEN
        MidiDeviceDefinition device = midiDeviceLibrary.getDevice("MPK-261")
                .orElseThrow();

        // THEN
        assertTrue(device.getFirewall()
                .isEnabled());
        assertEquals(2, device.getFirewall()
                .getRules()
                .size());
        MidiFirewallRule update = device.getFirewall()
                .match(new byte[]{(byte) 0xF0, 0x47, 0x00, 0x25, 0x72, 0x00, 0x00, (byte) 0xF7})
                .orElseThrow();
        assertEquals("Enter firmware update mode (erases the OS)", update.getName());
        assertTrue(device.getFirewall()
                .match(new byte[]{(byte) 0xF0, 0x47, 0x00, 0x24, 0x70, 0x3A, 0x31, 0x30, 0x30, (byte) 0xF7})
                .isPresent());
        // A normal read request must not be blocked.
        assertTrue(device.getFirewall()
                .match(new byte[]{(byte) 0xF0, 0x47, 0x00, 0x25, 0x20, 0x00, 0x03, 0x50, 0x00, 0x18, (byte) 0xF7})
                .isEmpty());
    }

    @Test
    void loadK2600RFirewall() {
        // GIVEN
        MidiDeviceDefinition device = midiDeviceLibrary.getDevice("K2600R")
                .orElseThrow();

        // THEN: 7 protected object types x 3 write commands.
        assertTrue(device.getFirewall()
                .isEnabled());
        assertEquals(21, device.getFirewall()
                .getRules()
                .size());

        // WRITE (09) to a 68k code object, DSP microcode or a system table is blocked.
        assertTrue(device.getFirewall()
                .match(k2600Frame(0x09, 0x00, 0x64, 0x00, 0x10))
                .isPresent()); // TABLE (Master id 16)
        assertTrue(device.getFirewall()
                .match(k2600Frame(0x09, 0x00, 0x62))
                .isPresent()); // X_CODE
        assertTrue(device.getFirewall()
                .match(k2600Frame(0x09, 0x00, 0x72))
                .isPresent()); // SHAPE
        assertTrue(device.getFirewall()
                .match(k2600Frame(0x09, 0x00, 0x73))
                .isPresent()); // F_PROC
        assertTrue(device.getFirewall()
                .match(k2600Frame(0x09, 0x01, 0x0E))
                .isPresent()); // DITHER
        assertTrue(device.getFirewall()
                .match(k2600Frame(0x09, 0x01, 0x0F))
                .isPresent()); // KDFX_ALG
        assertTrue(device.getFirewall()
                .match(k2600Frame(0x09, 0x01, 0x10))
                .isPresent()); // STUDIO_PARAM

        // LOAD (01) and NEW (06) use the same type filter.
        assertTrue(device.getFirewall()
                .match(k2600Frame(0x01, 0x00, 0x64))
                .isPresent());
        assertTrue(device.getFirewall()
                .match(k2600Frame(0x06, 0x01, 0x10))
                .isPresent());

        // The device ID is ignored.
        assertTrue(device.getFirewall()
                .match(k2600FrameForDevice(0x7F, 0x09, 0x00, 0x64))
                .isPresent());

        // Normal user objects are allowed.
        assertTrue(device.getFirewall()
                .match(k2600Frame(0x09, 0x01, 0x04, 0x00, 0x01))
                .isEmpty()); // WRITE PROGRAM
        assertTrue(device.getFirewall()
                .match(k2600Frame(0x01, 0x01, 0x04, 0x00, 0x01))
                .isEmpty()); // LOAD PROGRAM
        assertTrue(device.getFirewall()
                .match(k2600Frame(0x06, 0x01, 0x04, 0x00, 0x01))
                .isEmpty()); // NEW PROGRAM

        // Destructive commands and panel/macro automation are intentionally left allowed.
        assertTrue(device.getFirewall()
                .match(k2600Frame(0x07, 0x00, 0x64, 0x00, 0x10))
                .isEmpty()); // DEL TABLE
        assertTrue(device.getFirewall()
                .match(k2600Frame(0x0E, 0x00, 0x00, 0x7F))
                .isEmpty()); // DELBANK, all types and banks
        assertTrue(device.getFirewall()
                .match(k2600Frame(0x14, 0x08, 0x01, 0x00))
                .isEmpty()); // PANEL
        assertTrue(device.getFirewall()
                .match(k2600Frame(0x10))
                .isEmpty()); // LOADMACRO

        // Read commands are allowed.
        assertTrue(device.getFirewall()
                .match(k2600Frame(0x0A, 0x01, 0x04, 0x00, 0x01, 0x01))
                .isEmpty()); // READ PROGRAM
        assertTrue(device.getFirewall()
                .match(k2600Frame(0x04, 0x01, 0x04, 0x00, 0x01))
                .isEmpty()); // DIR PROGRAM
    }

    @Test
    void loadRemoteDevice() {
        // GIVEN / WHEN
        MidiDeviceDefinition device = midiDeviceLibrary.getDevice("Remote")
                .orElseThrow();

        // THEN: host:port is completed with the device name for both directions
        String definition = "hypercube.serverpit.com:10192:Remote";
        assertEquals(definition, device.getOutputMidiDevice());
        assertEquals(definition, device.getInputMidiDevice());
        assertEquals("secret", device.getRemotePassword());
        assertEquals("secret", NetworkClientCredentials.getPassword(definition));
    }

    @Test
    void loadCaseInsensitiveDefinitionFilename() {
        // GIVEN a file whose name only differs by case from the device name
        // (CASE-presets.yml for device "Case")
        // WHEN
        MidiDeviceDefinition device = midiDeviceLibrary.getDevice("Case")
                .orElseThrow();

        // THEN the presets are merged into the device
        var mode = device.getMode("Mode")
                .orElseThrow();
        var bank = mode.getBank("Bank")
                .orElseThrow();
        assertEquals(1, bank.getPresets()
                .size());
        assertEquals("Preset", bank.getPresets()
                .getFirst()
                .name());
    }

    @Test
    void loadDrumkits() {
        // WHEN
        MidiDeviceDefinition midiDeviceDefinition = midiDeviceLibrary.getDevice("CS1x")
                .get();

        // THEN
        var mode = midiDeviceDefinition.getMode("XG")
                .orElseThrow();
        var bank = mode.getBank("XG DRUM KITS")
                .orElseThrow();
        var preset = bank.getPresets()
                .get(0);
        assertEquals(9, bank.getPresets()
                .size());
        assertEquals("Standard Kit", preset.name());
        assertEquals(72, preset.drumMap()
                .size());
    }


    @Test
    void forgeRequestsWithoutParenthesisFail() {
        // WHEN
        Executable actual = () -> CommandMacro.parse(APP_CONFIGFILE, "getAll : --- : AllMulti()");
        // THEN
        assertThrows(MidiConfigError.class, actual);
    }

    @Test
    void importMininovaSysEx() {
        // GIVEN
        MidiDeviceDefinition device = midiDeviceLibrary.getDevice("Mininova")
                .orElseThrow();
        // WHEN
        patchImporter.importSysExFile(device, "SingleMode", new File("./src/test/resources/SysEx/Novation/Mininova/SN Patches II.syx"));
        // THEN
        File dest = new File("./target/test-library/devices-library/Mininova/SingleMode/SN Patches II");
        assertTrue(dest.exists());
        assertEquals(128, Objects.requireNonNull(dest.listFiles()).length);
    }

    @Test
    void parseMininovaControllers() {
        // GIVEN
        MidiDeviceDefinition device = midiDeviceLibrary.getDevice("Mininova")
                .orElseThrow();
        // THEN
        assertEquals(5, device.getControllers()
                .size());
        MidiDeviceController firstController = device.getControllers()
                .get(0);
        MidiDeviceController lastController = device.getControllers()
                .get(4);
        assertEquals("45", firstController
                .getIdentity());
        assertEquals(7, firstController
                .getIdBitDepth());
        assertEquals(ControllerValueType.CC, firstController
                .getType());
        assertEquals("004C", lastController
                .getIdentity());
        assertEquals(14, lastController
                .getIdBitDepth());
        assertEquals(ControllerValueType.NRPN_MSB_LSB, lastController
                .getType());
    }

    @Test
    void parseSYSEXControllers() {
        // GIVEN
        MidiDeviceDefinition device = midiDeviceLibrary.getDevice("TG-500")
                .orElseThrow();
        // THEN
        assertEquals(1, device.getControllers()
                .size());
        MidiDeviceController firstController = device.getControllers()
                .get(0);

        assertEquals(ControllerValueType.SYSEX, firstController
                .getType());
        assertNotNull(firstController.getSysExTemplate());

        for (int i = 0; i < 10; i++) {
            byte[] payload = firstController.getSysExTemplate()
                    .forgePayload(MidiControllerValue.from32BitsSignedValue(i));
            assertEquals(11, payload.length);
            assertEquals(i, payload[9]);
        }
    }

    @Test
    void importTG500SysExSuper() {
        // GIVEN
        MidiDeviceDefinition device = midiDeviceLibrary.getDevice("TG-500")
                .orElseThrow();
        // WHEN
        patchImporter.importSysExFile(device, "VoiceMode", new File("src/test/resources/SysEx/Yamaha/TG-500/super.mid"));
        // THEN
        File dest = new File("target/test-library/devices-library/TG-500/VoiceMode/Super");
        assertTrue(dest.exists());
        assertEquals(257, Objects.requireNonNull(dest.listFiles()).length);
        dest = new File("target/test-library/devices-library/TG-500/PerformanceMode/Super");
        assertTrue(dest.exists());
        assertEquals(128, Objects.requireNonNull(dest.listFiles()).length);
    }

    @Test
    void importTG500SysExTop40() {
        // GIVEN
        MidiDeviceDefinition device = midiDeviceLibrary.getDevice("TG-500")
                .orElseThrow();
        // WHEN
        patchImporter.importSysExFile(device, "VoiceMode", new File("./src/test/resources/SysEx/Yamaha/TG-500/top40.mid"));
        // THEN
        File dest = new File("./target/test-library/devices-library/TG-500/VoiceMode/Top40");
        assertTrue(dest.exists());
        File[] files = dest.listFiles();
        assertEquals(257, files.length);
        dest = new File("./target/test-library/devices-library/TG-500/PerformanceMode/Top40");
        assertTrue(dest.exists());
        assertEquals(128, Objects.requireNonNull(dest.listFiles()).length);
    }
}
