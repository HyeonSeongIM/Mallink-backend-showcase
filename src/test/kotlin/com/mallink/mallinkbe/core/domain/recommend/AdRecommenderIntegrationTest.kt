package com.mallink.mallinkbe.core.domain.recommend

import com.mallink.mallinkbe.core.domain.product.ProductFinder
import com.mallink.mallinkbe.storage.db.core.AdProductEntity
import com.mallink.mallinkbe.storage.db.core.AdProductRepository
import com.mallink.mallinkbe.storage.db.core.FeatureRepository
import com.mallink.mallinkbe.storage.db.core.ProductFeatureRepository
import com.mallink.mallinkbe.storage.db.core.ProductRepository
import org.junit.jupiter.api.Test
import org.mockito.kotlin.mock
import org.mockito.kotlin.whenever
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest
import org.springframework.data.redis.core.StringRedisTemplate
import org.springframework.data.redis.core.ListOperations
import kotlin.test.assertEquals

// 광고 추천을 실제 DB(H2 + data.sql 시드)와 실제 ProductFinder로 — Redis만 목 (consumer가 쓰는 user:{id}:tags 형식)
// 시드 : features 1=놈코어 3=편안 4=미니멀 / products_feature 상품1{1,2,3,4,8} 상품2{1,3,7} 상품3{4,6} 상품4{9,10} 상품5{1,3} 상품6{4}
@DataJpaTest
class AdRecommenderIntegrationTest {

    @Autowired lateinit var productRepository: ProductRepository
    @Autowired lateinit var adProductRepository: AdProductRepository
    @Autowired lateinit var productFeatureRepository: ProductFeatureRepository
    @Autowired lateinit var featureRepository: FeatureRepository

    private fun recommender(vararg tags: String): AdRecommender {
        val list = mock<ListOperations<String, String>>()
        whenever(list.range("user:7:tags", 0, -1)).thenReturn(listOf(*tags))
        val redis = mock<StringRedisTemplate>().also { whenever(it.opsForList()).thenReturn(list) }
        val finder = ProductFinder(productRepository, adProductRepository, productFeatureRepository, featureRepository)
        return AdRecommender(ProductUseRedis(redis), finder)
    }

    private fun ads(vararg productIds: Long) =
        productIds.map { AdWithProduct(AdProductEntity(productId = it, prompt = "p-$it"), productRepository.findById(it).get()) }

    // 놈코어·편안·미니멀(id 1,3,4) : 상품1=3개, 상품2=2개, 상품3=1개, 상품6=1개, 상품4=0개
    // 상품5도 {1,3}을 갖지만 광고가 아니라 안 나옴 / 상품3·6 동점은 광고 순서(3이 먼저) / 없는태그는 무시
    @Test
    fun `최근 검색 태그를 가진 광고만 겹친 수 순으로 나오고 광고가 아닌 상품은 나오지 않는다`() {
        val result = recommender("놈코어", "편안", "미니멀", "없는태그").recommend(7L, ads(4, 3, 2, 1, 6))

        assertEquals(listOf(1L, 2L, 3L, 6L), result.map { it.product.id })
    }

    // 미니멀(4)×3 + 놈코어(1)×1 : 상품1{1,4}=4점, 상품3{4}=3, 상품6{4}=3, 상품2{1}=1
    // 횟수를 안 보면 상품2(1개)와 상품3·6(1개)이 동점이라 광고 순서상 상품2가 앞 -> 가중치로 뒤집힘
    @Test
    fun `반복 검색한 태그의 광고가 가중치 순으로 앞에 온다`() {
        val result = recommender("미니멀", "미니멀", "놈코어", "미니멀").recommend(7L, ads(2, 3, 6, 1))

        assertEquals(listOf(1L, 3L, 6L, 2L), result.map { it.product.id })
    }

    @Test
    fun `동점이면 광고에 등록된 순서를 따른다`() {
        val result = recommender("미니멀").recommend(7L, ads(6, 1, 3))

        assertEquals(listOf(6L, 1L, 3L), result.map { it.product.id })
    }

    // 슬림핏(9)은 상품4에만 있음 — 광고가 1·2뿐이면 맞는 광고 0개 -> 피드가 비지 않게 전체
    @Test
    fun `맞는 광고가 없으면 광고 전체를 원래 순서로 반환한다`() {
        val ads = ads(2, 1)

        assertEquals(ads, recommender("슬림핏").recommend(7L, ads))
    }

    @Test
    fun `등록되지 않은 태그뿐이면 광고 전체를 원래 순서로 반환한다`() {
        val ads = ads(2, 1)

        assertEquals(ads, recommender("없는태그").recommend(7L, ads))
    }
}
