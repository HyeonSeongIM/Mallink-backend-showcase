package com.mallink.mallinkbe.core.domain.search

import com.mallink.mallinkbe.support.AIGenerator
import com.mallink.mallinkbe.storage.db.core.enum.Category
import com.mallink.mallinkbe.storage.db.core.enum.ClothType
import com.mallink.mallinkbe.support.QdrantClient
import com.mallink.mallinkbe.support.VectorHit
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.mockito.BDDMockito.given
import org.mockito.Mock
import org.mockito.junit.jupiter.MockitoExtension
import org.mockito.kotlin.any
import org.mockito.kotlin.never
import org.mockito.kotlin.verify
import kotlin.test.assertEquals

@ExtendWith(MockitoExtension::class)
class ProductMatcherTest {

    @Mock
    lateinit var aiGenerator: AIGenerator

    @Mock
    lateinit var qdrantClient: QdrantClient

    private fun matcher() = ProductMatcher(aiGenerator, qdrantClient)

    @Test
    fun `visualQuery로 임베딩해서 Qdrant 후보 hit을 반환한다`() {
        val embedding = listOf(0.1, 0.2)
        val hits = listOf(VectorHit(3L, 0.4, emptySet()), VectorHit(1L, 0.3, emptySet()))

        given(aiGenerator.embed("black leather jacket")).willReturn(embedding)
        given(qdrantClient.search("products", embedding, 100, emptyMap())).willReturn(hits)

        val result = matcher().match("black leather jacket")

        assertEquals(hits, result)
    }

    @Test
    fun `visualQuery가 없거나 공백이면 임베딩과 벡터 검색을 하지 않는다`() {
        assertEquals(emptyList(), matcher().match(null))
        assertEquals(emptyList(), matcher().match(" "))
        verify(aiGenerator, never()).embed(any())
        verify(qdrantClient, never()).search(any(), any(), any(), any())
    }

    // 랭커가 category/clothType으로 거르기 전에 후보가 다른 품목으로만 채워지면 결과 0개 — 검색 단계에서 같은 조건으로 뽑는다
    @Test
    fun `LLM이 정한 category와 clothType 안에서만 벡터 후보를 찾는다`() {
        given(aiGenerator.embed("black jacket")).willReturn(listOf(0.1))

        matcher().match("black jacket", Category.OUTER, ClothType.JACKET)

        verify(qdrantClient).search("products", listOf(0.1), 100, mapOf("category" to "OUTER", "clothType" to "JACKET"))
    }

    @Test
    fun `clothType이 카테고리 이름(BOTTOM 등)이면 품목 조건은 걸지 않는다`() {
        given(aiGenerator.embed("pants")).willReturn(listOf(0.1))

        matcher().match("pants", Category.BOTTOM, ClothType.BOTTOM)

        verify(qdrantClient).search("products", listOf(0.1), 100, mapOf("category" to "BOTTOM"))
    }
}
