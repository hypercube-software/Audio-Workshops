package com.hypercube.mpm.app;

import com.hypercube.mpm.midi.MidiRouter;
import com.hypercube.workshop.midiworkshop.api.MidiPortsManager;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class MidiPortsRefreshServiceTest {
    @Test
    void refreshScansPortsThenUpdatesDeviceStatesAndRoutesWithoutReloadingTheLibrary() {
        MidiPortsManager portsManager = mock(MidiPortsManager.class);
        DeviceStateManager deviceStateManager = mock(DeviceStateManager.class);
        MidiRouter midiRouter = mock(MidiRouter.class);
        NetworkServerService networkServerService = mock(NetworkServerService.class);
        MidiPortsManager.PortsScan scan = new MidiPortsManager.PortsScan(List.of(), List.of(), List.of(),
                List.of(), List.of(), List.of());
        when(portsManager.rescanHardwareDevices()).thenReturn(scan);
        MidiPortsRefreshService service = new MidiPortsRefreshService(portsManager, deviceStateManager, midiRouter, networkServerService);

        var result = service.refresh();

        assertSame(scan, result);
        var order = inOrder(portsManager, deviceStateManager, midiRouter, networkServerService);
        order.verify(portsManager)
                .rescanHardwareDevices();
        order.verify(deviceStateManager)
                .refreshAfterPortsScan();
        order.verify(midiRouter)
                .refreshPorts();
        order.verify(networkServerService)
                .refreshActiveSessions();
    }

    @Test
    void refreshLibraryStateUpdatesModelRoutesAndServerWithoutScanningPorts() {
        MidiPortsManager portsManager = mock(MidiPortsManager.class);
        DeviceStateManager deviceStateManager = mock(DeviceStateManager.class);
        MidiRouter midiRouter = mock(MidiRouter.class);
        NetworkServerService networkServerService = mock(NetworkServerService.class);
        MidiPortsRefreshService service = new MidiPortsRefreshService(portsManager, deviceStateManager, midiRouter, networkServerService);

        service.refreshLibraryState();

        var order = inOrder(deviceStateManager, midiRouter, networkServerService);
        order.verify(deviceStateManager)
                .refreshAfterPortsScan();
        order.verify(midiRouter)
                .refreshPorts();
        order.verify(networkServerService)
                .refreshActiveSessions();
        org.mockito.Mockito.verifyNoInteractions(portsManager);
    }

    @Test
    void refreshLibraryStateClearsTheMainDestinationWhenTheSelectedDeviceDisappears() {
        MidiPortsManager portsManager = mock(MidiPortsManager.class);
        DeviceStateManager deviceStateManager = mock(DeviceStateManager.class);
        MidiRouter midiRouter = mock(MidiRouter.class);
        NetworkServerService networkServerService = mock(NetworkServerService.class);
        when(deviceStateManager.refreshAfterPortsScan()).thenReturn(true);
        MidiPortsRefreshService service = new MidiPortsRefreshService(portsManager, deviceStateManager, midiRouter, networkServerService);

        service.refreshLibraryState();

        var order = inOrder(deviceStateManager, midiRouter);
        order.verify(deviceStateManager)
                .refreshAfterPortsScan();
        order.verify(midiRouter)
                .changeMainDestination(null);
        order.verify(midiRouter)
                .refreshPorts();
    }
}
