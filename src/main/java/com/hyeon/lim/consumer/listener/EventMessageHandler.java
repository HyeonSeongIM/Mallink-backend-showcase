package com.hyeon.lim.consumer.listener;

import com.google.cloud.spring.pubsub.support.BasicAcknowledgeablePubsubMessage;
import com.google.protobuf.Timestamp;
import com.google.pubsub.v1.PubsubMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataAccessException;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.BiConsumer;

@Component
public class EventMessageHandler {

    private static final Logger log = LoggerFactory.getLogger(EventMessageHandler.class);

    private final LatencyRecorder recorder;
    // Fault injection: halt after the Nth stored loadtest message, before its ack. 0 = off.
    private final long crashAfterStored;
    private final AtomicLong loadtestStored = new AtomicLong();
    Runnable halt = () -> Runtime.getRuntime().halt(1);

    public EventMessageHandler(LatencyRecorder recorder,
                               @Value("${mallink.loadtest.crash-after-stored:0}") long crashAfterStored) {
        this.recorder = recorder;
        this.crashAfterStored = crashAfterStored;
    }

    // processor receives (payload, publishTime)
    public void handle(String subscription, BasicAcknowledgeablePubsubMessage message, BiConsumer<String, Instant> processor) {
        PubsubMessage pubsubMessage = message.getPubsubMessage();

        Timestamp publishTime = pubsubMessage.getPublishTime();
        String payload = pubsubMessage.getData().toStringUtf8();

        log.info("Received: subscription={}, messageId={}, payload={}", subscription, pubsubMessage.getMessageId(), payload);

        Instant publishedAt = Instant.ofEpochSecond(publishTime.getSeconds(), publishTime.getNanos());

        try {
            processor.accept(payload, publishedAt);
        } catch (DataAccessException e) {
            log.error("Redis write failed, nacking: messageId={}", pubsubMessage.getMessageId(), e);
            message.nack();
            return;
        }

        if ("true".equals(pubsubMessage.getAttributesOrDefault("loadtest", ""))) {
            recorder.record(Duration.between(publishedAt, Instant.now()));
            long stored = loadtestStored.incrementAndGet();
            if (crashAfterStored > 0 && stored == crashAfterStored) {
                log.warn("Fault injection: halting before ack after {} loadtest messages, messageId={}", stored, pubsubMessage.getMessageId());
                halt.run();
                return;
            }
        }

        message.ack();
    }
}
