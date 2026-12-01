package com.mallink.mallinkbe.core.domain.product

import com.mallink.mallinkbe.core.domain.recommend.AdWithProduct
import com.mallink.mallinkbe.core.domain.search.SearchValues
import com.mallink.mallinkbe.storage.db.core.AdProductEntity
import com.mallink.mallinkbe.storage.db.core.AdProductRepository
import com.mallink.mallinkbe.storage.db.core.ProductEntity
import com.mallink.mallinkbe.storage.db.core.FeatureRepository
import com.mallink.mallinkbe.storage.db.core.ProductFeatureRepository
import com.mallink.mallinkbe.storage.db.core.ProductRepository
import com.mallink.mallinkbe.storage.db.core.enum.Category
import com.mallink.mallinkbe.storage.db.core.enum.ClothType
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
class ProductFinderTest {

    @Mock
    lateinit var productRepository: ProductRepository

    @Mock
    lateinit var adProductRepository: AdProductRepository

    @Mock
    lateinit var productFeatureRepository: ProductFeatureRepository

    @Mock
    lateinit var featureRepository: FeatureRepository

    @Test
    fun `광고 상품 조회 시 참조 상품과 조인하며 상품이 없는 광고는 제외한다`() {
        val finder = ProductFinder(productRepository, adProductRepository, productFeatureRepository, featureRepository)

        val product = ProductEntity(
            mallId = 1L,
            price = 29000L,
            name = "페미닌 롱 스커트",
            imageUrl = "products/1.jpg",
            productLink = "https://www.musinsa.com/products/1",
            category = Category.BOTTOM,
            clothType = ClothType.LONG_SKIRT,
        ).apply { id = 1L }
        val liveAd = AdProductEntity(productId = 1L, prompt = "prompt-1")
        val danglingAd = AdProductEntity(productId = 2L, prompt = "prompt-2")

        given(adProductRepository.findAll()).willReturn(listOf(liveAd, danglingAd))
        given(productRepository.findAllById(listOf(1L, 2L))).willReturn(listOf(product))

        val result = finder.findAdProducts()

        assertEquals(listOf(AdWithProduct(liveAd, product)), result)
    }

    @Test
    fun `id로 상품 조회 시 요청한 id 순서를 유지한다`() {
        val finder = ProductFinder(productRepository, adProductRepository, productFeatureRepository, featureRepository)
        fun product(id: Long) = ProductEntity(
            mallId = 1L, price = 1000L, name = "p$id", imageUrl = "products/$id.jpg",
            productLink = "https://www.musinsa.com/products/$id",
            category = Category.BOTTOM, clothType = ClothType.LONG_SKIRT,
        ).apply { this.id = id }

        given(productRepository.findAllById(listOf(3L, 1L, 2L)))
            .willReturn(listOf(product(1L), product(2L), product(3L)))

        assertEquals(listOf(3L, 1L, 2L), finder.findProductsByIds(listOf(3L, 1L, 2L)).map { it.id })
    }

    @Test
    fun `후보 상품들의 feature 이름을 상품 id별로 묶어 반환한다`() {
        val finder = ProductFinder(productRepository, adProductRepository, productFeatureRepository, featureRepository)

        given(productFeatureRepository.findFeatureNames(listOf(1L, 2L))).willReturn(
            listOf(featureName(1L, "미니멀"), featureName(1L, "스트릿"), featureName(2L, "스트릿"))
        )

        val result = finder.findFeatureNames(listOf(1L, 2L))

        assertEquals(mapOf(1L to setOf("미니멀", "스트릿"), 2L to setOf("스트릿")), result)
    }

    @Test
    fun `후보 상품이 없으면 feature 조회 쿼리를 날리지 않는다`() {
        val finder = ProductFinder(productRepository, adProductRepository, productFeatureRepository, featureRepository)

        val result = finder.findFeatureNames(emptyList())

        assertEquals(emptyMap(), result)
        verify(productFeatureRepository, never()).findFeatureNames(any())
    }

    @Test
    fun `태그 후보 조회는 category와 구체 clothType을 넘기고 상한을 건다`() {
        val finder = ProductFinder(productRepository, adProductRepository, productFeatureRepository, featureRepository)

        given(productFeatureRepository.findTopProductIdsByFeatureNames(setOf("스트릿"), "OUTER", "JACKET", SearchValues.TAG_CANDIDATE_LIMIT))
            .willReturn(listOf(2L, 1L))

        assertEquals(listOf(2L, 1L), finder.findTopProductIdsByFeatures(setOf("스트릿"), Category.OUTER, ClothType.JACKET))
    }

