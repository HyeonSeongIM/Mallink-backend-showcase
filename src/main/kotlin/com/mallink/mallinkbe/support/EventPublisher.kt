package com.mallink.mallinkbe.support

import com.mallink.mallinkbe.core.domain.event.EventSource
import com.mallink.mallinkbe.core.domain.event.EventType
import com.mallink.mallinkbe.core.domain.search.PromptValues
import com.mallink.mallinkbe.core.domain.search.SearchLog
import jakarta.annotation.PreDestroy
import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Component
import java.time.OffsetDateTime
import java.time.format.DateTimeFormatter

// 분석용 이벤트 Pub/Sub 발행 — 이벤트 종류마다 토픽 분리 (필드명 -> 분석 계약 변환은 BigQuery transform에서 처리)
@Component
class EventPublisher(
    @Value("\${gcp.project-id}") projectId: String,
    @Value("\${gcp.search-log-topic}") searchTopic: String,
    @Value("\${gcp.product-event-topic}") clickTopic: String,
    @Value("\${gcp.ad-click-topic}") adClickTopic: String,
) {
    private val search = PubSubPublisher(projectId, searchTopic)
    private val click = PubSubPublisher(projectId, clickTopic)
    private val adClick = PubSubPublisher(projectId, adClickTopic)

    // searchId : 검색 로그의 eventId == 클릭 이벤트의 searchId
    fun publishSearch(searchId: String, log: SearchLog): String =
        search.publish(searchLogPayload(log, OffsetDateTime.now(KST)), searchId)

    // [#63] feat : 상품 클릭 이벤트 (내부 전환율 분석용)
    fun publishClick(userId: Long?, eventType: EventType, productId: Long, source: EventSource, searchId: String?): String =
        click.publish(clickPayload(userId, eventType, productId, source, searchId, OffsetDateTime.now(KST)))

    // 광고 상품 클릭 이벤트 (추천 성능 분석용) — recommendId로 광고 피드 노출과 조인
    fun publishAdClick(userId: Long?, eventType: EventType, recommendId: String, productId: Long): String =
        adClick.publish(adClickPayload(userId, eventType, recommendId, productId, OffsetDateTime.now(KST)))

    fun searchLogPayload(log: SearchLog, at: OffsetDateTime): Map<String, Any?> =
        mapOf(
            "userId" to log.userId,
            "text" to log.text,
            "at" to at.format(DateTimeFormatter.ISO_OFFSET_DATE_TIME),
            "latencyMs" to log.latencyMs,
            "extractPromptVersion" to PromptValues.EXTRACT_VERSION,
            "matchPromptVersion" to PromptValues.MATCH_VERSION,
            "category" to log.parsed.category?.name,
            "clothType" to log.parsed.clothType?.name,
            "visualQuery" to log.parsed.visualQuery,
            "features" to log.mappings,
            "candidateCount" to log.candidateCount,
            "resultIds" to log.resultIds,
            "parseFailed" to log.parsed.parseFailed, // BigQuery parse_failed — 파싱 실패율 = fallback 비율
        )

    // at : 서버 수신 시각, 오프셋 포함 ISO-8601 (클라이언트 시계는 신뢰하지 않음)
    fun clickPayload(
        userId: Long?,
        eventType: EventType,
        productId: Long,
        source: EventSource,
        searchId: String?,
        at: OffsetDateTime,
    ): Map<String, Any?> =
        mapOf(
            "eventType" to eventType.name,
            "productId" to productId,
            "source" to source.name,
            "userId" to userId,
            "searchId" to searchId, // 검색 로그 eventId와 조인 (검색 밖 클릭이면 null)
            "at" to at.format(DateTimeFormatter.ISO_OFFSET_DATE_TIME),
        )

    fun adClickPayload(userId: Long?, eventType: EventType, recommendId: String, productId: Long, at: OffsetDateTime): Map<String, Any?> =
        mapOf(
            "eventType" to eventType.name,
            "recommendId" to recommendId,
            "productId" to productId,
            "userId" to userId,
            "at" to at.format(DateTimeFormatter.ISO_OFFSET_DATE_TIME),
        )

    @PreDestroy
    fun shutdown() {
        search.shutdown()
        click.shutdown()
        adClick.shutdown()
    }
}
