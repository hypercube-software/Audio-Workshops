package com.hypercube.workshop.midiworkshop.sysex;

import tools.jackson.databind.MapperFeature;
import tools.jackson.databind.SerializationFeature;
import tools.jackson.databind.module.SimpleModule;
import tools.jackson.dataformat.yaml.YAMLMapper;
import com.hypercube.workshop.midiworkshop.api.MidiPortsManager;
import com.hypercube.workshop.midiworkshop.api.config.ConfigHelper;
import com.hypercube.workshop.midiworkshop.api.errors.MidiError;
import com.hypercube.workshop.midiworkshop.api.ports.local.in.MidiInPort;
import com.hypercube.workshop.midiworkshop.api.ports.local.out.MidiOutPort;
import com.hypercube.workshop.midiworkshop.api.presets.crawler.CrawlingDomain;
import com.hypercube.workshop.midiworkshop.api.presets.crawler.MidiPresetCrawler;
import com.hypercube.workshop.midiworkshop.api.sysex.device.Device;
import com.hypercube.workshop.midiworkshop.api.sysex.device.Devices;
import com.hypercube.workshop.midiworkshop.api.sysex.device.memory.dump.DeviceMemoryDumper;
import com.hypercube.workshop.midiworkshop.api.sysex.device.memory.dump.DeviceMemoryVisitor;
import com.hypercube.workshop.midiworkshop.api.sysex.device.memory.MemorySpace;
import com.hypercube.workshop.midiworkshop.api.sysex.device.memory.MemorySpaceAddressing;
import com.hypercube.workshop.midiworkshop.api.sysex.device.memory.map.MemoryField;
import com.hypercube.workshop.midiworkshop.api.sysex.device.memory.map.MemoryMap;
import com.hypercube.workshop.midiworkshop.api.sysex.device.memory.primitives.MemoryInt28;
import com.hypercube.workshop.midiworkshop.api.sysex.library.MidiDeviceLibrary;
import com.hypercube.workshop.midiworkshop.api.sysex.library.device.MidiDeviceBank;
import com.hypercube.workshop.midiworkshop.api.sysex.library.device.MidiDeviceDefinition;
import com.hypercube.workshop.midiworkshop.api.sysex.library.device.MidiDeviceMode;
import com.hypercube.workshop.midiworkshop.api.sysex.library.device.MidiDevicePreset;
import com.hypercube.workshop.midiworkshop.api.sysex.manufacturer.Manufacturer;
import com.hypercube.workshop.midiworkshop.api.sysex.parser.SysExParser;
import com.hypercube.workshop.midiworkshop.api.sysex.yaml.mixin.MidiDeviceBankMixin;
import com.hypercube.workshop.midiworkshop.api.sysex.yaml.mixin.MidiDeviceDefinitionMixin;
import com.hypercube.workshop.midiworkshop.api.sysex.yaml.mixin.MidiDeviceModeMixin;
import com.hypercube.workshop.midiworkshop.api.sysex.yaml.serializer.MidiDevicePresetSerializer;
import com.hypercube.workshop.midiworkshop.monitor.MidiMonitor;
import com.hypercube.workshop.midiworkshop.monitor.MidiMonitorEventListener;
import com.hypercube.workshop.midiworkshop.sysex.samplers.SampleDumpStandardExample;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.shell.core.command.annotation.Command;
import org.springframework.shell.core.command.annotation.CommandGroup;
import org.springframework.shell.core.command.annotation.Option;
import org.springframework.stereotype.Component;

import javax.sound.midi.MidiEvent;
import javax.sound.midi.MidiUnavailableException;
import javax.sound.midi.SysexMessage;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.PrintWriter;
import java.nio.file.Files;
import java.nio.file.StandardOpenOption;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.BrokenBarrierException;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static com.hypercube.workshop.midiworkshop.api.sysex.util.SysExConstants.SYSEX_GENERAL_INFORMATION;
import static com.hypercube.workshop.midiworkshop.api.sysex.util.SysExConstants.SYSEX_IDENTITY_RESPONSE;

@Component
@CommandGroup(name = "SysEx CLI")
@Slf4j
@RequiredArgsConstructor
public class SysExCLI {
    private final SysExParser sysExParser;
    private final MidiMonitor midiMonitor;
    private final MidiPresetCrawler midiPresetCrawler;
    private final MidiDeviceLibrary library;
    private final MidiPortsManager midiPortsManager;
    private final SampleDumpStandardExample sampleDumpStandardExample;
    private final CyclicBarrier listenerThreadReady = new CyclicBarrier(2);
    private final Semaphore sysExReceived = new Semaphore(0);

