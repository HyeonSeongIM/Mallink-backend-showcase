package com.mallink.mallinkbe.support

import com.mallink.mallinkbe.core.domain.event.EventSource
import com.mallink.mallinkbe.core.domain.event.EventType
import com.mallink.mallinkbe.core.domain.search.FeatureMapping
import com.mallink.mallinkbe.core.domain.search.ProductJson
import com.mallink.mallinkbe.core.domain.search.SearchLog
import com.mallink.mallinkbe.storage.db.core.enum.Category
import com.mallink.mallinkbe.storage.db.core.enum.ClothType
import org.junit.jupiter.api.Test
import java.time.LocalDateTime
import kotlin.test.assertEquals

class EventPublisherTest {

    private val pubSub = PubSubPublisher("project", "topic")
    private val eventPublisher = EventPublisher("project", "search-topic", "click-topic", "ad-click-topic")

    // ----- 검색 로그 -----

    @Test
    fun `검색 로그 메시지는 단계별 변형 결과를 담은 한 줄 JSON이다`() {
        val log = SearchLog(
            userId = 1L,
            text = "행궁동 이쁜 치마",
            latencyMs = 1820L,
            parsed = ProductJson(Category.BOTTOM, ClothType.SKIRT, listOf("행궁동", "페미닌"), "skirt"),
            mappings = listOf(FeatureMapping("행궁동", null), FeatureMapping("페미닌", "페미닌")),
            candidateCount = 42,
            resultIds = listOf(10L, 22L),
        )
        val at = LocalDateTime.of(2026, 10, 14, 13, 55, 0).atZone(KST).toOffsetDateTime()

        val message = pubSub.pubSubMessage("evt-1", eventPublisher.searchLogPayload(log, at))

        assertEquals(
            """{"eventId":"evt-1","userId":1,"text":"행궁동 이쁜 치마","at":"2026-10-14T13:55:00+09:00",""" +
                """"latencyMs":1820,"extractPromptVersion":"extract-v5","matchPromptVersion":"query-ngram-match-v1",""" +
                """"category":"BOTTOM","clothType":"SKIRT","visualQuery":"skirt",""" +
                """"features":[{"raw":"행궁동","canonical":null,"score":null},{"raw":"페미닌","canonical":"페미닌","score":null}],""" +
                """"candidateCount":42,"resultIds":[10,22],"parseFailed":false}""",
            message,
        )
    }

    // ----- 클릭 이벤트 -----

    @Test
    fun `클릭 이벤트 payload는 eventType, productId, source, userId, searchId, 오프셋 포함 수신 시각을 담는다`() {
        val payload = eventPublisher.clickPayload(
            7L, EventType.PURCHASE_CLICK, 123L, EventSource.RESULT, "search-1", LocalDateTime.of(2026, 10, 13, 11, 0, 0).atZone(KST).toOffsetDateTime(),
        )

        assertEquals(
            mapOf(
                "eventType" to "PURCHASE_CLICK",
                "productId" to 123L,
                "source" to "RESULT",
                "userId" to 7L,
                "searchId" to "search-1",
                "at" to "2026-10-13T11:00:00+09:00", // 초가 0이어도 생략하지 않음 (BigQuery TIMESTAMP 파싱)
            ),
            payload,
        )
    }

    @Test
    fun `비로그인이거나 검색 밖 클릭이면 userId와 searchId가 null이다`() {
        val payload = eventPublisher.clickPayload(
            null, EventType.PRODUCT_CLICK, 1L, EventSource.DIRECT, null, LocalDateTime.of(2026, 10, 13, 11, 0).atZone(KST).toOffsetDateTime(),
        )

        assertEquals(null, payload["userId"])
        assertEquals(null, payload["searchId"])
    }

    // ----- 광고 클릭 이벤트 -----

    @Test
    fun `광고 클릭 이벤트 payload는 recommendId, productId, userId, 수신 시각을 담는다`() {
        val payload = eventPublisher.adClickPayload(
            7L, EventType.AD_PRODUCT_CLICK, "recommend-1", 123L, LocalDateTime.of(2026, 10, 29, 11, 0, 0).atZone(KST).toOffsetDateTime(),
        )

        assertEquals(
            mapOf(
                "eventType" to "AD_PRODUCT_CLICK",
                "recommendId" to "recommend-1",
                "productId" to 123L,
                "userId" to 7L,
                "at" to "2026-10-29T11:00:00+09:00",
            ),
            payload,
        )
    }
}
