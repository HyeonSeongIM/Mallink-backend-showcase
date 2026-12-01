package com.hyeon.lim.consumer.store;

import com.hyeon.lim.consumer.domain.SearchLog;
import com.hyeon.lim.consumer.domain.SearchLog.FeatureMapping;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.connection.lettuce.LettuceConnectionFactory;
import org.springframework.data.redis.core.StringRedisTemplate;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

// Needs a local Redis on localhost:6379; skipped otherwise.
class SearchStoreTest {

    private static final long USER_ID = -1;
    private static final Instant CUTOFF = Instant.parse("2026-11-02T06:00:00Z");
    private static LettuceConnectionFactory factory;
    private static StringRedisTemplate redis;

    private final String key = SearchStore.key(USER_ID);

    @BeforeAll
    static void connect() {
        factory = new LettuceConnectionFactory("localhost", 6379);
        try {
            factory.afterPropertiesSet();
            factory.getConnection().ping();
        } catch (Exception e) {
            assumeTrue(false, "Redis not running on localhost:6379");
        }
        redis = new StringRedisTemplate(factory);
    }

    @BeforeEach
    void clear() {
        redis.delete(SearchStore.key(USER_ID));
    }

    @AfterAll
    static void close() {
        if (redis != null) {
            redis.delete(SearchStore.key(USER_ID));
        }
        factory.destroy();
    }

    @Test
    void storesTagsNewestFirstWithTtl() {
        SearchLog search = search(CUTOFF.plusSeconds(10), feature("검정", "black"), feature("니트", "knit"), feature("까만", "black"));

        List<String> queue = store().add(search, CUTOFF);

        assertEquals("user:-1:tags", key);
        assertEquals(List.of("knit", "black"), redis.opsForList().range(key, 0, -1));
        assertEquals(List.of("knit", "black"), queue);
        long ttl = redis.getExpire(key);
        assertTrue(ttl > 1700 && ttl <= 1800, "ttl=" + ttl);
    }

    // Pub/Sub redelivery of the same event must not count as a repeated search.
    @Test
    void redeliveryIsIgnored() {
        SearchLog search = search(CUTOFF.plusSeconds(10), feature("검정", "black"), feature("니트", "knit"));

        store().add(search, CUTOFF);
        List<String> queue = store().add(search, CUTOFF);

        assertEquals(List.of("knit", "black"), redis.opsForList().range(key, 0, -1));
        assertEquals(List.of("knit", "black"), queue);
        String seen = SearchStore.seenKey(search.eventId());
        assertTrue(redis.hasKey(seen));
        long ttl = redis.getExpire(seen);
        assertTrue(ttl > 1700 && ttl <= 1800, "ttl=" + ttl);
    }

    // A tag searched again in another search takes another slot: that is the weight.
    @Test
    void sameTagInDifferentSearchesStacks() {
        store().add(search(CUTOFF.plusSeconds(1), feature("검정", "black")), CUTOFF);
        store().add(search(CUTOFF.plusSeconds(2), feature("검정", "black")), CUTOFF);

        assertEquals(List.of("black", "black"), redis.opsForList().range(key, 0, -1));
    }

    @Test
    void repeatedTagTakesSlotsAndPushesOutOlder() {
        IntStream.rangeClosed(1, 5).forEach(i ->
                store().add(search(CUTOFF.plusSeconds(i), feature("k" + i, "t" + i)), CUTOFF));
        IntStream.rangeClosed(1, 6).forEach(i ->
                store().add(search(CUTOFF.plusSeconds(10 + i), feature("m", "m")), CUTOFF));

        assertEquals(List.of("m", "m", "m", "m", "m", "m", "t5", "t4", "t3", "t2"), redis.opsForList().range(key, 0, -1));
    }

    // Unmatched keywords (canonical null) are not tags; a search with no tags writes nothing.
    @Test
    void skipsNullCanonicalAndWritesNothingWithoutTags() {
        List<String> first = store().add(search(CUTOFF.plusSeconds(10), feature("뭔가", null)), CUTOFF);
        List<String> second = store().add(new SearchLog(UUID.randomUUID(), USER_ID, "t", CUTOFF.plusSeconds(10), 10L, "v1", "v1",
                null, null, null, null, 0, List.of()), CUTOFF);

        assertFalse(redis.hasKey(key));
        assertEquals(List.of(), first);
        assertEquals(List.of(), second);
    }

    // Right after deploy the key may still be the old ZSET: replace it instead of failing with WRONGTYPE
    // (a failed script would already have set seenKey, so the redelivery would be skipped and the search lost).
    @Test
    void replacesLegacyZsetKey() {
        redis.opsForZSet().add(key, "old", 1);

        store().add(search(CUTOFF.plusSeconds(10), feature("검정", "black")), CUTOFF);

        assertEquals(List.of("black"), redis.opsForList().range(key, 0, -1));
    }

    @Test
    void keepsOnlyNewestTenTags() {
        IntStream.rangeClosed(1, 12).forEach(i ->
                store().add(search(CUTOFF.plusSeconds(i), feature("k" + i, "t" + i)), CUTOFF));

        List<String> expected = IntStream.iterate(12, i -> i >= 3, i -> i - 1).mapToObj(i -> "t" + i).toList();
        assertEquals(SearchStore.MAX_TAGS, 10);
        assertEquals(expected, redis.opsForList().range(key, 0, -1));
    }

    private static SearchStore store() {
        return new SearchStore(redis);
    }

    private static FeatureMapping feature(String raw, String canonical) {
        return new FeatureMapping(raw, canonical, 0.9);
    }

    private static SearchLog search(Instant at, FeatureMapping... features) {
        return new SearchLog(UUID.randomUUID(), USER_ID, "검정 니트", at, 10L, "v1", "v1", "top", "knit",
                "black knit", List.of(features), 3, List.of(1L));
    }
}