    @Command(name = "parse", description = "parse SysEx file and dump the device memory to disk")
    public void parse(@Option(shortName = 'i', description = "*.syx file") File input, @Option(shortName = 'o', description = "Memory Dump in TXT format") File output) {
        Device d = sysExParser.parse(input);
        if (d != null) {
            DeviceMemoryDumper dumper = new DeviceMemoryDumper(d.getMemory());
            dumper.dumpMemoryMap(new File("target/memorymap.txt"));
            dumper.dumpMemory(output);
        }
    }


    @Command(name = "query-identity", description = "read device identity")
    public void queryIdentity(
            @Option(shortName = 'i', description = "Input MIDI Port") String inputDevice,
            @Option(shortName = 'o', description = "Output MIDI Port") String outputDevice,
            @Option(shortName = 'f') File output) throws IOException, MidiUnavailableException, InterruptedException {
        MidiPortsManager m = new MidiPortsManager();
        m.collectHardwareDevices();
        m.listPorts();
        try (var out = m.openOutput(outputDevice)) {
            try (var in = m.openInput(inputDevice)) {
                AtomicInteger total = new AtomicInteger();
                MidiMonitorEventListener listener = (device, evt) -> onMidiEvent(device, evt, output, total);
                Thread listenerThread = initListener(in, listener);
                Device.sendIdentityRequest(out, 0);
                int nbSysExReceived = 0;
                while (waitSysExReceived()) {
                    nbSysExReceived++;
                    log.info(nbSysExReceived + " SysEx received");
                }
                if (nbSysExReceived == 0) {
                    throw new MidiError("No SysEx received, your device does not recognize Identity Request");
                }
                midiMonitor.close();
                listenerThread.join();
            }
        }
    }

    @Command(name = "read-memory", description = "read device memory")
    public void readMemory(@Option(shortName = 'm', description = "Device Model (any manufacturer)") String modelName,
                           @Option(shortName = 'r', defaultValue = "", description = "Memory space name (optional when the mmap has only Default)") String memorySpaceName,
                           @Option(shortName = 'i', description = "Input MIDI Port") String inputDevice,
                           @Option(shortName = 'o', description = "Output MIDI Port") String outputDevice,
                           @Option(shortName = 'a', description = "Packed address of a parameter (2 to 4 MIDI bytes, e.g. 0128 or 400000)") String address,
                           @Option(shortName = 's', description = "Parameter size in bytes") int size) throws IOException, MidiUnavailableException {
        MidiPortsManager m = new MidiPortsManager();
        m.collectHardwareDevices();
        m.listPorts();

        var device = Manufacturer.searchDevice(modelName);
        device.loadMemoryMap();
        MemorySpace memorySpace = device.getMemory()
                .resolveMemorySpace(memorySpaceName);
        MemorySpaceAddressing addressing = MemorySpace.DEFAULT_NAME.equals(memorySpace.getName())
                ? MemorySpaceAddressing.BYTE
                : device.getMemorySpaceAddressing(memorySpace.getName());
        System.setProperty(Devices.SYSTEM_PROPERTY_FORCE_DEVICE, modelName);
        try (var out = m.openOutput(outputDevice)) {
            try (var in = m.openInput(inputDevice)) {
                MemoryInt28 paramAddress = MemoryInt28.from(address, true);
                MemoryInt28 paramSize = MemoryInt28.from(size, paramAddress.byteCount());
                log.info("Query device in memory space {} at address {} with size {}", memorySpace.getName(), paramAddress, paramSize);
                if (addressing == MemorySpaceAddressing.BYTE) {
                    int[] bytes = device.readMemory(in, out, memorySpace.getName(), paramAddress, paramSize);
                    log.info("Value at {} is {}", paramAddress, formatBytes(bytes));
                } else {
                    int value = device.requestPresetMemory(in, out, memorySpace.getName(), paramAddress);
                    log.info("Value at {} is {}", paramAddress, value);
                }
            }
        }
    }

    private String formatBytes(int[] bytes) {
        String[] hex = new String[bytes.length];
        for (int i = 0; i < bytes.length; i++) {
            hex[i] = "%02X".formatted(bytes[i]);
        }
        return String.join(" ", hex);
    }

