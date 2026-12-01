package com.mallink.mallinkbe.core.domain.recommend

import com.mallink.mallinkbe.core.domain.product.ProductFinder
import com.mallink.mallinkbe.storage.db.core.AdProductEntity
import com.mallink.mallinkbe.storage.db.core.ProductEntity
import com.mallink.mallinkbe.storage.db.core.enum.Category
import com.mallink.mallinkbe.storage.db.core.enum.ClothType
import org.junit.jupiter.api.Test
import org.mockito.kotlin.mock
import org.mockito.kotlin.whenever
import org.springframework.data.redis.RedisConnectionFailureException
import org.springframework.data.redis.core.StringRedisTemplate
import org.mockito.kotlin.any
import org.mockito.kotlin.never
import org.mockito.kotlin.verify
import org.springframework.data.redis.core.ListOperations
import org.mockito.kotlin.eq
import kotlin.test.assertEquals

class AdRecommenderTest {

    // user:{userId}:tags LIST = canonical 태그 queue, 검색 간 중복 = 가중치 (consumer SearchStore)
    private fun redisWithTags(vararg tags: String): StringRedisTemplate {
        val list = mock<ListOperations<String, String>>()
        whenever(list.range("user:7:tags", 0, -1)).thenReturn(listOf(*tags))
        return mock<StringRedisTemplate>().also { whenever(it.opsForList()).thenReturn(list) }
    }

    // 스트릿=10, 빈티지=20 : 광고 2는 1개, 광고 3은 2개 겹침, 광고 1·4는 안 겹침 -> 겹치는 광고만, 많이 겹치는 순
    @Test
    fun `최근 검색 태그를 가진 광고만 남기고 많이 겹치는 광고가 앞에 온다`() {
        val ads = listOf(ad(1L), ad(2L), ad(3L), ad(4L))
        val finder = mock<ProductFinder>()
        whenever(finder.findFeatureIdsByFeatures(setOf("스트릿", "빈티지"))).thenReturn(mapOf("스트릿" to 10L, "빈티지" to 20L))
        whenever(finder.findAdProductsByFeatures(listOf(1L, 2L, 3L, 4L), mapOf(10L to 1, 20L to 1))).thenReturn(mapOf(2L to 1, 3L to 2))

        val result = AdRecommender(ProductUseRedis(redisWithTags("스트릿", "빈티지")), finder).recommend(7L, ads)

        assertEquals(listOf(3L, 2L), result.map { it.product.id })
    }

    // 미니멀 3번 검색 : 미니멀(1)만 가진 광고 1 = 3점 > 스트릿(10)+빈티지(20) 광고 2 = 2점
    @Test
    fun `반복 검색한 태그일수록 가중치가 높다`() {
        val ads = listOf(ad(2L), ad(1L))
        val finder = mock<ProductFinder>()
        whenever(finder.findFeatureIdsByFeatures(setOf("미니멀", "스트릿", "빈티지")))
            .thenReturn(mapOf("미니멀" to 1L, "스트릿" to 10L, "빈티지" to 20L))
        whenever(finder.findAdProductsByFeatures(listOf(2L, 1L), mapOf(1L to 3, 10L to 1, 20L to 1)))
            .thenReturn(mapOf(1L to 3, 2L to 2))

        val result = AdRecommender(ProductUseRedis(redisWithTags("미니멀", "미니멀", "미니멀", "스트릿", "빈티지")), finder)
            .recommend(7L, ads)

        assertEquals(listOf(1L, 2L), result.map { it.product.id })
        verify(finder).findAdProductsByFeatures(any(), eq(mapOf(1L to 3, 10L to 1, 20L to 1)))
    }

    @Test
    fun `겹치는 수가 같으면 기존 광고 순서를 유지한다`() {
        val ads = listOf(ad(1L), ad(2L), ad(3L))
        val finder = mock<ProductFinder>()
        whenever(finder.findFeatureIdsByFeatures(setOf("스트릿"))).thenReturn(mapOf("스트릿" to 10L))
        whenever(finder.findAdProductsByFeatures(listOf(1L, 2L, 3L), mapOf(10L to 1))).thenReturn(mapOf(3L to 1, 1L to 1))

        val result = AdRecommender(ProductUseRedis(redisWithTags("스트릿")), finder).recommend(7L, ads)

        assertEquals(listOf(1L, 3L), result.map { it.product.id })
    }

    // 피드가 비지 않게 — 맞는 광고가 하나도 없으면 전체 광고를 기존 순서로
    @Test
    fun `태그를 가진 광고가 하나도 없으면 기존 광고 전체를 반환한다`() {
        val ads = listOf(ad(1L), ad(2L))
        val finder = mock<ProductFinder>()
        whenever(finder.findFeatureIdsByFeatures(setOf("스트릿"))).thenReturn(mapOf("스트릿" to 10L))
        whenever(finder.findAdProductsByFeatures(listOf(1L, 2L), mapOf(10L to 1))).thenReturn(emptyMap())

        assertEquals(ads, AdRecommender(ProductUseRedis(redisWithTags("스트릿")), finder).recommend(7L, ads))
    }

    // Redis 태그가 features 테이블에 없는 이름이면 (태그 삭제/이름 변경) 상품 조회 생략
    @Test
    fun `등록된 태그가 없으면 상품 조회 없이 기존 광고 전체를 반환한다`() {
        val ads = listOf(ad(1L), ad(2L))
        val finder = mock<ProductFinder>()
        whenever(finder.findFeatureIdsByFeatures(setOf("없는태그"))).thenReturn(emptyMap())

        assertEquals(ads, AdRecommender(ProductUseRedis(redisWithTags("없는태그")), finder).recommend(7L, ads))
        verify(finder, never()).findAdProductsByFeatures(any(), any())
    }

    @Test
    fun `최근 검색이 없으면 DB 조회 없이 기존 광고 순서를 반환한다`() {
        val ads = listOf(ad(1L), ad(2L))
        val finder = mock<ProductFinder>()

        assertEquals(ads, AdRecommender(ProductUseRedis(redisWithTags()), finder).recommend(7L, ads))
        verify(finder, never()).findFeatureIdsByFeatures(any())
    }

    @Test
    fun `Redis가 실패하면 기존 광고 순서를 그대로 반환한다`() {
        val redis = mock<StringRedisTemplate>()
        whenever(redis.opsForList()).thenThrow(RedisConnectionFailureException("down"))
        val ads = listOf(ad(1L), ad(2L))

        assertEquals(ads, AdRecommender(ProductUseRedis(redis), mock()).recommend(7L, ads))
    }

    private fun ad(id: Long) = AdWithProduct(
        AdProductEntity(productId = id, prompt = "prompt-$id"),
        ProductEntity(
            mallId = 1L, price = 10000L, name = "상품-$id", imageUrl = "products/$id.jpg",
            productLink = "https://www.musinsa.com/products/$id", category = Category.TOP, clothType = ClothType.T_SHIRT,
        ).apply { this.id = id },
    )
}
