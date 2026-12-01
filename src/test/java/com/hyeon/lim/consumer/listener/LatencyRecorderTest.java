package com.hyeon.lim.consumer.listener;

import com.hyeon.lim.consumer.listener.LatencyRecorder.Stats;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.stream.LongStream;

import static org.junit.jupiter.api.Assertions.assertEquals;

class LatencyRecorderTest {

    @Test
    void percentileUsesNearestRank() {
        long[] oneToHundred = LongStream.rangeClosed(1, 100).toArray();

        assertEquals(50, LatencyRecorder.percentile(oneToHundred, 0.5));
        assertEquals(99, LatencyRecorder.percentile(oneToHundred, 0.99));
        assertEquals(7, LatencyRecorder.percentile(new long[]{7}, 0.99));
        assertEquals(0, LatencyRecorder.percentile(new long[0], 0.5));
    }

    @Test
    void drainResetsIntervalButKeepsTotal() {
        LatencyRecorder recorder = new LatencyRecorder();
        recorder.record(Duration.ofMillis(10));
        recorder.record(Duration.ofMillis(20));
        recorder.record(Duration.ofMillis(30));

        assertEquals(new Stats(3, 20, 30), recorder.drainInterval());
        assertEquals(new Stats(0, 0, 0), recorder.drainInterval());

        recorder.record(Duration.ofMillis(40));

        assertEquals(new Stats(4, 20, 40), recorder.total());
    }
}