    @Test
    fun `clothType이 카테고리 fallback 값이면 clothType 조건 없이 조회한다`() {
        val finder = ProductFinder(productRepository, adProductRepository, productFeatureRepository, featureRepository)

        given(productFeatureRepository.findTopProductIdsByFeatureNames(setOf("스트릿"), "BOTTOM", null, SearchValues.TAG_CANDIDATE_LIMIT))
            .willReturn(listOf(1L))

        assertEquals(listOf(1L), finder.findTopProductIdsByFeatures(setOf("스트릿"), Category.BOTTOM, ClothType.BOTTOM))
    }

    @Test
    fun `추출 태그가 없으면 feature 기반 후보 조회 쿼리를 날리지 않는다`() {
        val finder = ProductFinder(productRepository, adProductRepository, productFeatureRepository, featureRepository)

        val result = finder.findTopProductIdsByFeatures(emptySet(), null, null)

        assertEquals(emptyList(), result)
        verify(productFeatureRepository, never()).findTopProductIdsByFeatureNames(any(), any(), any(), any())
    }

    @Test
    fun `features 키가 없는 후보만 MySQL로 보충한다`() {
        val finder = ProductFinder(productRepository, adProductRepository, productFeatureRepository, featureRepository)
        val hits = listOf(VectorHit(1L, 0.31, setOf("시크")), VectorHit(2L, 0.30, emptySet()), VectorHit(3L, 0.29, null))

        given(productFeatureRepository.findFeatureNames(listOf(3L))).willReturn(listOf(featureName(3L, "미니멀")))

        val result = finder.featuresOf(hits)

        assertEquals(mapOf(1L to setOf("시크"), 2L to emptySet(), 3L to setOf("미니멀")), result)
    }

    @Test
    fun `모든 후보에 features가 있으면 MySQL을 호출하지 않는다`() {
        val finder = ProductFinder(productRepository, adProductRepository, productFeatureRepository, featureRepository)

        val result = finder.featuresOf(listOf(VectorHit(1L, 0.31, setOf("시크"))))

        assertEquals(mapOf(1L to setOf("시크")), result)
        verify(productFeatureRepository, never()).findFeatureNames(any())
    }

    @Test
    fun `벡터 hit이 없으면 상한 안의 태그 상품을 id순으로 후보로 만든다`() {
        val finder = ProductFinder(productRepository, adProductRepository, productFeatureRepository, featureRepository)
        val products = listOf(product(1L), product(2L))

        given(productFeatureRepository.findTopProductIdsByFeatureNames(setOf("스트릿"), null, null, SearchValues.TAG_CANDIDATE_LIMIT))
            .willReturn(listOf(2L, 1L)) // 겹친 태그 수순
        given(productFeatureRepository.findFeatureNames(listOf(1L, 2L))).willReturn(
            listOf(featureName(2L, "스트릿"), featureName(1L, "스트릿"), featureName(1L, "미니멀"))
        )
        given(productRepository.findAllById(listOf(1L, 2L))).willReturn(products)

        val result = finder.findCandidates(setOf("스트릿"), emptyList(), null, null)

        assertEquals(Candidates(mapOf(2L to setOf("스트릿"), 1L to setOf("스트릿", "미니멀")), products), result)
    }

    @Test
    fun `벡터 hit이 있으면 hit 순서대로 후보를 만들고 태그는 payload에서 쓴다`() {
        val finder = ProductFinder(productRepository, adProductRepository, productFeatureRepository, featureRepository)
        val hits = listOf(VectorHit(3L, 0.4, setOf("시크")), VectorHit(1L, 0.3, emptySet()))

        given(productRepository.findAllById(listOf(3L, 1L))).willReturn(listOf(product(1L), product(3L)))

        val result = finder.findCandidates(setOf("시크"), hits, null, null)

        assertEquals(listOf(3L, 1L), result.products.map { it.id })
        assertEquals(mapOf(3L to setOf("시크"), 1L to emptySet()), result.featuresById)
        verify(productFeatureRepository, never()).findTopProductIdsByFeatureNames(any(), any(), any(), any())
    }

    private fun product(id: Long) = ProductEntity(
        mallId = 1L, price = 1000L, name = "p$id", imageUrl = "products/$id.jpg",
        productLink = "https://www.musinsa.com/products/$id",
        category = Category.BOTTOM, clothType = ClothType.LONG_SKIRT,
    ).apply { this.id = id }

    private fun featureName(id: Long, name: String) = ProductFeatureName(productId = id, feature = name)
}
