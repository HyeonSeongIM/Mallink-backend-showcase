package com.mallink.mallinkbe.core.domain.search

import com.mallink.mallinkbe.storage.db.core.enum.Category
import com.mallink.mallinkbe.storage.db.core.enum.ClothType
import com.mallink.mallinkbe.support.VectorHit
import com.mallink.mallinkbe.support.logging.TraceIdContext
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.mockito.BDDMockito.given
import org.mockito.Mock
import org.mockito.junit.jupiter.MockitoExtension
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@ExtendWith(MockitoExtension::class)
class SearchMatcherTest {

    @Mock
    lateinit var featureMatcher: FeatureMatcher

    @Mock
    lateinit var productMatcher: ProductMatcher

    private val parsedJson = ProductJson(Category.OUTER, ClothType.JACKET, listOf("시크"), "black jacket")

    private val text = "시크한 자켓"
    private val grams = listOf("시크한", "자켓", "시크한 자켓")

    private fun matcher(timeoutMs: Long = 3000) = SearchMatcher(featureMatcher, productMatcher, timeoutMs)

    @Test
    fun `태그 매칭과 벡터 매칭 결과를 그대로 반환한다`() {
        val features = ProductFeatures(listOf(FeatureMapping("시크", "시크", 0.9)))
        val hits = listOf(VectorHit(1L, 0.5, setOf("시크")))

        given(featureMatcher.match(grams)).willReturn(features)
        given(productMatcher.match("black jacket", Category.OUTER, ClothType.JACKET)).willReturn(hits)

        assertEquals(SearchMatch(features, hits), matcher().match(text, parsedJson))
    }

    // 매칭은 가상 스레드에서 돌고 그 안에서 임베딩/Qdrant 호출 — traceId가 없으면 나가는 헤더와 로그가 끊김
    @Test
    fun `태그 매칭과 벡터 매칭 스레드에도 요청 traceId가 전달된다`() {
        val seen = java.util.concurrent.ConcurrentHashMap<String, String>()
        given(featureMatcher.match(grams)).willAnswer { TraceIdContext.current()?.let { seen["feature"] = it }; ProductFeatures() }
        given(productMatcher.match("black jacket", Category.OUTER, ClothType.JACKET)).willAnswer { TraceIdContext.current()?.let { seen["product"] = it }; emptyList<VectorHit>() }

        TraceIdContext.set("t1")
        try {
            matcher().match(text, parsedJson)
        } finally {
            TraceIdContext.clear()
        }

        assertEquals(mapOf("feature" to "t1", "product" to "t1"), seen.toMap())
    }

    @Test
    fun `태그 매칭이 실패하면 LLM rawFeatures를 태그로 쓰지 않고 빈 태그로 둔다`() {
        given(featureMatcher.match(grams)).willThrow(IllegalStateException("match 서버 실패"))
        given(productMatcher.match("black jacket", Category.OUTER, ClothType.JACKET)).willReturn(emptyList())

        val result = matcher().match(text, parsedJson)

        assertEquals(emptyList(), result.features.mappings)
    }

    @Test
    fun `둘 다 실패해도 예외 없이 빈 태그와 빈 hit을 반환한다`() {
        given(featureMatcher.match(grams)).willThrow(IllegalStateException("match 서버 실패"))
        given(productMatcher.match("black jacket", Category.OUTER, ClothType.JACKET)).willThrow(IllegalStateException("임베딩 서버 실패"))

        val result = matcher().match(text, parsedJson)

        assertEquals(emptyList(), result.features.processedFeatures)
        assertEquals(emptyList(), result.hits)
    }

    @Test
    fun `태그 매칭이 타임아웃되면 기다리지 않고 fallback한다`() {
        given(featureMatcher.match(grams)).willAnswer { Thread.sleep(500); ProductFeatures() }
        given(productMatcher.match("black jacket", Category.OUTER, ClothType.JACKET)).willReturn(emptyList())

        val start = System.currentTimeMillis()
        val result = matcher(timeoutMs = 50).match(text, parsedJson)
        val elapsed = System.currentTimeMillis() - start

        assertTrue(elapsed < 500, "elapsed=$elapsed")
        assertEquals(emptyList(), result.features.mappings)
    }

    @Test
    fun `매칭 호출은 가상 스레드에서 돈다 — 느린 외부 호출이 OS 스레드를 붙잡지 않게`() {
        var virtual = false
        given(featureMatcher.match(grams)).willAnswer { virtual = Thread.currentThread().isVirtual; ProductFeatures() }
        given(productMatcher.match("black jacket", Category.OUTER, ClothType.JACKET)).willReturn(emptyList())

        matcher().match(text, parsedJson)

        assertTrue(virtual)
    }
}
