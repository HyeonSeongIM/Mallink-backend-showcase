package com.hyeon.lim.consumer.domain;

import java.time.Instant;
import java.util.UUID;

public record AdClickEvent(
        UUID eventId,
        String eventType,
        UUID recommendId, // 광고 피드 노출과 조인
        Long productId,
        Long userId, // 비로그인 클릭이면 null
        Instant at
) {
}
