package com.hypercube.workshop.midiworkshop.api.sysex.library.device;

import com.hypercube.workshop.midiworkshop.api.errors.MidiConfigError;
import com.hypercube.workshop.midiworkshop.api.midi.firewall.MidiFirewall;
import com.hypercube.workshop.midiworkshop.api.ports.remote.NetworkIdBuilder;
import com.hypercube.workshop.midiworkshop.api.presets.MidiBankFormat;
import com.hypercube.workshop.midiworkshop.api.presets.MidiPresetCategory;
import com.hypercube.workshop.midiworkshop.api.presets.MidiPresetNaming;
import com.hypercube.workshop.midiworkshop.api.sysex.checksum.DefaultChecksum;
import com.hypercube.workshop.midiworkshop.api.sysex.library.importer.PatchOverride;
import com.hypercube.workshop.midiworkshop.api.sysex.library.io.response.MidiResponseMapper;
import com.hypercube.workshop.midiworkshop.api.sysex.macro.CommandCall;
import com.hypercube.workshop.midiworkshop.api.sysex.macro.CommandMacro;
import com.hypercube.workshop.midiworkshop.api.sysex.util.SysExChecksum;
import lombok.Getter;
import lombok.Setter;
import lombok.extern.slf4j.Slf4j;

import java.io.File;
import java.util.*;
import java.util.stream.Collectors;

@Getter
@Setter
@Slf4j
public class MidiDeviceDefinition {
    public static final String DAW_DEVICE_NAME = "DAW";
    /**
     * Where this device has been defined
     */
    private File definitionFile;
    /**
     * Name of the device
     */
    private String deviceName;
    /**
     * Device brand
     */
    private String brand;
    /**
     * Midi port receiving messages from the device, or remote device host:port:name
     */
    private String inputMidiDevice;
    /**
     * Midi port sending messages to the device, or remote device host:port:name
     */
    private String outputMidiDevice;
    /**
     * Midi port send messages from the DAW for this device
     */
    private String dawMidiDevice;
    /**
     * Password sent to the remote server when this device is reached through a network endpoint.
     * <p>It is only used when {@code inputMidiDevice}/{@code outputMidiDevice} hold a
     * {@code host:port:name} definition. A null value means no authentication.</p>
     */
    private String remotePassword;
    /**
     * When true, the MIDI interface is woken up with Active Sensing before restoring the patches
     * of this device (total recall). Some interfaces with automatic direction detection (such as
     * the ESI M8U eX) drop the first messages until they have received traffic.
     * <p>Disabled by default. The nullable wrapper lets a {@code -user.yml} file override an
     * explicit {@code true} with {@code false}.</p>
     */
    private Boolean wakeUpMidiInterface;
    /**
     * Optional throughput limit in bytes per second for live controller traffic (Control Change
     * and SysEx) sent by the application router. Excess messages are dropped and the latest one
     * is re-sent when the budget allows. Dumps and patch transfers are not throttled.
     */
    private Integer outputBandWidth;
    /**
     * How many ms we have to way after sending a sysex
     */
    private Integer sysExPauseMs;
    /**
     * Maximum time in ms we wait the response of the device (typically during backup)
     */
    private Integer inactivityTimeoutMs;
    /**
     * How the device select patches
     */
    private MidiBankFormat presetFormat;
    /**
     * Name of the checksum to use
     */
    private String checksum = DefaultChecksum.class.getSimpleName();
    /**
     * How patch names can be retreived on this device
     */
    private MidiPresetNaming presetNaming;
    /**
     * How long the device makes to load new patches in ms
     */
    private int presetLoadTimeMs = 1000;
    /**
     * How long the device makes to change mode in ms
     */
    private int modeLoadTimeMs = 1000;
    /**
     * Decoding key used to convert 7 bits SysEx to the real 8 bit payload
     */
    private MidiDeviceDecodingKey decodingKey;
    /**
     * Macros definitions for this device
     */
    private List<CommandMacro> macros = new ArrayList<>();
    /**
     * Patch categories defined globally for the device.
     * <p>They can be overriden at the mode level</p>
     */
    private List<MidiPresetCategory> categories = new ArrayList<>();
    /**
     * Which MIDI controllers are available in this device
     */
    private List<MidiDeviceController> controllers = new ArrayList<>();
    /**
     * How many modes are supported in this device (Typically Voice, Multi, Performance)
     */
    private Map<String, MidiDeviceMode> deviceModes = new HashMap<>();
    /**
     * Mappers used to extract data from SysEx response (Typically patch names and categories)
     */
    private Map<String, MidiResponseMapper> mappers = new HashMap<>();
    /**
     * Used to import SysEx files and modify them to match the Edit Buffer only
     */
    private List<PatchOverride> patchOverrides;
    /**
     * Optional MIDI firewall. Rules are compiled when the device library is loaded.
     * <p>When no rule is configured, the firewall is inactive and matching costs nothing.</p>
     */
    private MidiFirewall firewall = MidiFirewall.INACTIVE;