    @Command(name = "dump-memory", description = "Use the device memory map to query data and save everything to disk as SysEx file")
    public void dumpMemory(@Option(shortName = 'm', description = "Device Model (any manufacturer)") String modelName,
                           @Option(shortName = 'r', defaultValue = "", description = "Memory space name (optional when the mmap has only Default)") String memorySpaceName,
                           @Option(shortName = 'z', defaultValue = "", description = "Comma separated zone names to dump (all zones when empty)") String zoneNames,
                           @Option(shortName = 'i', defaultValue = "") String inputDevice,
                           @Option(shortName = 'o') String outputDevice,
                           @Option(shortName = 'f') File output) throws InterruptedException, IOException {
        if (output.exists()) {
            Files.delete(output.toPath());
        }
        File outputParent = output.getAbsoluteFile()
                .getParentFile();
        if (outputParent != null && !outputParent.exists() && !outputParent.mkdirs()) {
            throw new MidiError("Unable to create " + outputParent.getAbsolutePath());
        }
        MidiPortsManager m = new MidiPortsManager();
        m.collectHardwareDevices();
        m.listPorts();

        try (var out = m.openOutput(outputDevice)) {
            try (var in = inputDevice.isEmpty() ? m.openInputs(m.getInputs()) : m.openInput(inputDevice)) {
                var model = Manufacturer.searchDevice(modelName);
                model.loadMemoryMap();
                System.setProperty(Devices.SYSTEM_PROPERTY_FORCE_DEVICE, modelName);
                MemorySpace memorySpace = model.getMemory()
                        .resolveMemorySpace(memorySpaceName);
                MemorySpaceAddressing addressing = MemorySpace.DEFAULT_NAME.equals(memorySpace.getName())
                        ? MemorySpaceAddressing.BYTE
                        : model.getMemorySpaceAddressing(memorySpace.getName());
                List<MemoryMap> zones = selectZones(memorySpace, zoneNames);
                DeviceMemoryDumper dumper = new DeviceMemoryDumper(model.getMemory());
                AtomicInteger total = new AtomicInteger();
                MidiMonitorEventListener listener = (device, evt) -> onMidiEvent(device, evt, output, total);

                sysExReceived.drainPermits();
                Thread listenerThread = initListener(in, listener);
                if (addressing == MemorySpaceAddressing.PRESET) {
                    dumpPresetMemorySpace(model, memorySpace, out);
                } else if (MemorySpace.DEFAULT_NAME.equals(memorySpace.getName()) && (zoneNames == null || zoneNames.isBlank())) {
                    receiveNonBulkMemory(dumper, model, out);
                    receiveBulkMemory(model, out);
                } else {
                    dumpByteMemorySpace(model, memorySpace, zones, out);
                }
                dumper.dumpMemoryMap(new File("target/map.dat"));
                dumper.dumpMemory(new File("target/mem.dat"));
                midiMonitor.close();
                listenerThread.join();
            }
        }
    }

    private List<MemoryMap> selectZones(MemorySpace memorySpace, String zoneNames) {
        if (zoneNames == null || zoneNames.isBlank()) {
            return memorySpace.getMemoryMaps();
        }
        List<MemoryMap> zones = Arrays.stream(zoneNames.split(","))
                .map(String::trim)
                .filter(name -> !name.isEmpty())
                .map(memorySpace::getMemoryMap)
                .toList();
        if (zones.isEmpty()) {
            throw new MidiError("No zone selected");
        }
        return zones;
    }

    private void dumpByteMemorySpace(Device device, MemorySpace memorySpace, List<MemoryMap> zones, MidiOutPort out) {
        int maxBlockSize = device.getMaxBlockSize(memorySpace.getName());
        for (MemoryMap zone : zones) {
            if (zone.isMonolithic()) {
                dumpMonolithicZone(device, memorySpace, zone, out);
                continue;
            }
            int total = zone.getEffectiveSize()
                    .value();
            int offset = 0;
            while (offset < total) {
                int blockSize = Math.min(maxBlockSize, total - offset);
                MemoryInt28 baseAddress = zone.getBaseAddress();
                MemoryInt28 address = MemoryInt28.from(baseAddress.value() + offset, baseAddress.byteCount());
                MemoryInt28 size = MemoryInt28.from(blockSize, baseAddress.byteCount());
                log.info("Dump {} zone {} {}/{} at {}", memorySpace.getName(), zone.getName(), offset, total, address);
                device.requestMemorySpace(out, memorySpace.getName(), address, size);
                if (!waitSysExReceived(2_000)) {
                    throw new MidiError("Timeout waiting SysEx for memory space %s zone %s at %s"
                            .formatted(memorySpace.getName(), zone.getName(), address));
                }
                offset += blockSize;
            }
        }
    }

