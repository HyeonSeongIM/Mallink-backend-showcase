package com.hyeon.lim.consumer.listener;

import com.google.cloud.spring.pubsub.support.BasicAcknowledgeablePubsubMessage;
import com.google.protobuf.ByteString;
import com.google.protobuf.Timestamp;
import com.google.pubsub.v1.PubsubMessage;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataAccessResourceFailureException;

import java.time.Instant;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.BiConsumer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class EventMessageHandlerTest {

    private static final BiConsumer<String, Instant> NO_OP = (payload, publishedAt) -> { };
    private static final Map<String, String> LOADTEST = Map.of("loadtest", "true");

    private final LatencyRecorder recorder = new LatencyRecorder();
    private final AtomicInteger halts = new AtomicInteger();

    @Test
    void recordsLatencyForLoadtestMessage() {
        BasicAcknowledgeablePubsubMessage message = message(LOADTEST);

        handler(0).handle("sub", message, NO_OP);

        assertEquals(1, recorder.total().count());
        assertTrue(recorder.total().p50Millis() >= 200, "p50=" + recorder.total().p50Millis());
        verify(message).ack();
    }

    @Test
    void ignoresNonLoadtestMessages() {
        BasicAcknowledgeablePubsubMessage message = message(Map.of());

        handler(1).handle("sub", message, NO_OP);

        assertEquals(0, recorder.total().count());
        assertEquals(0, halts.get());
        verify(message).ack();
    }

    @Test
    void doesNotRecordOrCountOnNack() {
        BasicAcknowledgeablePubsubMessage message = message(LOADTEST);

        handler(1).handle("sub", message, (payload, publishedAt) -> {
            throw new DataAccessResourceFailureException("x");
        });

        assertEquals(0, recorder.total().count());
        assertEquals(0, halts.get());
        verify(message).nack();
    }

    @Test
    void haltsBeforeAckOnNthLoadtestMessage() {
        EventMessageHandler handler = handler(2);
        BasicAcknowledgeablePubsubMessage first = message(LOADTEST);
        BasicAcknowledgeablePubsubMessage second = message(LOADTEST);

        handler.handle("sub", first, NO_OP);
        handler.handle("sub", second, NO_OP);

        assertEquals(1, halts.get());
        verify(first).ack();
        verify(second, never()).ack();
    }

    @Test
    void neverHaltsWhenDisabled() {
        EventMessageHandler handler = handler(0);

        for (int i = 0; i < 3; i++) {
            BasicAcknowledgeablePubsubMessage message = message(LOADTEST);
            handler.handle("sub", message, NO_OP);
            verify(message).ack();
        }

        assertEquals(0, halts.get());
    }

    private EventMessageHandler handler(long crashAfterStored) {
        EventMessageHandler handler = new EventMessageHandler(recorder, crashAfterStored);
        handler.halt = halts::incrementAndGet;
        return handler;
    }

    private static BasicAcknowledgeablePubsubMessage message(Map<String, String> attributes) {
        Instant published = Instant.now().minusMillis(200);
        PubsubMessage pubsub = PubsubMessage.newBuilder()
                .setData(ByteString.copyFromUtf8("{}"))
                .setMessageId("m")
                .setPublishTime(Timestamp.newBuilder().setSeconds(published.getEpochSecond()).setNanos(published.getNano()))
                .putAllAttributes(attributes)
                .build();
        BasicAcknowledgeablePubsubMessage message = mock(BasicAcknowledgeablePubsubMessage.class);
        when(message.getPubsubMessage()).thenReturn(pubsub);
        return message;
    }
}
