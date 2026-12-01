package com.hyeon.lim.consumer.listener;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

// Publish -> Redis latency of loadtest messages, logged every 5s as interval and running totals.
// ponytail: keeps every sample for the process lifetime (a few hundred KB per 100k); swap for HdrHistogram if this becomes a standing metric
@Component
public class LatencyRecorder {

    public record Stats(long count, long p50Millis, long p99Millis) {
    }

    private static final Logger log = LoggerFactory.getLogger(LatencyRecorder.class);

    private final List<Long> interval = new ArrayList<>();
    private final List<Long> total = new ArrayList<>();

    public synchronized void record(Duration latency) {
        long millis = latency.toMillis();
        interval.add(millis);
        total.add(millis);
    }

    synchronized Stats drainInterval() {
        Stats stats = stats(interval);
        interval.clear();
        return stats;
    }

    synchronized Stats total() {
        return stats(total);
    }

    @Scheduled(fixedRate = 5000)
    void logInterval() {
        Stats i = drainInterval();
        if (i.count() == 0) {
            return;
        }
        Stats t = total();
        log.warn("latency interval count={} p50={}ms p99={}ms | total count={} p50={}ms p99={}ms",
                i.count(), i.p50Millis(), i.p99Millis(), t.count(), t.p50Millis(), t.p99Millis());
    }

    static long percentile(long[] sorted, double p) {
        if (sorted.length == 0) {
            return 0;
        }
        return sorted[Math.max(0, (int) Math.ceil(p * sorted.length) - 1)];
    }

    private static Stats stats(List<Long> samples) {
        long[] sorted = samples.stream().mapToLong(Long::longValue).sorted().toArray();
        return new Stats(sorted.length, percentile(sorted, 0.5), percentile(sorted, 0.99));
    }
}
