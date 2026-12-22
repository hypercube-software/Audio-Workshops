package com.hypercube.mpm.app;

import com.hypercube.mpm.model.Patch;
import com.hypercube.workshop.midiworkshop.api.ports.local.out.MidiOutPort;
import com.hypercube.workshop.midiworkshop.api.presets.MidiBankFormat;
import com.hypercube.workshop.midiworkshop.api.presets.MidiPreset;
import com.hypercube.workshop.midiworkshop.api.sysex.library.device.MidiDeviceBank;
import com.hypercube.workshop.midiworkshop.api.sysex.library.device.MidiDeviceDefinition;
import com.hypercube.workshop.midiworkshop.api.sysex.library.device.MidiDeviceMode;
import com.hypercube.workshop.midiworkshop.api.sysex.library.io.MidiDeviceRequester;
import com.hypercube.workshop.midiworkshop.api.sysex.macro.CommandCall;
import com.hypercube.workshop.midiworkshop.api.sysex.macro.CommandMacro;
import com.hypercube.workshop.midiworkshop.api.thread.CancelNotifier;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;

import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class MidiDeviceSyncServiceTest {
    private MidiDeviceRequester requester;
    private MidiOutPort port;
    private MidiDeviceDefinition device;
    private MidiDeviceSyncService service;

    @BeforeEach
    void setUp() {
        requester = mock(MidiDeviceRequester.class);
        port = mock(MidiOutPort.class);
        when(port.isOpen()).thenReturn(true);
        when(port.getName()).thenReturn("out");
        service = new MidiDeviceSyncService(requester);
        device = forgeDevice();
    }

    @AfterEach
    void tearDown() {
        service.shutdown();
    }

    @Test
    void sameModeSendsPatchWithoutReloadingMode() throws Exception {
        service.selectPatch(device, patch("A", "05"), port)
                .get(2, TimeUnit.SECONDS);
        service.selectPatch(device, patch("A", "06"), port)
                .get(2, TimeUnit.SECONDS);

        verify(requester, times(1)).updateDevice(eq(device), isNull(), eq(port), anyList());
        verify(port, times(1)).sleep(25L);
        verify(port, times(2)).sendPresetChange(any(MidiPreset.class));
        InOrder order = inOrder(requester, port);
        order.verify(requester).updateDevice(eq(device), isNull(), eq(port), anyList());
        order.verify(port).sleep(25L);
        order.verify(port).sendPresetChange(any(MidiPreset.class));
    }

    @Test
    void differentModeSendsModeThenWaitThenPatch() throws Exception {
        service.selectPatch(device, patch("A", "05"), port)
                .get(2, TimeUnit.SECONDS);
        service.selectPatch(device, patch("B", "09"), port)
                .get(2, TimeUnit.SECONDS);

        verify(requester, times(2)).updateDevice(eq(device), isNull(), eq(port), anyList());
        verify(port, times(2)).sleep(25L);
        verify(port, times(2)).sendPresetChange(any(MidiPreset.class));
        InOrder order = inOrder(requester, port);
        order.verify(requester).updateDevice(eq(device), isNull(), eq(port), anyList());
        order.verify(port).sleep(25L);
        order.verify(port).sendPresetChange(any(MidiPreset.class));
        order.verify(requester).updateDevice(eq(device), isNull(), eq(port), anyList());
        order.verify(port).sleep(25L);
        order.verify(port).sendPresetChange(any(MidiPreset.class));
    }

    @Test
    void lastSelectionWinsWhileModeLoadIsInProgress() throws Exception {
        CountDownLatch firstSleepStarted = new CountDownLatch(1);
        AtomicInteger sleepCalls = new AtomicInteger();
        doAnswer(invocation -> {
            if (sleepCalls.incrementAndGet() == 1) {
                firstSleepStarted.countDown();
                try {
                    Thread.sleep(5_000);
                } catch (InterruptedException e) {
                    throw new RuntimeException(e);
                }
            }
            return null;
        }).when(port)
                .sleep(anyLong());

        service.selectPatch(device, patch("A", "05"), port);
        assertTrue(firstSleepStarted.await(2, TimeUnit.SECONDS), "first mode load wait did not start");
        service.selectPatch(device, patch("B", "09"), port)
                .get(2, TimeUnit.SECONDS);

        verify(requester, times(2)).updateDevice(eq(device), isNull(), eq(port), anyList());
        ArgumentCaptor<MidiPreset> presetCaptor = ArgumentCaptor.forClass(MidiPreset.class);
        verify(port, times(1)).sendPresetChange(presetCaptor.capture());
        assertEquals("B", presetCaptor.getValue()
                .getId()
                .deviceMode());
    }

    @Test
    void selectionInSameModeDuringModeLoadStillWaitsAndDoesNotUseStaleMode() throws Exception {
        CountDownLatch firstSleepStarted = new CountDownLatch(1);
        AtomicInteger sleepCalls = new AtomicInteger();
        doAnswer(invocation -> {
            if (sleepCalls.incrementAndGet() == 1) {
                firstSleepStarted.countDown();
                try {
                    Thread.sleep(5_000);
                } catch (InterruptedException e) {
                    throw new RuntimeException(e);
                }
            }
            return null;
        }).when(port)
                .sleep(anyLong());

        service.selectPatch(device, patch("A", "05"), port);
        assertTrue(firstSleepStarted.await(2, TimeUnit.SECONDS), "first mode load wait did not start");
        service.selectPatch(device, patch("A", "06"), port)
                .get(2, TimeUnit.SECONDS);

        verify(requester, times(2)).updateDevice(eq(device), isNull(), eq(port), anyList());
        verify(port, times(2)).sleep(25L);
        ArgumentCaptor<MidiPreset> presetCaptor = ArgumentCaptor.forClass(MidiPreset.class);
        verify(port, times(1)).sendPresetChange(presetCaptor.capture());
        assertEquals("A", presetCaptor.getValue()
                .getId()
                .deviceMode());
        assertEquals(6, ((javax.sound.midi.ShortMessage) presetCaptor.getValue()
                .getCommands()
                .getFirst()).getData1());
    }

    @Test
    void patchProgramChangeUsesSelectedMidiChannel() throws Exception {
        Patch patchOnChannel2 = new Patch(null, "TestSynth", "A", "Bank", "PatchOnChannel2", "Category", "05", null, 1, 0);
        service.selectPatch(device, patchOnChannel2, port)
                .get(2, TimeUnit.SECONDS);

        ArgumentCaptor<MidiPreset> presetCaptor = ArgumentCaptor.forClass(MidiPreset.class);
        verify(port).sendPresetChange(presetCaptor.capture());
        javax.sound.midi.ShortMessage programChange = (javax.sound.midi.ShortMessage) presetCaptor.getValue()
                .getCommands()
                .getLast();
        assertEquals(1, programChange.getChannel());
        assertEquals(5, programChange.getData1());
    }

    @Test
    void subBankPatchUsesChannelSpecificBanks() throws Exception {
        // Performance mode on channel 4 uses the banks of its sub-bank mode (e.g. CS2x Performance -> XG)
        Patch patchOnChannel4 = new Patch(null, "TestSynth", "Performance", "XGBank", "XGPatch", "Category", "05", null, 4, 0);
        service.selectPatch(device, patchOnChannel4, port)
                .get(2, TimeUnit.SECONDS);

        ArgumentCaptor<MidiPreset> presetCaptor = ArgumentCaptor.forClass(MidiPreset.class);
        verify(port).sendPresetChange(presetCaptor.capture());
        javax.sound.midi.ShortMessage programChange = (javax.sound.midi.ShortMessage) presetCaptor.getValue()
                .getCommands()
                .getLast();
        assertEquals(4, programChange.getChannel());
        assertEquals(5, programChange.getData1());
    }

    @Test
    void sendsPreAndPostPresetChangeHooksAroundPatch() throws Exception {
        MidiDeviceMode mode = device.getDeviceModes()
                .get("A");
        mode.setPrePresetChange("PrePresetHook()");
        mode.setPostPresetChange("PostPresetHook()");
        service.selectPatch(device, patch("A", "05"), port)
                .get(2, TimeUnit.SECONDS);
        clearInvocations(requester, port);

        service.selectPatch(device, patch("A", "06"), port)
                .get(2, TimeUnit.SECONDS);

        ArgumentCaptor<List<CommandCall>> hookCaptor = ArgumentCaptor.forClass(List.class);
        InOrder order = inOrder(requester, port);
        order.verify(requester).updateDevice(eq(device), isNull(), eq(port), hookCaptor.capture());
        order.verify(port).sendPresetChange(any(MidiPreset.class));
        order.verify(requester).updateDevice(eq(device), isNull(), eq(port), hookCaptor.capture());
        List<List<CommandCall>> hooks = hookCaptor.getAllValues();
        assertEquals("PrePresetHook", hooks.get(0)
                .getFirst()
                .name());
        assertEquals("PostPresetHook", hooks.get(1)
                .getFirst()
                .name());
    }

    @Test
    void bankPresetChangeHooksOverrideModeHooks() throws Exception {
        MidiDeviceMode mode = device.getDeviceModes()
                .get("A");
        mode.setPrePresetChange("PrePresetHook()");
        MidiDeviceBank bank = mode.getBank("Bank")
                .orElseThrow();
        bank.setPrePresetChange("BankPrePresetHook()");
        service.selectPatch(device, patch("A", "05"), port)
                .get(2, TimeUnit.SECONDS);
        clearInvocations(requester, port);

        service.selectPatch(device, patch("A", "06"), port)
                .get(2, TimeUnit.SECONDS);

        ArgumentCaptor<List<CommandCall>> hookCaptor = ArgumentCaptor.forClass(List.class);
        verify(requester).updateDevice(eq(device), isNull(), eq(port), hookCaptor.capture());
        assertEquals("BankPrePresetHook", hookCaptor.getValue()
                .getFirst()
                .name());
    }

    @Test
    void recallSkipsModeChangeForConsecutivePatchesInSameMode() throws Exception {
        List<MidiDeviceSyncService.PatchTarget> targets = List.of(
                new MidiDeviceSyncService.PatchTarget(device, patch("A", "05"), port),
                new MidiDeviceSyncService.PatchTarget(device, patch("A", "06"), port),
                new MidiDeviceSyncService.PatchTarget(device, patch("B", "09"), port));
        AtomicInteger beforeCalls = new AtomicInteger();

        service.recallPatches(targets, target -> beforeCalls.incrementAndGet(), null)
                .get(2, TimeUnit.SECONDS);

        assertEquals(3, beforeCalls.get());
        verify(requester, times(2)).updateDevice(eq(device), isNull(), eq(port), anyList());
        verify(port, times(2)).sleep(25L);
        verify(port, times(3)).sendPresetChange(any(MidiPreset.class));
    }

    @Test
    void recallCancellationStopsBeforeNextPatch() throws Exception {
        List<MidiDeviceSyncService.PatchTarget> targets = List.of(
                new MidiDeviceSyncService.PatchTarget(device, patch("A", "05"), port),
                new MidiDeviceSyncService.PatchTarget(device, patch("A", "06"), port));
        CancelNotifier cancelNotifier = new CancelNotifier();
        AtomicInteger beforeCalls = new AtomicInteger();

        service.recallPatches(targets, target -> {
                    if (beforeCalls.incrementAndGet() == 2) {
                        cancelNotifier.cancel();
                    }
                }, cancelNotifier)
                .get(2, TimeUnit.SECONDS);

        verify(port, times(1)).sendPresetChange(any(MidiPreset.class));
    }

    private MidiDeviceDefinition forgeDevice() {
        MidiDeviceDefinition definition = new MidiDeviceDefinition();
        definition.setDeviceName("TestSynth");
        definition.setDefinitionFile(new File("test-device.yml"));
        definition.setPresetFormat(MidiBankFormat.NO_BANK_PRG);
        definition.setModeLoadTimeMs(25);
        List<CommandMacro> macros = new ArrayList<>();
        macros.add(CommandMacro.parse(definition.getDefinitionFile(), "SwitchA() : C0 01"));
        macros.add(CommandMacro.parse(definition.getDefinitionFile(), "SwitchB() : C0 02"));
        macros.add(CommandMacro.parse(definition.getDefinitionFile(), "PrePresetHook() : C0 03"));
        macros.add(CommandMacro.parse(definition.getDefinitionFile(), "PostPresetHook() : C0 04"));
        macros.add(CommandMacro.parse(definition.getDefinitionFile(), "BankPrePresetHook() : C0 05"));
        definition.setMacros(macros);
        Map<String, MidiDeviceMode> modes = new HashMap<>();
        modes.put("A", forgeMode("A", "SwitchA()"));
        modes.put("B", forgeMode("B", "SwitchB()"));
        MidiDeviceMode xgMode = forgeMode("XG", "SwitchB()");
        xgMode.getBanks()
                .put("XGBank", forgeBank("XGBank"));
        MidiDeviceMode performanceMode = forgeMode("Performance", "SwitchA()");
        performanceMode.setMidiChannels("0");
        com.hypercube.workshop.midiworkshop.api.sysex.library.device.MidiDeviceSubBanks subBanks =
                new com.hypercube.workshop.midiworkshop.api.sysex.library.device.MidiDeviceSubBanks();
        subBanks.setMidiChannels("4-15");
        subBanks.setFromMode("XG");
        subBanks.setMode(xgMode);
        performanceMode.setSubBanks(subBanks);
        modes.put("XG", xgMode);
        modes.put("Performance", performanceMode);
        definition.setDeviceModes(modes);
        return definition;
    }

    private MidiDeviceBank forgeBank(String name) {
        MidiDeviceBank bank = new MidiDeviceBank();
        bank.setName(name);
        bank.setChannel(1);
        bank.setPresetFormat(MidiBankFormat.NO_BANK_PRG);
        return bank;
    }

    private MidiDeviceMode forgeMode(String name, String command) {
        MidiDeviceMode mode = new MidiDeviceMode();
        mode.setName(name);
        mode.setCommand(command);
        mode.setMidiChannels("0-15");
        MidiDeviceBank bank = new MidiDeviceBank();
        bank.setName("Bank");
        bank.setChannel(1);
        bank.setPresetFormat(MidiBankFormat.NO_BANK_PRG);
        mode.setBanks(new HashMap<>(Map.of("Bank", bank)));
        return mode;
    }

    private Patch patch(String mode, String program) {
        return new Patch(null, "TestSynth", mode, "Bank", "Patch" + program, "Category", program, null, 0, 0);
    }
}
