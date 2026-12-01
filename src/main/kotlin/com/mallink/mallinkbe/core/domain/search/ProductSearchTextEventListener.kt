package com.mallink.mallinkbe.core.domain.search

import com.mallink.mallinkbe.core.domain.prompt.PromptStore
import com.mallink.mallinkbe.support.QdrantValues
import com.mallink.mallinkbe.support.QdrantClient
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import org.springframework.context.event.EventListener
import org.springframework.scheduling.annotation.Async
import org.springframework.stereotype.Component
import java.util.UUID

// [#40] feat : 검색어 -> JSON 변환 결과 비동기 적재
// ponytail: 지금은 로그만 남김, GCS 클라이언트 생기면 여기서 업로드 호출
@Component
class ProductSearchTextEventListener(
    private val qdrantClient: QdrantClient,
    private val promptStore: PromptStore,
) {
    private val log: Logger = LoggerFactory.getLogger(javaClass)

    @Async
    @EventListener
    fun handle(event: ProductSearchTextEvent) {
        log.info("Text to json: ${event.productJson}")
    }

    // [#40] feat : 검색어 임베딩 벡터 디비 적재
    @Async
    @EventListener
    fun handleEmbedding(event: ProductSearchTextEvent) {
        qdrantClient.upsert(
            collection = QdrantValues.PRODUCT_SEARCH_TEXT,
            id = UUID.randomUUID().toString(),
            vector = event.embedding,
            payload = mapOf(
                "text" to event.text,
                "category" to event.productJson.category?.name,
                "clothType" to event.productJson.clothType?.name,
                "features" to event.productJson.rawFeatures,
            )
        )
    }

    // [#40] feat : 프롬프트-상품 매칭 이력 비동기 저장
    @Async
    @EventListener
    fun handlePromptSave(event: ProductSearchResultEvent) {
        promptStore.save(event.text, event.productIds)
    }
}
