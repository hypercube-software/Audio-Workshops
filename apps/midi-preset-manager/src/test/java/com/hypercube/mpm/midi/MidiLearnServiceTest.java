package com.hypercube.mpm.midi;

import com.hypercube.mpm.config.ConfigurationService;
import com.hypercube.mpm.config.ProjectConfiguration;
import com.hypercube.workshop.midiworkshop.api.CustomMidiEvent;
import com.hypercube.workshop.midiworkshop.api.MidiPortsManager;
import com.hypercube.workshop.midiworkshop.api.listener.MidiListener;
import com.hypercube.workshop.midiworkshop.api.ports.local.in.MidiInPort;
import com.hypercube.workshop.midiworkshop.api.sysex.library.MidiDeviceLibrary;
import com.hypercube.workshop.midiworkshop.api.sysex.library.device.ControllerValueType;
import com.hypercube.workshop.midiworkshop.api.sysex.library.device.MidiDeviceController;
import com.hypercube.workshop.midiworkshop.api.sysex.library.device.MidiDeviceDefinition;
import org.junit.jupiter.api.Test;

import javax.sound.midi.ShortMessage;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class MidiLearnServiceTest {
    @Test
    void listensOnlySelectedInputsAndSelectedTargetAndReleasesPortsOnStop() {
        Fixture fixture = fixture(true);
        List<MidiLearnService.LearnedController> events = new ArrayList<>();

        List<String> warnings = fixture.service.start(events::add);

        assertTrue(warnings.isEmpty());
        assertTrue(fixture.service.isRunning());
        assertEquals(1, fixture.ports.get("In Main").openCalls);
        assertEquals(1, fixture.ports.get("In Micron").openCalls);
        assertEquals(0, fixture.ports.get("DAW In").openCalls);

        fixture.emit("In Main", 20, 100);
        assertEquals(1, events.size());
        assertEquals(MidiLearnService.Role.SOURCE, events.get(0)
                .role());
        assertEquals("Summit", events.get(0)
                .deviceName());
        assertEquals("Cutoff", events.get(0)
                .controller()
                .getName());

        events.clear();
        fixture.emit("DAW In", 1, 64);
        assertTrue(events.isEmpty());

        events.clear();
        fixture.emit("In Micron", 21, 12);
        awaitEvents(events, 1);
        assertEquals(1, events.size());
        assertEquals(MidiLearnService.Role.TARGET, events.get(0)
                .role());
        assertEquals("Micron", events.get(0)
                .deviceName());
        assertEquals("CC 0x15", events.get(0)
                .controller()
                .getName());
        assertFalse(events.get(0)
                .rawPort());

        fixture.service.stop();

        assertFalse(fixture.service.isRunning());
        assertEquals(1, fixture.ports.get("In Main").closeCalls);
        assertEquals(1, fixture.ports.get("In Micron").closeCalls);
        assertEquals(0, fixture.ports.get("DAW In").closeCalls);
        fixture.ports.values()
                .forEach(port -> assertTrue(port.listeners.isEmpty()));
        org.mockito.Mockito.verify(fixture.portsManager, org.mockito.Mockito.never())
                .getInput("192.168.1.30:10192:Fantom-XR");
    }

    @Test
    void dawMatrixListensOnlyDawPortAndSelectedTarget() {
        Fixture fixture = fixture(true);
        List<MidiLearnService.LearnedController> events = new ArrayList<>();

        List<String> warnings = fixture.service.start(events::add, ModulationMatrixKind.DAW);

        assertTrue(warnings.isEmpty());
        assertEquals(0, fixture.ports.get("In Main").openCalls);
        assertEquals(1, fixture.ports.get("In Micron").openCalls);
        assertEquals(1, fixture.ports.get("DAW In").openCalls);

        fixture.emit("DAW In", 1, 64);
        assertEquals(1, events.size());
        assertEquals(MidiLearnService.Role.SOURCE, events.get(0)
                .role());
        assertEquals("DAW", events.get(0)
                .deviceName());
        assertEquals("Modulation", events.get(0)
                .controller()
                .getName());

        events.clear();
        fixture.emit("In Micron", 20, 10);
        awaitEvents(events, 1);
        assertEquals(1, events.size());
        assertEquals(MidiLearnService.Role.TARGET, events.get(0)
                .role());
        assertEquals("Micron", events.get(0)
                .deviceName());

        fixture.service.stop();
        assertEquals(0, fixture.ports.get("In Main").closeCalls);
        assertEquals(1, fixture.ports.get("In Micron").closeCalls);
        assertEquals(1, fixture.ports.get("DAW In").closeCalls);
    }

    @Test
    void aRawInputPortIsLearnedIntoAProposedSourceDevice() {
        Fixture fixture = fixture(false);
        List<MidiLearnService.LearnedController> events = new ArrayList<>();

        fixture.service.start(events::add);
        fixture.emit("Raw In", 21, 80);
        awaitEvents(events, 1);

        assertEquals(1, events.size());
        MidiLearnService.LearnedController event = events.getFirst();
        assertTrue(event.rawPort());
        assertEquals("Raw In", event.deviceName());
        assertEquals("Raw In", event.portName());
        assertEquals(ControllerValueType.CC, event.controller()
                .getType());
        assertEquals(0x15, event.controller()
                .getId());
        fixture.service.stop();
    }

    @Test
    void pairsUndeclaredStandardMsbLsbCcsIntoA14BitController() {
        Fixture fixture = fixture(false);
        List<MidiLearnService.LearnedController> events = new ArrayList<>();

        fixture.service.start(events::add);
        fixture.emit("Raw In", 0x1B, 0x7F);
        assertTrue(events.isEmpty());
        fixture.emit("Raw In", 0x3B, 0x01);

        assertEquals(1, events.size());
        MidiLearnService.LearnedController event = events.getFirst();
        assertEquals(ControllerValueType.CC_MSB_LSB, event.controller()
                .getType());
        assertEquals("1B3B", event.controller()
                .getIdentity());
        assertEquals((0x7F << 7) | 0x01, event.value());
        fixture.service.stop();
    }

    @Test
    void emitsALoneUndeclaredCcWhenNoPairedCcArrives() throws InterruptedException {
        Fixture fixture = fixture(false);
        List<MidiLearnService.LearnedController> events = new ArrayList<>();
        CountDownLatch received = new CountDownLatch(1);

        fixture.service.start(event -> {
            events.add(event);
            received.countDown();
        });
        fixture.emit("Raw In", 0x1B, 64);

        assertTrue(received.await(2, TimeUnit.SECONDS));
        assertEquals(1, events.size());
        assertEquals(ControllerValueType.CC, events.getFirst()
                .controller()
                .getType());
        assertEquals("1B", events.getFirst()
                .controller()
                .getIdentity());
        assertEquals(64, events.getFirst()
                .value());
        fixture.service.stop();
    }

    @Test
    void aKnownCcIsNamedFromTheMidiApiResource() {
        Fixture fixture = fixture(false);
        List<MidiLearnService.LearnedController> events = new ArrayList<>();

        fixture.service.start(events::add);
        fixture.emit("Raw In", 1, 64);
        awaitEvents(events, 1);

        assertEquals(1, events.size());
        assertEquals("Modulation Wheel", events.getFirst()
                .controller()
                .getName());
        assertEquals("01", events.getFirst()
                .controller()
                .getIdentity());
        fixture.service.stop();
    }

    @Test
    void opensAllInputPortsConcurrently() {
        Fixture fixture = fixture(true);
        CountDownLatch bothOpening = new CountDownLatch(2);
        fixture.ports.values()
                .forEach(port -> port.onOpen = () -> {
                    bothOpening.countDown();
                    try {
                        assertTrue(bothOpening.await(2, TimeUnit.SECONDS),
                                "Input ports should be opened concurrently");
                    } catch (InterruptedException e) {
                        Thread.currentThread()
                                .interrupt();
                        throw new RuntimeException(e);
                    }
                });

        List<MidiLearnService.LearnedController> events = new ArrayList<>();
        List<String> warnings = fixture.service.start(events::add);

        assertTrue(warnings.isEmpty());
        assertTrue(fixture.service.isRunning());
        fixture.service.stop();
    }

    private static void awaitEvents(List<MidiLearnService.LearnedController> events, int expected) {
        long deadline = System.currentTimeMillis() + 2000;
        while (events.size() < expected && System.currentTimeMillis() < deadline) {
            try {
                Thread.sleep(10);
            } catch (InterruptedException e) {
                Thread.currentThread()
                        .interrupt();
                return;
            }
        }
    }

    private Fixture fixture(boolean withDevices) {
        ConfigurationService configurationService = mock(ConfigurationService.class);
        ProjectConfiguration cfg = new ProjectConfiguration();
        MidiPortsManager portsManager = mock(MidiPortsManager.class);
        MidiDeviceLibrary library = mock(MidiDeviceLibrary.class);
        Map<String, MidiDeviceDefinition> devices = new HashMap<>();
        MidiDeviceDefinition daw = device("DAW", null, null, controller("Modulation", "01"));
        if (withDevices) {
            MidiDeviceDefinition summit = device("Summit", "In Main", "Out Main", controller("Cutoff", "14"));
            MidiDeviceDefinition micron = device("Micron", "In Micron", "Out Micron", controller("FM 1", "01"));
            micron.setDawMidiDevice("DAW In");
            devices.put("Summit", summit);
            devices.put("Micron", micron);
        }
        MidiDeviceDefinition remote = device("Fantom-XR", "192.168.1.30:10192:Fantom-XR", "192.168.1.30:10192:Fantom-XR",
                controller("Cutoff", "14"));
        devices.put("Fantom-XR", remote);
        devices.put("DAW", daw);
        when(library.getDevices()).thenReturn(devices);
        when(library.getDevice("DAW")).thenReturn(Optional.of(daw));
        when(library.getDevice("Summit")).thenReturn(Optional.ofNullable(devices.get("Summit")));
        when(library.getDevice("Micron")).thenReturn(Optional.ofNullable(devices.get("Micron")));

        List<MidiInPort> inputs = new ArrayList<>();
        Map<String, FakeMidiInPort> ports = new HashMap<>();
        if (withDevices) {
            ports.put("In Main", new FakeMidiInPort("In Main"));
            ports.put("In Micron", new FakeMidiInPort("In Micron"));
            ports.put("DAW In", new FakeMidiInPort("DAW In"));
        } else {
            ports.put("Raw In", new FakeMidiInPort("Raw In"));
        }
        inputs.addAll(ports.values());
        when(portsManager.getInputs()).thenReturn(inputs);
        when(portsManager.getInput(org.mockito.ArgumentMatchers.anyString())).thenAnswer(invocation -> {
            String name = invocation.getArgument(0);
            return Optional.ofNullable(ports.get(name));
        });
        cfg.setMidiPortsManager(portsManager);
        cfg.setMidiDeviceLibrary(library);
        if (withDevices) {
            cfg.setSelectedInputs(List.of("Summit"));
            cfg.setSelectedOutput("Micron");
        } else {
            cfg.setSelectedInputs(List.of("Raw In"));
        }
        when(configurationService.getProjectConfiguration()).thenReturn(cfg);
        return new Fixture(new MidiLearnService(configurationService), ports, portsManager);
    }

    private MidiDeviceDefinition device(String name, String input, String output, MidiDeviceController... controllers) {
        MidiDeviceDefinition device = new MidiDeviceDefinition();
        device.setDeviceName(name);
        device.setInputMidiDevice(input);
        device.setOutputMidiDevice(output);
        device.setControllers(List.of(controllers));
        return device;
    }

    private MidiDeviceController controller(String name, String identity) {
        return new MidiDeviceController(ControllerValueType.CC, name, identity, 0, 127);
    }

    private static final class FakeMidiInPort extends MidiInPort {
        private int openCalls;
        private int closeCalls;
        private Runnable onOpen;
        private final List<MidiListener> listeners = new ArrayList<>();

        private FakeMidiInPort(String name) {
            super(name);
        }

        @Override
        public boolean isOpen() {
            return openCalls > 0;
        }

        @Override
        public int open() {
            openCalls++;
            if (onOpen != null) {
                onOpen.run();
            }
            return openCalls;
        }

        @Override
        public void close() {
            closeCalls++;
        }

        @Override
        public void addListener(MidiListener listener) {
            listeners.add(listener);
        }

        @Override
        public void removeListener(MidiListener listener) {
            listeners.remove(listener);
        }
    }

    private record Fixture(MidiLearnService service, Map<String, FakeMidiInPort> ports, MidiPortsManager portsManager) {
        void emit(String portName, int cc, int value) {
            FakeMidiInPort port = ports.get(portName);
            try {
                var message = new ShortMessage(ShortMessage.CONTROL_CHANGE, 0, cc, value);
                for (MidiListener listener : List.copyOf(port.listeners)) {
                    listener.onEvent(port, new CustomMidiEvent(message));
                }
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        }
    }
}
