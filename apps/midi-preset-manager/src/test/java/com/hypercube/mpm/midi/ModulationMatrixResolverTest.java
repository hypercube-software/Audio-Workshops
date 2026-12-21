package com.hypercube.mpm.midi;

import com.hypercube.mpm.config.ModulationMatrix;
import com.hypercube.workshop.midiworkshop.api.CustomMidiEvent;
import com.hypercube.workshop.midiworkshop.api.errors.MidiConfigError;
import com.hypercube.workshop.midiworkshop.api.sysex.library.device.ControllerValueType;
import com.hypercube.workshop.midiworkshop.api.sysex.library.device.MidiDeviceController;
import com.hypercube.workshop.midiworkshop.api.sysex.library.device.MidiDeviceDefinition;
import org.junit.jupiter.api.Test;

import javax.sound.midi.InvalidMidiDataException;
import javax.sound.midi.ShortMessage;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ModulationMatrixResolverTest {

    @Test
    void autoMapsControllersWithTheSameName() {
        MidiDeviceDefinition source = device("MPK-261",
                controller("Modulation", "01", 0, 127),
                controller("Expression", "0B", 0, 127));
        MidiDeviceDefinition target = device("Micron",
                controller("Modulation", "01", 0, 127),
                controller("FM 1", "0009", 0, 1000));

        List<MidiControllerMapping> mappings = ModulationMatrixResolver.autoMappings(source, target);

        assertEquals(1, mappings.size());
        assertEquals("Modulation", mappings.getFirst()
                .getSrc()
                .getName());
        assertEquals("Modulation", mappings.getFirst()
                .getDst()
                .getName());
    }

    @Test
    void explicitMatrixOverridesAutomaticMapping() {
        MidiDeviceDefinition source = device("MPK-261",
                controller("Modulation", "01", 0, 127),
                controller("Expression", "0B", 0, 127));
        MidiDeviceDefinition target = device("Micron",
                controller("Modulation", "01", 0, 127),
                controller("FM 1", "0009", 0, 1000));
        ModulationMatrix matrix = new ModulationMatrix("MPK-261", "Micron",
                List.of(Map.of("Modulation", "FM 1")));

        List<MidiControllerMapping> mappings = ModulationMatrixResolver.resolve(source, target, List.of(matrix));

        assertEquals(1, mappings.size());
        assertEquals("Modulation", mappings.getFirst()
                .getSrc()
                .getName());
        assertEquals("FM 1", mappings.getFirst()
                .getDst()
                .getName());
    }

    @Test
    void emptyExplicitMatrixDisablesAutomaticMapping() {
        MidiDeviceDefinition source = device("MPK-261", controller("Modulation", "01", 0, 127));
        MidiDeviceDefinition target = device("Micron", controller("Modulation", "01", 0, 127));
        ModulationMatrix matrix = new ModulationMatrix("MPK-261", "Micron", List.of());

        assertTrue(ModulationMatrixResolver.resolve(source, target, List.of(matrix))
                .isEmpty());
    }

    @Test
    void resolvedMappingsAreUsedByTheTransformer() throws InvalidMidiDataException {
        MidiDeviceDefinition source = device("MPK-261", controller("Modulation", "01", 0, 127));
        MidiDeviceDefinition target = device("Micron",
                controller("Modulation", "01", 0, 127),
                controller("FM 1", "4A", 0, 127));
        ModulationMatrix matrix = new ModulationMatrix("MPK-261", "Micron",
                List.of(Map.of("Modulation", "FM 1")));
        List<MidiControllerMapping> mappings = ModulationMatrixResolver.resolve(source, target, List.of(matrix));
        MidiTransformer transformer = new MidiTransformer(source, target, null, mappings);

        List<CustomMidiEvent> output = transformer.transform(0,
                new CustomMidiEvent(new ShortMessage(ShortMessage.CONTROL_CHANGE, 0, 0x01, 100)));

        assertEquals(1, output.size());
        byte[] payload = output.getFirst()
                .getMessage()
                .getMessage();
        assertEquals(0x4A, payload[1] & 0xFF);
        assertEquals(100, payload[2] & 0xFF);
    }

    @Test
    void oneSourceControllerCanDriveSeveralTargets() throws InvalidMidiDataException {
        MidiDeviceDefinition source = device("MPK-261", controller("Modulation", "01", 0, 127));
        MidiDeviceDefinition target = device("Micron",
                controller("FM 1", "4A", 0, 127),
                controller("VCA Attack", "4B", 0, 127));
        ModulationMatrix matrix = new ModulationMatrix("MPK-261", "Micron",
                List.of(Map.of("Modulation", "FM 1"), Map.of("Modulation", "VCA Attack")));

        List<MidiControllerMapping> mappings = ModulationMatrixResolver.resolve(source, target, List.of(matrix));
        assertEquals(2, mappings.size());
        MidiTransformer transformer = new MidiTransformer(source, target, null, mappings);

        List<CustomMidiEvent> output = transformer.transform(0,
                new CustomMidiEvent(new ShortMessage(ShortMessage.CONTROL_CHANGE, 0, 0x01, 100)));

        assertEquals(List.of("B04A64", "B04B64"),
                output.stream().map(CustomMidiEvent::getHexValues).toList());
    }

    @Test
    void duplicateExactMappingsAreIgnored() {
        MidiDeviceDefinition source = device("MPK-261", controller("Modulation", "01", 0, 127));
        MidiDeviceDefinition target = device("Micron", controller("FM 1", "4A", 0, 127));
        ModulationMatrix matrix = new ModulationMatrix("MPK-261", "Micron",
                List.of(Map.of("Modulation", "FM 1"), Map.of("Modulation", "FM 1")));

        List<MidiControllerMapping> mappings = ModulationMatrixResolver.resolve(source, target, List.of(matrix));

        assertEquals(1, mappings.size());
    }

    @Test
    void resolvesALegacyGeneratedCcNameAfterTheControllerWasRenamed() {
        MidiDeviceDefinition source = device("MPK-261", controller("Fader 1", "14", 0, 127));
        MidiDeviceDefinition target = device("JV-880", controller("Modulation", "01", 0, 127));
        ModulationMatrix matrix = new ModulationMatrix("MPK-261", "JV-880",
                List.of(Map.of("CC 0x14", "Modulation")));

        List<MidiControllerMapping> mappings = ModulationMatrixResolver.resolve(source, target, List.of(matrix));

        assertEquals(1, mappings.size());
        assertEquals("Fader 1", mappings.getFirst()
                .getSrc()
                .getName());
        assertEquals("Modulation", mappings.getFirst()
                .getDst()
                .getName());
    }

    @Test
    void missingControllersAreIgnoredWithAWarning() {
        MidiDeviceDefinition source = device("MPK-261",
                controller("Modulation", "01", 0, 127),
                controller("Expression", "0B", 0, 127));
        MidiDeviceDefinition target = device("Micron",
                controller("FM 1", "0009", 0, 1000),
                controller("VCA Attack", "0042", 0, 255));
        ModulationMatrix matrix = new ModulationMatrix("MPK-261", "Micron",
                List.of(Map.of("Deleted Source", "FM 1"),
                        Map.of("Modulation", "Deleted Target"),
                        Map.of("Expression", "VCA Attack")));

        List<MidiControllerMapping> mappings = ModulationMatrixResolver.resolve(source, target, List.of(matrix));

        assertEquals(1, mappings.size());
        assertEquals("Expression", mappings.getFirst()
                .getSrc()
                .getName());
        assertEquals("VCA Attack", mappings.getFirst()
                .getDst()
                .getName());
    }

    @Test
    void sameNameWithDifferentTypesIsAllowedAndResolvedByType() throws InvalidMidiDataException {
        MidiDeviceDefinition source = device("Summit",
                new MidiDeviceController(ControllerValueType.CC_MSB_LSB, "Filter Cutoff", "1D3D", 0, 16320));
        MidiDeviceController ccCutoff = new MidiDeviceController(ControllerValueType.CC, "Filter Cutoff", "4A", 0, 127);
        MidiDeviceController sysexCutoff = new MidiDeviceController(ControllerValueType.SYSEX,
                "Filter Cutoff", "NormalVoiceParam($01,$0B,$00,lsb)", 0, 127);
        MidiDeviceDefinition target = device("TG-500", ccCutoff, sysexCutoff);

        ModulationMatrixResolver.validateUniqueControllerNames(source);
        ModulationMatrixResolver.validateUniqueControllerNames(target);

        List<MidiControllerMapping> automatic = ModulationMatrixResolver.autoMappings(source, target);
        assertEquals(1, automatic.size());
        assertEquals(ControllerValueType.CC, automatic.getFirst()
                .getDst()
                .getType());
        assertEquals(0x4A, automatic.getFirst()
                .getDst()
                .getId());

        ModulationMatrix byCategory = new ModulationMatrix("Summit", "TG-500",
                List.of(Map.of("Filter Cutoff", "Filter Cutoff")));
        List<MidiControllerMapping> categoryMappings = ModulationMatrixResolver.resolve(source, target, List.of(byCategory));
        assertEquals(1, categoryMappings.size());
        assertEquals(ControllerValueType.CC, categoryMappings.getFirst()
                .getDst()
                .getType());

        ModulationMatrix byType = new ModulationMatrix("Summit", "TG-500",
                List.of(Map.of("Filter Cutoff", "Filter Cutoff [SYSEX]")));
        List<MidiControllerMapping> typeMappings = ModulationMatrixResolver.resolve(source, target, List.of(byType));
        assertEquals(1, typeMappings.size());
        assertEquals(ControllerValueType.SYSEX, typeMappings.getFirst()
                .getDst()
                .getType());

        ModulationMatrix legacyNames = new ModulationMatrix("Summit", "TG-500",
                List.of(Map.of("Filter Freq", "Brightness")));
        List<MidiControllerMapping> legacyMappings = ModulationMatrixResolver.resolve(source, target, List.of(legacyNames));
        assertEquals(1, legacyMappings.size());
        assertEquals(ControllerValueType.CC, legacyMappings.getFirst()
                .getDst()
                .getType());
    }

    @Test
    void duplicateSourceNamesAreDisambiguatedByTypeSuffix() {
        MidiDeviceController ccCutoff = new MidiDeviceController(ControllerValueType.CC, "Filter Cutoff", "4A", 0, 127);
        MidiDeviceController sysexCutoff = new MidiDeviceController(ControllerValueType.SYSEX,
                "Filter Cutoff", "NormalVoiceParam($01,$0B,$00,lsb)", 0, 127);
        MidiDeviceDefinition source = device("TG-500", ccCutoff, sysexCutoff);
        MidiDeviceDefinition target = device("JV-880",
                new MidiDeviceController(ControllerValueType.SYSEX, "Filter Cutoff", "setPatchParam($4A,lsb)", 0, 127));
        ModulationMatrix matrix = new ModulationMatrix("TG-500", "JV-880",
                List.of(Map.of("Filter Cutoff [SYSEX]", "Filter Cutoff")));

        List<MidiControllerMapping> mappings = ModulationMatrixResolver.resolve(source, target, List.of(matrix));

        assertEquals(1, mappings.size());
        assertEquals(ControllerValueType.SYSEX, mappings.getFirst()
                .getSrc()
                .getType());
    }

    @Test
    void duplicateControllerNamesInADeviceAreAnError() {
        MidiDeviceDefinition source = device("DAW",
                controller("VCA Attack", "16", 0, 127),
                controller("VCA Attack", "1A", 0, 127));
        MidiDeviceDefinition target = device("Micron", controller("VCA Attack", "0042", 0, 255));
        ModulationMatrix matrix = new ModulationMatrix("DAW", "Micron",
                List.of(Map.of("VCA Attack", "VCA Attack")));

        assertThrows(MidiConfigError.class, () -> ModulationMatrixResolver.validateUniqueControllerNames(source));
        assertThrows(MidiConfigError.class, () -> ModulationMatrixResolver.resolve(source, target, List.of(matrix)));
        assertTrue(ModulationMatrixResolver.autoMappings(source, target)
                .isEmpty());
    }

    private static MidiDeviceDefinition device(String name, MidiDeviceController... controllers) {
        MidiDeviceDefinition device = new MidiDeviceDefinition();
        device.setDeviceName(name);
        device.setControllers(List.of(controllers));
        return device;
    }

    private static MidiDeviceController controller(String name, String identity, int min, int max) {
        ControllerValueType type = identity.length() == 4
                ? ControllerValueType.NRPN_MSB_LSB
                : ControllerValueType.CC;
        return new MidiDeviceController(type, name, identity, min, max);
    }
}
