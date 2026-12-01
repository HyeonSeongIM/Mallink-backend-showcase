package com.hyeon.lim.loadtest;

import com.google.api.core.ApiFuture;
import com.google.api.core.ApiFutureCallback;
import com.google.api.core.ApiFutures;
import com.google.api.gax.batching.BatchingSettings;
import com.google.cloud.pubsub.v1.Publisher;
import com.google.cloud.pubsub.v1.TopicAdminClient;
import com.google.common.util.concurrent.MoreExecutors;
import com.google.protobuf.ByteString;
import com.google.pubsub.v1.PubsubMessage;
import com.google.pubsub.v1.TopicName;
import tools.jackson.databind.json.JsonMapper;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicLongArray;
import java.util.stream.Collectors;
import java.util.stream.StreamSupport;

// Publishes loadtest search events to the real topic in fixed-rate stages. Run via ./gradlew loadPublish -Dlt.*=...
public class LoadPublisher {

    static final Set<String> EXPECTED_SUBSCRIPTIONS =
            Set.of("search-log-consumer", "mallink-search-log-sub-bq", "mallink-search-log-sub-gcs");
    private static final JsonMapper JSON = JsonMapper.builder().build();
    private static final int TICKS_PER_SECOND = 10;

    static void checkSubscriptions(Set<String> actual) {
        if (!EXPECTED_SUBSCRIPTIONS.equals(actual)) {
            throw new IllegalStateException("Unexpected subscriptions on topic, refusing to publish: " + actual);
        }
    }

    static long plannedTotal(List<Integer> rates, int stepSeconds, long cap) {
        if (rates.stream().anyMatch(r -> r <= 0 || r % TICKS_PER_SECOND != 0)) {
            throw new IllegalArgumentException("Rates must be positive multiples of " + TICKS_PER_SECOND + ": " + rates);
        }
        long total = rates.stream().mapToLong(r -> (long) r * stepSeconds).sum();
        if (total > cap) {
            throw new IllegalArgumentException("Planned " + total + " messages exceeds cap " + cap);
        }
        return total;
    }

    // Achieved rate = successful publishes / (last success - stage start); below 98% of target the stage measured the publisher, not the consumer.
    static boolean reachedTarget(int rate, long published, Duration elapsed) {
        if (elapsed.isZero() || elapsed.isNegative()) {
            return false;
        }
        return published * 1_000_000_000L >= 0.98 * rate * elapsed.toNanos();
    }

    static long userIdFor(long seq) {
        return -(seq % 1000) - 1;
    }

    static String payload(UUID eventId, long userId, Instant at) {
        Map<String, Object> search = new LinkedHashMap<>();
        search.put("eventId", eventId.toString());
        search.put("userId", userId);
        search.put("text", "loadtest");
        search.put("at", at.toString());
        search.put("latencyMs", 0);
        search.put("extractPromptVersion", null);
        search.put("matchPromptVersion", null);
        search.put("category", null);
        search.put("clothType", null);
        search.put("visualQuery", "black knit");
        search.put("features", List.of(Map.of("raw", "검정", "canonical", "black", "score", 0.9)));
        search.put("candidateCount", 0);
        search.put("resultIds", List.of());
        return JSON.writeValueAsString(search);
    }

