package com.hypercube.mpm.midi;

import com.hypercube.workshop.midiworkshop.api.CustomMidiEvent;
import com.hypercube.workshop.midiworkshop.api.midi.bandwidth.MidiBandwidthService;
import com.hypercube.workshop.midiworkshop.api.ports.local.out.MidiOutPort;
import com.hypercube.workshop.midiworkshop.api.sysex.library.device.MidiDeviceDefinition;
import lombok.RequiredArgsConstructor;

import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Sends live MIDI events (controllers and parameter SysEx) to a device, applying the
 * bandwidth declared in its definition. Events that are not controllers or SysEx always pass
 * through unchanged. Dumps and patch transfers do not use this sender.
 * <p>The events forged for one controller value are sent as one batch so a multi-frame SysEx
 * macro is never split by the bandwidth gate.</p>
 */
@RequiredArgsConstructor
public class MidiLiveOutputSender {
    private final MidiBandwidthService bandwidthService;
    private final Set<Object> usedKeys = ConcurrentHashMap.newKeySet();

    public void send(MidiDeviceDefinition outputDevice, MidiOutPort port, CustomMidiEvent event) {
        send(outputDevice, port, List.of(event));
    }

    public void send(MidiDeviceDefinition outputDevice, MidiOutPort port, List<CustomMidiEvent> events) {
        if (events.isEmpty()) {
            return;
        }
        Integer bytesPerSecond = outputDevice == null ? null : outputDevice.getOutputBandWidth();
        if (bytesPerSecond == null || bytesPerSecond <= 0 || events.stream()
                .noneMatch(MidiBandwidthService::isThrottleable)) {
            events.forEach(port::send);
            return;
        }
        Object key = port.getName();
        usedKeys.add(key);
        bandwidthService.getOrCreateGate(key, bytesPerSecond, port::send)
                .sendBatch(events);
    }

    public void release(Object key) {
        if (key != null && usedKeys.remove(key)) {
            bandwidthService.removeGate(key);
        }
    }

    public void releaseAll() {
        usedKeys.forEach(bandwidthService::removeGate);
        usedKeys.clear();
    }
}
