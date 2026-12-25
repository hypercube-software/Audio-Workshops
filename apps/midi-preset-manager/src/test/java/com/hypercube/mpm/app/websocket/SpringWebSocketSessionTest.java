package com.hypercube.mpm.app.websocket;

import org.junit.jupiter.api.Test;
import org.springframework.web.socket.BinaryMessage;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.WebSocketMessage;
import org.springframework.web.socket.WebSocketSession;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * The server-side WebSocket session must never block the caller on a dead client write; the
 * dedicated writer sends queued frames in order and flushes CLOSE_SESSION before a graceful close.
 */
class SpringWebSocketSessionTest {
    @Test
    void sendBinaryDoesNotBlockWhenPhysicalWriteIsStuck() throws Exception {
        WebSocketSession physical = mock(WebSocketSession.class);
        when(physical.getId()).thenReturn("ws-test");
        when(physical.isOpen()).thenReturn(true);
        CountDownLatch writeStarted = new CountDownLatch(1);
        CountDownLatch releaseWrite = new CountDownLatch(1);
        List<byte[]> written = new CopyOnWriteArrayList<>();
        doAnswer(invocation -> {
            WebSocketMessage<?> message = invocation.getArgument(0);
            ByteBuffer buffer = ((BinaryMessage) message).getPayload();
            byte[] bytes = new byte[buffer.remaining()];
            buffer.get(bytes);
            written.add(bytes);
            if (written.size() == 1) {
                writeStarted.countDown();
                releaseWrite.await(5, TimeUnit.SECONDS);
            }
            return null;
        }).when(physical)
                .sendMessage(any());

        SpringWebSocketSession session = new SpringWebSocketSession(physical);
        long start = System.nanoTime();
        session.sendBinary(new byte[]{1});
        session.sendBinary(new byte[]{2});
        long elapsedMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - start);
        assertThat(elapsedMs).isLessThan(300);
        assertTrue(writeStarted.await(2, TimeUnit.SECONDS));

        releaseWrite.countDown();
        await(() -> written.size() == 2, 2000);
        assertThat(written).containsExactly(new byte[]{1}, new byte[]{2});

        session.close();
        await(() -> {
            try {
                verify(physical).close(any(CloseStatus.class));
                return true;
            } catch (AssertionError | IOException e) {
                return false;
            }
        }, 2000);
    }

    @Test
    void audioTunnelFramesOvertakeQueuedMpmFramesButKeepFifoWithinPriority() throws Exception {
        WebSocketSession physical = mock(WebSocketSession.class);
        when(physical.getId()).thenReturn("ws-test");
        when(physical.isOpen()).thenReturn(true);
        CountDownLatch writeStarted = new CountDownLatch(1);
        CountDownLatch releaseWrite = new CountDownLatch(1);
        List<byte[]> written = new CopyOnWriteArrayList<>();
        doAnswer(invocation -> {
            WebSocketMessage<?> message = invocation.getArgument(0);
            ByteBuffer buffer = ((BinaryMessage) message).getPayload();
            byte[] bytes = new byte[buffer.remaining()];
            buffer.get(bytes);
            written.add(bytes);
            if (written.size() == 1) {
                writeStarted.countDown();
                releaseWrite.await(5, TimeUnit.SECONDS);
            }
            return null;
        }).when(physical)
                .sendMessage(any());

        SpringWebSocketSession session = new SpringWebSocketSession(physical);
        byte[] mpm1 = new byte[]{1, 1, 1};
        byte[] mpm2 = new byte[]{2, 2, 2};
        byte[] audio1 = new com.hypercube.mpm.sonobus.tunnel.protocol.TunnelFrameCodec()
                .encode(com.hypercube.mpm.sonobus.tunnel.protocol.TunnelFrame.peerData(12001, new byte[]{5}));
        byte[] audio2 = new com.hypercube.mpm.sonobus.tunnel.protocol.TunnelFrameCodec()
                .encode(com.hypercube.mpm.sonobus.tunnel.protocol.TunnelFrame.peerData(12001, new byte[]{6}));

        session.sendBinary(mpm1);
        assertTrue(writeStarted.await(2, TimeUnit.SECONDS));
        session.sendBinary(mpm2);
        session.sendBinary(audio1);
        session.sendBinary(audio2);
        releaseWrite.countDown();

        await(() -> written.size() == 4, 2000);
        assertThat(written).containsExactly(mpm1, audio1, audio2, mpm2);
    }

    @Test
    void gracefulCloseFlushesQueuedFramesBeforeClosingPhysicalSocket() throws Exception {
        WebSocketSession physical = mock(WebSocketSession.class);
        when(physical.getId()).thenReturn("ws-test");
        when(physical.isOpen()).thenReturn(true);
        List<byte[]> written = new CopyOnWriteArrayList<>();
        List<String> events = new CopyOnWriteArrayList<>();
        doAnswer(invocation -> {
            WebSocketMessage<?> message = invocation.getArgument(0);
            ByteBuffer buffer = ((BinaryMessage) message).getPayload();
            byte[] bytes = new byte[buffer.remaining()];
            buffer.get(bytes);
            written.add(bytes);
            events.add("write");
            return null;
        }).when(physical)
                .sendMessage(any());
        doAnswer(invocation -> {
            events.add("close");
            return null;
        }).when(physical)
                .close(any(CloseStatus.class));

        SpringWebSocketSession session = new SpringWebSocketSession(physical);
        session.sendBinary(new byte[]{9});
        session.close();

        await(() -> events.contains("close"), 2000);
        assertThat(written).containsExactly(new byte[]{9});
        assertThat(events).containsExactly("write", "close");
    }

    private static void await(Check condition, long timeoutMs) throws InterruptedException {
        long deadline = System.currentTimeMillis() + timeoutMs;
        while (!condition.test() && System.currentTimeMillis() < deadline) {
            Thread.sleep(10);
        }
    }

    @FunctionalInterface
    private interface Check {
        boolean test();
    }
}