    public static void main(String[] args) throws Exception {
        String project = System.getProperty("lt.project", "mallink-511307");
        String topic = System.getProperty("lt.topic", "mallink-search-log");
        List<Integer> rates = Arrays.stream(System.getProperty("lt.rates", "500,1000,2000,2500,3000").split(","))
                .map(String::trim).map(Integer::parseInt).toList();
        int stepSeconds = Integer.parseInt(System.getProperty("lt.stepSeconds", "10"));
        long cap = Long.parseLong(System.getProperty("lt.cap", "100000"));
        String runId = UUID.randomUUID().toString();
        Path out = Path.of(System.getProperty("lt.out", "build/loadtest/eventIds-" + runId + ".txt"));

        long planned = plannedTotal(rates, stepSeconds, cap);
        TopicName topicName = TopicName.of(project, topic);

        try (TopicAdminClient admin = TopicAdminClient.create()) {
            Set<String> subs = StreamSupport.stream(admin.listTopicSubscriptions(topicName).iterateAll().spliterator(), false)
                    .map(s -> s.substring(s.lastIndexOf('/') + 1))
                    .collect(Collectors.toSet());
            checkSubscriptions(subs);
            System.out.println("gate ok: subscriptions=" + subs);
        }

        Files.createDirectories(out.toAbsolutePath().getParent());
        System.out.printf("runId=%s planned=%d rates=%s stepSeconds=%d out=%s%n", runId, planned, rates, stepSeconds, out);

        // Default batching (1 kB / 1 ms) means ~2 messages per RPC; batch harder so the laptop can keep pace at 3000/s.
        Publisher publisher = Publisher.newBuilder(topicName)
                .setBatchingSettings(BatchingSettings.newBuilder()
                        .setElementCountThreshold(100L)
                        .setRequestByteThreshold(100_000L)
                        .setDelayThresholdDuration(Duration.ofMillis(10))
                        .build())
                .build();
        int stages = rates.size();
        AtomicLong attempted = new AtomicLong();
        AtomicLongArray published = new AtomicLongArray(stages);
        AtomicLongArray failed = new AtomicLongArray(stages);
        AtomicLongArray lastOkNanos = new AtomicLongArray(stages);
        long[] startNanos = new long[stages];
        Instant[] startAt = new Instant[stages];

        try (BufferedWriter ids = Files.newBufferedWriter(out)) {
            for (int stage = 0; stage < stages; stage++) {
                int rate = rates.get(stage);
                startNanos[stage] = System.nanoTime();
                startAt[stage] = Instant.now();
                long perTick = rate / TICKS_PER_SECOND;
                long tickNanos = TimeUnit.SECONDS.toNanos(1) / TICKS_PER_SECOND;
                long next = System.nanoTime();

                for (int tick = 0; tick < stepSeconds * TICKS_PER_SECOND && attempted.get() < cap; tick++) {
                    for (long i = 0; i < perTick && attempted.get() < cap; i++) {
                        publish(publisher, ids, runId, attempted.getAndIncrement(), stage, published, failed, lastOkNanos);
                    }
                    next += tickNanos;
                    long sleep = next - System.nanoTime();
                    if (sleep > 0) {
                        TimeUnit.NANOSECONDS.sleep(sleep);
                    }
                }

                publisher.publishAllOutstanding();
                System.out.printf("stage rate=%d/s start=%s end=%s (counts in final table)%n", rate, startAt[stage], Instant.now());
            }
            publisher.shutdown();
            publisher.awaitTermination(1, TimeUnit.MINUTES);
        }

        long totalPublished = 0;
        long totalFailed = 0;
        for (int stage = 0; stage < stages; stage++) {
            int rate = rates.get(stage);
            long ok = published.get(stage);
            Duration elapsed = Duration.ofNanos(lastOkNanos.get(stage) - startNanos[stage]);
            double achieved = elapsed.isPositive() ? ok * 1e9 / elapsed.toNanos() : 0;
            System.out.printf("final stage rate=%d/s start=%s published=%d failed=%d achieved=%.0f/s %s%n",
                    rate, startAt[stage], ok, failed.get(stage), achieved,
                    reachedTarget(rate, ok, elapsed) ? "ok" : "UNMEASURABLE(publisher below 98%)");
            totalPublished += ok;
            totalFailed += failed.get(stage);
        }
        System.out.printf("done runId=%s attempted=%d published=%d failed=%d ids=%s%n",
                runId, attempted.get(), totalPublished, totalFailed, out);
    }

    private static void publish(Publisher publisher, BufferedWriter ids, String runId, long seq, int stage,
                                AtomicLongArray published, AtomicLongArray failed, AtomicLongArray lastOkNanos) {
        UUID eventId = UUID.randomUUID();
        PubsubMessage message = PubsubMessage.newBuilder()
                .setData(ByteString.copyFromUtf8(payload(eventId, userIdFor(seq), Instant.now())))
                .putAttributes("loadtest", "true")
                .putAttributes("runId", runId)
                .build();
        ApiFuture<String> future = publisher.publish(message);
        ApiFutures.addCallback(future, new ApiFutureCallback<>() {
            @Override
            public void onSuccess(String messageId) {
                published.incrementAndGet(stage);
                lastOkNanos.accumulateAndGet(stage, System.nanoTime(), Math::max);
                synchronized (ids) {
                    try {
                        ids.write(eventId.toString());
                        ids.newLine();
                    } catch (IOException e) {
                        throw new RuntimeException(e);
                    }
                }
            }

            @Override
            public void onFailure(Throwable t) {
                failed.incrementAndGet(stage);
                System.err.println("publish failed: " + t);
            }
        }, MoreExecutors.directExecutor());
    }
}