    /**
     * Never return {@code null}: a device without a {@code firewall} section uses the inactive
     * singleton.
     */
    public MidiFirewall getFirewall() {
        return firewall == null ? MidiFirewall.INACTIVE : firewall;
    }

    public boolean isWakeUpMidiInterface() {
        return Boolean.TRUE.equals(wakeUpMidiInterface);
    }

    public Optional<MidiDeviceMode> getMode(String mode) {
        return Optional.ofNullable(deviceModes.get(mode));
    }

    /**
     * Given a command call, tell if some macros matches the call
     *
     * @param commandCall The command call
     * @return matched macros
     */
    public List<CommandMacro> matchMacros(CommandCall commandCall) {
        return macros
                .stream()
                .filter(m -> m.matches(commandCall))
                .toList();
    }

    /**
     * Look for a macro for a given macro call.
     *
     * @throws MidiConfigError if the macro is not found or there is more than 1 match
     */
    public CommandMacro getMacro(CommandCall commandCall) {
        var matches = matchMacros(commandCall);
        log.trace("Found {} macros", matches.size());
        if (matches.isEmpty()) {
            throw new MidiConfigError("Undefined macro for device %s: %s".formatted(deviceName, commandCall.toString()));
        } else if (matches.size() > 1) {
            String msg = matches.stream()
                    .map(CommandMacro::toString)
                    .collect(Collectors.joining("\n"));
            throw new MidiConfigError("Ambiguous macro commandCall, multiple name are available for " + commandCall.toString() + "\n" + msg);
        }
        return matches.getFirst();
    }

    public MidiPresetCategory getCategory(MidiDeviceMode mode, int categoryIndex) {
        if (categoryIndex >= 0 && categoryIndex < mode.getCategories()
                .size()) {
            return mode.getCategories()
                    .get(categoryIndex);
        } else {
            return MidiPresetCategory.of("Unknown " + categoryIndex);
        }
    }

    public Optional<MidiDeviceBank> getBank(String bankName) {
        for (var mode : getDeviceModes().values()) {
            for (var bank : mode.getBanks()
                    .values()) {
                if (bank.getName()
                        .equals(bankName)) {
                    return Optional.of(bank);
                }
            }
        }
        return Optional.empty();
    }

    public int getBankId(String bankName) {
        String bankNumber = getBank(bankName).map(MidiDeviceBank::getCommand)
                .orElseThrow(() -> new MidiConfigError("Bank name '%s' not defined in presetBanks section for device '%s'".formatted(bankName, deviceName)));
        return parseBankNumber(bankNumber);
    }

    public int getBankId(MidiDeviceBank bank) {
        String bankNumber = Optional.ofNullable(bank.getCommand())
                .orElseThrow(() -> new MidiConfigError("Bank name '%s' not defined in presetBanks section for device '%s'".formatted(bank.getName(), deviceName)));
        return parseBankNumber(bankNumber);
    }

    public int getCategoryCode(MidiDeviceMode mode, String categoryName) {
        if (categoryName == null) {
            return 0;
        }
        for (int c = 0; c < mode.getCategories()
                .size(); c++) {
            if (mode.getCategories()
                    .get(c)
                    .matches(categoryName)) {
                return c;
            }
        }
        return 0;
    }

    public Optional<MidiResponseMapper> getMapper(String mapperName) {
        return Optional.ofNullable(mappers.get(mapperName));
    }

    public Optional<MidiDeviceBank> getBankByCommand(String command) {
        for (var mode : getDeviceModes().values()) {
            for (var bank : mode.getBanks()
                    .values()) {
                if (command.equals(bank.getCommand()) || ("$" + command).equals(bank.getCommand())) {
                    return Optional.of(bank);
                }
            }
        }
        return Optional.empty();
    }

    public boolean matchNetworkId(long networkId) {
        return getDeviceNetworkId() == networkId;
    }

    public long getDeviceNetworkId() {
        return NetworkIdBuilder.getDeviceNetworkId(this.deviceName);
    }

    public SysExChecksum newCheckSum() {
        String className = DefaultChecksum.class.getPackageName() + "." + getChecksum();
        try {
            Class<?> checksumClass = Class.forName(className);
            return (SysExChecksum) checksumClass.getDeclaredConstructor()
                    .newInstance();
        } catch (Exception e) {
            throw new MidiConfigError("Unable to create CheckSum class: " + className, e);
        }
    }

    private int parseBankNumber(String bankNumber) {
        try {
            if (bankNumber.startsWith("$")) {
                return Integer.parseInt(bankNumber.substring(1), 16);
            } else if (bankNumber.startsWith("0x")) {
                return Integer.parseInt(bankNumber.substring(2), 16);
            } else {
                return Integer.parseInt(bankNumber, 10);
            }
        } catch (NumberFormatException e) {
            throw new MidiConfigError("Bank name '%s' not defined in presetBanks section for device '%s'".formatted(bankNumber, deviceName));
        }
    }
}
