package com.hyeon.lim.consumer.service;

import com.hyeon.lim.consumer.domain.AdClickEvent;
import com.hyeon.lim.consumer.domain.SearchLog;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

// Payloads mirror Mallink-be EventPublisher / PubSubPublisher output.
class EventParserTest {

    private final EventParser parser = new EventParser(JsonMapper.builder().build());

    @Test
    void parsesSearchLog() {
        SearchLog search = parser.parseSearch("""
                {"eventId":"75e6ac31-26f0-44b1-a4ab-b88de9549c54","userId":1,"text":"검은 니트","at":"2026-10-26T15:19:57.282+09:00","latencyMs":812,"extractPromptVersion":"v3","matchPromptVersion":"v2","category":"TOP","clothType":null,"visualQuery":"black knit","features":[{"raw":"검은","canonical":"black","score":0.91}],"candidateCount":40,"resultIds":[119,120]}
                """);

        assertEquals(UUID.fromString("75e6ac31-26f0-44b1-a4ab-b88de9549c54"), search.eventId());
        assertEquals(Instant.parse("2026-10-26T06:19:57.282Z"), search.at());
        assertEquals(new SearchLog.FeatureMapping("검은", "black", 0.91), search.features().getFirst());
        assertEquals(List.of(119L, 120L), search.resultIds());
    }

    @Test
    void rejectsSearchLogWithoutText() {
        assertNull(parser.parseSearch("""
                {"eventId":"%s","userId":1,"at":"2026-10-26T15:19:57+09:00"}
                """.formatted(UUID.randomUUID())));
    }

    @Test
    void parsesAdClick() {
        UUID recommendId = UUID.randomUUID();

        AdClickEvent click = parser.parseAdClick("""
                {"eventId":"%s","eventType":"AD_PRODUCT_CLICK","recommendId":"%s","productId":119,"userId":null,"at":"2026-10-26T15:19:57+09:00"}
                """.formatted(UUID.randomUUID(), recommendId));

        assertEquals(recommendId, click.recommendId());
        assertNull(click.userId());
    }

    @Test
    void rejectsAdClickWithoutRecommendIdOrBadJson() {
        assertNull(parser.parseAdClick("""
                {"eventId":"%s","eventType":"AD_PRODUCT_CLICK","productId":119,"at":"2026-10-26T15:19:57+09:00"}
                """.formatted(UUID.randomUUID())));
        assertNull(parser.parseAdClick("{not json"));
        assertNull(parser.parseAdClick("null"));
    }
}
