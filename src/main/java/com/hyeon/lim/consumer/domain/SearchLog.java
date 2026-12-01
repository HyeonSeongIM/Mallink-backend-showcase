package com.hyeon.lim.consumer.domain;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

// eventId == 클릭 이벤트의 searchId
public record SearchLog(
        UUID eventId,
        Long userId,
        String text,
        Instant at,
        Long latencyMs,
        String extractPromptVersion,
        String matchPromptVersion,
        String category,
        String clothType,
        String visualQuery,
        List<FeatureMapping> features,
        Integer candidateCount,
        List<Long> resultIds
) {

    public SearchLog withAt(Instant at) {
        return new SearchLog(eventId, userId, text, at, latencyMs, extractPromptVersion, matchPromptVersion,
                category, clothType, visualQuery, features, candidateCount, resultIds);
    }

    public record FeatureMapping(String raw, String canonical, Double score) {
    }
}
