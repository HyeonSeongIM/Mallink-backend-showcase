package com.mallink.mallinkbe.core.domain.search

import com.mallink.mallinkbe.core.domain.prompt.PromptStore
import com.mallink.mallinkbe.storage.db.core.enum.Category
import com.mallink.mallinkbe.storage.db.core.enum.ClothType
import com.mallink.mallinkbe.support.QdrantClient
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.mockito.Mock
import org.mockito.junit.jupiter.MockitoExtension
import org.mockito.kotlin.any
import org.mockito.kotlin.eq
import org.mockito.kotlin.verify

@ExtendWith(MockitoExtension::class)
class ProductSearchTextEventListenerTest {

    @Mock
    lateinit var qdrantClient: QdrantClient

    @Mock
    lateinit var promptStore: PromptStore

    @Test
    fun `이벤트로 받은 임베딩과 검색어를 그대로 벡터 디비에 저장한다`() {
        val listener = ProductSearchTextEventListener(qdrantClient, promptStore)

        val event = ProductSearchTextEvent(
            text = "행궁동에서 이쁜 여자들이 입는 치마",
            productJson = ProductJson(
                category = Category.BOTTOM,
                clothType = ClothType.LONG_SKIRT,
                rawFeatures = listOf("행궁동", "페미닌"),
            ),
            embedding = listOf(0.1, 0.2, 0.3),
        )

        listener.handleEmbedding(event)

        verify(qdrantClient).upsert(
            collection = eq("product_search_text"),
            id = any(),
            vector = eq(event.embedding),
            payload = eq(
                mapOf(
                    "text" to event.text,
                    "category" to "BOTTOM",
                    "clothType" to "LONG_SKIRT",
                    "features" to listOf("행궁동", "페미닌"),
                )
            ),
        )
    }

    @Test
    fun `이벤트로 받은 검색어와 상품 id를 프롬프트 이력으로 저장한다`() {
        val listener = ProductSearchTextEventListener(qdrantClient, promptStore)

        val event = ProductSearchResultEvent(
            text = "행궁동에서 이쁜 여자들이 입는 치마",
            productIds = listOf(1L, 2L),
        )

        listener.handlePromptSave(event)

        verify(promptStore).save(event.text, event.productIds)
    }
}