    /**
     * Dump a zone the device only answers as a single block.
     *
     * <p>The answer arrives as an unknown number of MIDI frames, so the wait
     * stops on silence, not on a frame count.
     */
    private void dumpMonolithicZone(Device device, MemorySpace memorySpace, MemoryMap zone, MidiOutPort out) {
        log.info("Dump {} monolithic zone {} at {} with size {}", memorySpace.getName(), zone.getName(),
                zone.getBaseAddress(), zone.getEffectiveSize());
        device.requestMemorySpace(out, memorySpace.getName(), zone.getBaseAddress(), zone.getEffectiveSize());
        int frames = receiveUntilIdle(2_000);
        if (frames == 0) {
            throw new MidiError("Timeout waiting SysEx for monolithic zone %s in memory space %s"
                    .formatted(zone.getName(), memorySpace.getName()));
        }
        log.info("Received {} SysEx frame(s) for zone {}", frames, zone.getName());
    }

    /**
     * @return the number of frames received before the device went quiet
     */
    private int receiveUntilIdle(long firstTimeoutMs) {
        int frames = 0;
        if (!waitSysExReceived(firstTimeoutMs)) {
            return 0;
        }
        frames++;
        while (waitSysExReceived()) {
            frames++;
        }
        return frames;
    }

    /**
     * Dump a preset-addressed memory space. The device has no command for a
     * whole-space dump, so every stored preset is requested in turn.
     */
    private void dumpPresetMemorySpace(Device device, MemorySpace memorySpace, MidiOutPort out) {
        int presetCount = device.getPresetCount(memorySpace.getName());
        for (int presetNumber = 1; presetNumber <= presetCount; presetNumber++) {
            log.info("Dump {} preset {}/{}", memorySpace.getName(), presetNumber, presetCount);
            device.requestPreset(out, memorySpace.getName(), presetNumber);
            if (!waitSysExReceived(2_000)) {
                throw new MidiError("Timeout waiting SysEx for memory space %s preset %d"
                        .formatted(memorySpace.getName(), presetNumber));
            }
        }
    }

    @Command(name = "dump-presets", description = "Use the device library to dump all presets names of a synth")
    public void dumpPresets(@Option(shortName = 'd', description = "Device Name") String deviceName) throws InterruptedException, IOException {
        library.load(ConfigHelper.getApplicationFolder(this.getClass()));
        midiPortsManager.collectHardwareDevices();
        SimpleModule module = new SimpleModule();
        module.addSerializer(MidiDevicePreset.class, new MidiDevicePresetSerializer());
        var mapper = YAMLMapper.builder()
                .enable(SerializationFeature.ORDER_MAP_ENTRIES_BY_KEYS)
                .addMixIn(MidiDeviceBank.class, MidiDeviceBankMixin.class)
                .addMixIn(MidiDeviceDefinition.class, MidiDeviceDefinitionMixin.class)
                .addMixIn(MidiDeviceMode.class, MidiDeviceModeMixin.class)
                .addModule(module)
                .disable(MapperFeature.DETECT_PARAMETER_NAMES)
                .build();
        try (PrintWriter out = new PrintWriter(new FileOutputStream("%s-presets.yml".formatted(deviceName)))) {
            MidiDeviceDefinition devicePresets = new MidiDeviceDefinition();
            midiPresetCrawler.crawlAllPatches(CrawlingDomain.everything(deviceName), (device, midiPreset, currentCount, totalCount) -> {
                devicePresets.setDeviceName(device.getDeviceName());
                devicePresets.setBrand(device.getBrand());
                String modeName = midiPreset.getId()
                        .deviceMode();
                String bankName = midiPreset.getId()
                        .bankName();
                MidiDeviceMode mode = devicePresets.getDeviceModes()
                        .get(modeName);
                if (mode == null) {
                    mode = new MidiDeviceMode();
                    mode.setName(modeName);
                    devicePresets.getDeviceModes()
                            .put(modeName, mode);
                }
                MidiDeviceBank bank = mode.getBank(bankName)
                        .orElse(null);
                if (bank == null) {
                    bank = new MidiDeviceBank();
                    bank.setName(bankName);
                    bank.setPresetFormat(device.getPresetFormat());
                    mode.getBanks()
                            .put(bankName, bank);
                }
                String command = midiPreset.getCommand();
                List<String> drumMap = midiPreset.getDrumKitNotes()
                        .stream()
                        .map(drumKitNote -> "%02X | %s".formatted(drumKitNote.note(), drumKitNote.title()))
                        .toList();
                MidiDevicePreset midiDevicePreset = new MidiDevicePreset(null, midiPreset.getId()
                        .name(), command, midiPreset.getId()
                        .category(), "", drumMap);
                bank.getPresets()
                        .add(midiDevicePreset);
            }, null);
            mapper.writeValue(out, devicePresets);
        }
    }

