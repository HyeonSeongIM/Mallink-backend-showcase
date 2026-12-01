package com.hyeon.lim.consumer.store;

import com.hyeon.lim.consumer.domain.SearchLog;
import com.hyeon.lim.consumer.domain.SearchLog.FeatureMapping;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.RedisScript;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

// Per-user recent search tags as a queue (LIST): newest at the head, max MAX_TAGS, key TTL = WINDOW.
// A tag searched again in another search is pushed again — Mallink-be AdRecommender counts repeats as weight.
@Component
public class SearchStore {

    public static final Duration WINDOW = Duration.ofMinutes(30);
    public static final int MAX_TAGS = 10;
    // KEYS = [tagsKey, seenKey], ARGV = [ttlSeconds, maxTags, tag...]; returns the queue after the write.
    // seenKey: a redelivered event (same eventId) must not add weight, so it is pushed only once.
    // A non-LIST key (the old ZSET format) is dropped first: Lua does not roll back, so a WRONGTYPE after SET NX would lose the search.
    @SuppressWarnings("rawtypes")
    private static final RedisScript<List> ADD_TAGS = RedisScript.of("""
            local t = redis.call('TYPE', KEYS[1])['ok']
            if t ~= 'list' and t ~= 'none' then
                redis.call('DEL', KEYS[1])
            end
            if redis.call('SET', KEYS[2], '1', 'NX', 'EX', ARGV[1]) then
                for i = 3, #ARGV do
                    redis.call('LPUSH', KEYS[1], ARGV[i])
                end
                redis.call('LTRIM', KEYS[1], 0, tonumber(ARGV[2]) - 1)
                redis.call('EXPIRE', KEYS[1], ARGV[1])
            end
            return redis.call('LRANGE', KEYS[1], 0, -1)
            """, List.class);

    private final StringRedisTemplate redis;

    public SearchStore(StringRedisTemplate redis) {
        this.redis = redis;
    }

    // cutoff is kept for the caller's contract; EventLogService already drops searches older than it.
    @SuppressWarnings("unchecked")
    public List<String> add(SearchLog search, Instant cutoff) {
        List<String> tags = tagsOf(search);
        if (tags.isEmpty()) {
            return List.of(); // nothing matched a registered tag
        }

        List<String> args = new ArrayList<>(List.of(String.valueOf(WINDOW.toSeconds()), String.valueOf(MAX_TAGS)));
        args.addAll(tags);

        return redis.execute(ADD_TAGS, List.of(key(search.userId()), seenKey(search.eventId())), args.toArray());
    }

    public static List<String> tagsOf(SearchLog search) {
        return search.features() == null ? List.of()
                : search.features().stream().map(FeatureMapping::canonical).filter(Objects::nonNull).distinct().toList();
    }

    public static String key(long userId) {
        return "user:" + userId + ":tags";
    }

    public static String seenKey(UUID eventId) {
        return "search:seen:" + eventId;
    }
}
