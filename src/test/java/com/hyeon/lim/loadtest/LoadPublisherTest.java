package com.hyeon.lim.loadtest;

import com.hyeon.lim.consumer.domain.SearchLog;
import com.hyeon.lim.consumer.service.EventParser;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertFalse;

class LoadPublisherTest {

    @Test
    void rejectsPlanOverCap() {
        assertEquals(90_000, LoadPublisher.plannedTotal(List.of(500, 1000, 2000, 2500, 3000), 10, 100_000));
        assertThrows(IllegalArgumentException.class, () -> LoadPublisher.plannedTotal(List.of(5000), 30, 100_000));
        assertThrows(IllegalArgumentException.class, () -> LoadPublisher.plannedTotal(List.of(1), 1, 100_000));
    }

    @Test
    void gateRejectsUnexpectedSubscription() {
        assertDoesNotThrow(() -> LoadPublisher.checkSubscriptions(LoadPublisher.EXPECTED_SUBSCRIPTIONS));

        Set<String> extra = new HashSet<>(LoadPublisher.EXPECTED_SUBSCRIPTIONS);
        extra.add("other-sub");
        assertThrows(IllegalStateException.class, () -> LoadPublisher.checkSubscriptions(extra));

        Set<String> missing = new HashSet<>(LoadPublisher.EXPECTED_SUBSCRIPTIONS);
        missing.remove("search-log-consumer");
        assertThrows(IllegalStateException.class, () -> LoadPublisher.checkSubscriptions(missing));
    }

    @Test
    void stageReachedTargetOnlyAt98PercentOfRate() {
        assertTrue(LoadPublisher.reachedTarget(3000, 29_400, java.time.Duration.ofSeconds(10)));
        assertFalse(LoadPublisher.reachedTarget(3000, 29_399, java.time.Duration.ofSeconds(10)));
        assertFalse(LoadPublisher.reachedTarget(3000, 30_000, java.time.Duration.ofSeconds(15)));
        assertFalse(LoadPublisher.reachedTarget(3000, 0, java.time.Duration.ZERO));
    }

    @Test
    void userIdsStayInNegativeRange() {
        assertEquals(-1, LoadPublisher.userIdFor(0));
        assertEquals(-1000, LoadPublisher.userIdFor(999));
        assertEquals(-1, LoadPublisher.userIdFor(1000));
    }

    @Test
    void payloadParsesAsSearchLog() {
        UUID id = UUID.randomUUID();
        Instant at = Instant.parse("2026-11-02T06:00:00.123Z");

        SearchLog search = new EventParser(JsonMapper.builder().build()).parseSearch(LoadPublisher.payload(id, -5, at));

        assertNotNull(search);
        assertEquals(id, search.eventId());
        assertEquals(-5L, search.userId());
        assertEquals(at, search.at());
        assertEquals("black", search.features().getFirst().canonical());
    }
}