    @Command(name = "sds-request", description = "Request a sample via Sample Dump Standard")
    public void sdsRequest(@Option(shortName = 'd', description = "Device Name") String deviceName,
                           @Option(shortName = 's', description = "Sample ID") int sampleId,
                           @Option(shortName = 'f', description = "Output PCM file") String filename
    ) {
        sampleDumpStandardExample.request(deviceName, sampleId, filename);
    }

    private void receiveBulkMemory(Device model, MidiOutPort out) {
        model.getMemory()
                .getMemorySpaces()
                .forEach(memorySpace -> memorySpace.getMemoryMaps()
                        .stream()
                        .filter(MemoryMap::isMonolithic)
                        .forEach(zone -> dumpMonolithicZone(model, memorySpace, zone, out)));
    }

    private void receiveNonBulkMemory(DeviceMemoryDumper dumper, Device model, MidiOutPort out) {
        dumper.visitMemory(new DeviceMemoryVisitor() {
            private boolean monolithicZone;

            @Override
            public void onNewTopLevelMemoryMap(MemoryMap memoryMap) {
                monolithicZone = memoryMap.isMonolithic();
            }

            @Override
            public void onNewEntry(String path, MemoryField field, MemoryInt28 addr) {
                // A monolithic zone is requested once, not field by field.
                if (!monolithicZone && !field.isArray()) {
                    log.info("Visit {}, {} {} {} {}", path, field.getParent()
                            .getName(), addr.toString(), field.getName(), field.getSize()
                            .toString());
                    var size = field.getSize();
                    model.requestData(out, addr, size);
                    waitSysExReceived();
                }
            }
        });
    }

    private Thread initListener(MidiInPort inputDevice, MidiMonitorEventListener listener) throws InterruptedException {
        Thread listenerThread = new Thread(() -> {
            try {
                listenerThreadReady.await();
            } catch (Exception e) {
                throw new MidiError(e);
            }
            // The input port reassembles SysEx split by the OS driver buffer,
            // so the whole frame reaches onMidiEvent in one piece.
            inputDevice.addListener(listener::onEvent);
        });
        listenerThread.start();
        waitListenerThread();
        Thread.sleep(1000);
        return listenerThread;
    }

    private boolean waitSysExReceived() {
        return waitSysExReceived(500);
    }

    private boolean waitSysExReceived(long timeoutMs) {
        try {
            return sysExReceived.tryAcquire(timeoutMs, TimeUnit.MILLISECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new MidiError(e);
        }
    }

    private void waitListenerThread() throws InterruptedException {
        try {
            listenerThreadReady.await();
        } catch (BrokenBarrierException e) {
            throw new MidiError(e);
        }
    }

    private void onMidiEvent(MidiInPort midiInPort, MidiEvent evt, File output, AtomicInteger total) {
        if (evt.getMessage()
                .getStatus() == SysexMessage.SYSTEM_EXCLUSIVE) {
            try {
                log.info("Receive SYSEX from midiInPort {}", midiInPort.getName());
                byte[] data = evt.getMessage()
                        .getMessage();
                if (data[3] == SYSEX_GENERAL_INFORMATION && data[4] == SYSEX_IDENTITY_RESPONSE) {
                    int manufacturerID = data[5];
                    if (manufacturerID == 0) {
                        manufacturerID = ((0xFF & data[6]) << 8) + (0xFF & data[7]);
                    }
                    String name = Manufacturer.search(manufacturerID)
                            .map(Manufacturer::getTitle)
                            .orElse("");
                    log.info("Manufacturer ID: 0x%04X %s".formatted(manufacturerID, name));
                }
                total.addAndGet(data.length);
                Files.write(output.toPath(), data, StandardOpenOption.APPEND, StandardOpenOption.CREATE);
                log.info("Current Size: %d , received %d bytes".formatted(total.get(), data.length));
                try {
                    sysExParser.parse(data);
                } catch (RuntimeException e) {
                    // Keep the raw frame on disk even if the layout cannot
                    // parse it (identity reply, unrelated device, ...).
                    log.warn("Unable to parse SysEx: {}", e.getMessage());
                }
                sysExReceived.release();
            } catch (IOException e) {
                throw new MidiError("Unable to write to " + output.getAbsolutePath(), e);
            }
        }
    }
}
