package com.hypercube.workshop.midiworkshop.api.sysex.library.device;

import com.hypercube.workshop.midiworkshop.api.errors.MidiConfigError;
import com.hypercube.workshop.midiworkshop.api.sysex.library.value.MidiControllerValueMapper;
import com.hypercube.workshop.midiworkshop.api.sysex.macro.CommandCall;
import com.hypercube.workshop.midiworkshop.api.sysex.util.SysExTemplate;
import lombok.Getter;
import lombok.Setter;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;
import java.util.zip.CRC32;

@Getter
public final class MidiDeviceController {
    /**
     * Controller type (how the value is expressed)
     */
    private final ControllerValueType type;
    /**
     * Controller name
     */
    private final String name;
    /**
     * Controller ID in hexadecimal or SYSEX command call (@link {@link CommandCall}
     */
    private final String identity;
    /**
     * Controller ID
     */
    private final int id;
    /**
     * Size of the controller ID (7 or 14 bits)
     */
    private final int idBitDepth;
    /**
     * Minimum value of the controller
     */
    private final int minValue;
    /**
     * Maximum value of the controller
     */
    private final int maxValue;

    /**
     * Templates used to generate the SYSEX frame(s) quickly. A controller can emit several
     * frames, for instance a coarse parameter followed by a fine parameter.
     */
    @Setter
    private List<SysExTemplate> sysExTemplates = List.of();
    /**
     * Optional value transformation applied before the SysEx template(s) are filled.
     */
    @Getter
    private final MidiControllerValueMapper valueMapper;

    public MidiDeviceController(ControllerValueType type, String name, String identity, int minValue, int maxValue) {
        this(type, name, identity, minValue, maxValue, null);
    }

    public MidiDeviceController(ControllerValueType type, String name, String identity, int minValue, int maxValue,
                                MidiControllerValueMapper valueMapper) {
        this.idBitDepth = identity.length() == 4 ? 14 : 7;
        this.type = type == ControllerValueType.CC && idBitDepth == 14 ? ControllerValueType.CC_MSB_LSB : type;
        this.name = name;
        this.identity = identity;
        this.minValue = minValue;
        this.maxValue = maxValue;
        this.valueMapper = valueMapper;
        if (type == ControllerValueType.SYSEX) {
            CRC32 crc = new CRC32();
            crc.update(identity.getBytes(StandardCharsets.UTF_8));
            this.id = (int) crc.getValue();
        } else {
            this.id = Integer.parseInt(identity, 16);
            if (identity.length() == 4) {
                validate7Bits(identity.substring(0, 2), "MSB");
                validate7Bits(identity.substring(2, 4), "LSB");
            } else {
                validate7Bits(identity, "controller number");
            }
        }
    }

    private void validate7Bits(String hex, String label) {
        int value = Integer.parseInt(hex, 16);
        if (value > 0x7F) {
            throw new MidiConfigError("Invalid controller \"%s\" (%s): %s 0x%s exceeds 7 bits".formatted(name, type, label, hex.toUpperCase()));
        }
    }

    public static MidiDeviceController of(String definition) {
        List<String> parts = Arrays.stream(definition.split("\\|"))
                .map(String::trim)
                .toList();
        if (parts.size() != 5 && parts.size() != 6) {
            throw new MidiConfigError("Controller definition must be \"id | name | type | minValue | maxValue[ | valueMapper]\":" + definition);
        }
        String hexaId = parts.get(0);
        String name = parts.get(1);
        ControllerValueType controllerValueType = ControllerValueType.valueOf(parts.get(2));
        int minValue = Integer.parseInt(parts.get(3));
        int maxValue = Integer.parseInt(parts.get(4));
        MidiControllerValueMapper valueMapper = parts.size() == 6 ? loadValueMapper(parts.get(5)) : null;
        return new MidiDeviceController(controllerValueType, name, hexaId, minValue, maxValue, valueMapper);
    }

    private static MidiControllerValueMapper loadValueMapper(String mapperName) {
        if (mapperName == null || mapperName.isBlank()) {
            return null;
        }
        String className = MidiControllerValueMapper.class.getPackageName() + "." + mapperName;
        try {
            Class<?> mapperClass = Class.forName(className);
            return (MidiControllerValueMapper) mapperClass.getDeclaredConstructor()
                    .newInstance();
        } catch (Exception e) {
            throw new MidiConfigError("Unable to create MidiControllerValueMapper class: " + className, e);
        }
    }

    /**
     * Apply the optional value mapper of this controller.
     */
    public MidiControllerValue mapValue(MidiControllerValue value) {
        return valueMapper == null ? value : valueMapper.map(value);
    }

    public int getMSB() {
        return (id >> 8) & 0x7F;
    }

    public int getLSB() {
        return (id >> 0) & 0x7F;
    }

    public boolean isSigned() {
        return minValue < 0;
    }

    /**
     * Stable key used to merge user overrides and to match learned controllers.
     */
    public ControllerKey getKey() {
        return ControllerKey.of(this);
    }

    /**
     * @return the first SysEx template, or {@code null} when this controller is not a SysEx one
     */
    public SysExTemplate getSysExTemplate() {
        return sysExTemplates.isEmpty() ? null : sysExTemplates.getFirst();
    }

    /**
     * Compatibility setter for single-frame SYSEX controllers.
     */
    public void setSysExTemplate(SysExTemplate sysExTemplate) {
        this.sysExTemplates = sysExTemplate == null ? List.of() : List.of(sysExTemplate);
    }

    /**
     * @return a copy of this controller with another display name
     */
    public MidiDeviceController withName(String newName) {
        MidiDeviceController copy = new MidiDeviceController(type, newName, identity, minValue, maxValue, valueMapper);
        // Keep the templates resolved at library load: a renamed SYSEX controller must stay usable.
        copy.sysExTemplates = this.sysExTemplates;
        return copy;
    }

    /**
     * @return the controller definition in the YAML format {@code "id | name | type | min | max[ | mapper]"}
     */
    public String toDefinition() {
        if (valueMapper == null) {
            return "%s | %s | %s | %d | %d".formatted(identity, name, type, minValue, maxValue);
        }
        return "%s | %s | %s | %d | %d | %s".formatted(identity, name, type, minValue, maxValue,
                valueMapper.getClass()
                        .getSimpleName());
    }

    public boolean isNRPN() {
        return switch (type) {
            case CC, CC_MSB_LSB, SYSEX, RPN_MSB, RPN_LSB, RPN_MSB_LSB -> false;
            case NRPN_MSB, NRPN_LSB, NRPN_MSB_LSB -> true;
        };
    }

    public boolean isRPN() {
        return switch (type) {
            case CC, CC_MSB_LSB, SYSEX, NRPN_MSB, NRPN_LSB, NRPN_MSB_LSB -> false;
            case RPN_MSB, RPN_LSB, RPN_MSB_LSB -> true;
        };
    }

    @Override
    public String toString() {
        if (type == ControllerValueType.SYSEX) {
            SysExTemplate template = getSysExTemplate();
            String templateText = template == null ? "" : template.midiRequest()
                    .getValue();
            return "%s (0x%s %s %s)".formatted(name, templateText, identity, type.name());
        } else {
            return "%s (0x%s %s)".formatted(name, identity, type.name());
        }
    }
}
