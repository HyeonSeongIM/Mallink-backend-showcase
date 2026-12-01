package com.mallink.mallinkbe.core.domain.recommend

import com.mallink.mallinkbe.core.domain.prompt.PromptFinder
import com.mallink.mallinkbe.core.domain.prompt.PromptStore
import com.mallink.mallinkbe.core.domain.search.FeatureMapping
import com.mallink.mallinkbe.core.domain.search.FeatureMatcher
import com.mallink.mallinkbe.core.domain.search.ProductFeatures
import com.mallink.mallinkbe.core.domain.search.ProductHandler
import com.mallink.mallinkbe.core.domain.search.ProductJson
import com.mallink.mallinkbe.core.domain.search.ProductMatcher
import com.mallink.mallinkbe.core.domain.search.ProductRanker
import com.mallink.mallinkbe.core.domain.search.SearchLog
import com.mallink.mallinkbe.core.domain.search.SearchMatcher
import com.mallink.mallinkbe.support.EventPublisher
import com.mallink.mallinkbe.support.VectorHit
import com.mallink.mallinkbe.core.api.v1.response.AdProductResponse
import com.mallink.mallinkbe.core.api.v1.response.ProductDetailInfo
import com.mallink.mallinkbe.core.api.v1.response.ProductInfo
import com.mallink.mallinkbe.core.api.v1.response.PromptProductInfo
import com.mallink.mallinkbe.storage.db.core.AdProductEntity
import com.mallink.mallinkbe.storage.db.core.ProductEntity
import com.mallink.mallinkbe.storage.db.core.enum.Category
import com.mallink.mallinkbe.storage.db.core.enum.ClothType
import com.mallink.mallinkbe.support.error.CoreException
import com.mallink.mallinkbe.support.error.ErrorType
import com.mallink.mallinkbe.core.domain.product.ProductFinder
import com.mallink.mallinkbe.core.domain.product.ProductMapper
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.mockito.BDDMockito.given
import org.mockito.Mock
import org.mockito.junit.jupiter.MockitoExtension
import org.mockito.kotlin.any
import org.mockito.kotlin.argumentCaptor
import org.mockito.kotlin.eq
import org.mockito.kotlin.never
import org.mockito.kotlin.verify
import org.springframework.data.domain.PageRequest
import org.springframework.data.domain.SliceImpl
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.test.assertFailsWith

@ExtendWith(MockitoExtension::class)
class AdServiceTest {

    @Mock
    lateinit var productHandler: ProductHandler

    @Mock
    lateinit var featureMatcher: FeatureMatcher

    @Mock
    lateinit var productFinder: ProductFinder

    @Mock
    lateinit var productMatcher: ProductMatcher

    @Mock
    lateinit var productMapper: ProductMapper

    @Mock
    lateinit var promptFinder: PromptFinder

    @Mock
    lateinit var promptStore: PromptStore

    @Mock
    lateinit var eventPublisher: EventPublisher

    @Mock
    lateinit var adRecommender: AdRecommender

    @Test
    fun `광고 상품 조회 시 AdRecommender가 정한 순서로 ProductMapper 변환한다`() {
        val service = service()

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
        val response = AdProductResponse(
            productId = 1L,
            prompt = "prompt-1",
            mallId = 1L,
            productName = "페미닌 롱 스커트",
            productPrice = 29000L,
            productImage = "https://cdn.example.com/products/1.jpg",
            productLink = "https://www.musinsa.com/products/1",
            productCategory = Category.BOTTOM.name,
            productClothType = ClothType.LONG_SKIRT.name,
        )

        val other = product(2L, Category.TOP, ClothType.T_SHIRT)
        val otherAd = AdProductEntity(productId = 2L, prompt = "prompt-2")
        val ads = listOf(AdWithProduct(liveAd, product), AdWithProduct(otherAd, other))

        given(productFinder.findAdProducts()).willReturn(ads)
        given(adRecommender.recommend(7L, ads)).willReturn(ads.reversed())
        given(productMapper.toAdProduct(liveAd, product)).willReturn(response)
        given(productMapper.toAdProduct(otherAd, other)).willReturn(adResponse(other))

        val result = service.getAdProducts(7L)

        assertEquals(listOf(adResponse(other), response), result.products)
    }

    // 추천 중 DB 조회 등이 실패해도 피드는 기본 광고 순서로 내려감 (실패는 로그로)
    @Test
    fun `광고 추천이 실패하면 기본 광고 순서로 반환한다`() {
        val service = service()
        val first = product(1L, Category.TOP, ClothType.T_SHIRT)
        val second = product(2L, Category.TOP, ClothType.T_SHIRT)
        val ads = listOf(AdWithProduct(AdProductEntity(productId = 1L, prompt = "p-1"), first), AdWithProduct(AdProductEntity(productId = 2L, prompt = "p-2"), second))

        given(productFinder.findAdProducts()).willReturn(ads)
        given(adRecommender.recommend(7L, ads)).willThrow(IllegalStateException("DB down"))
        given(productMapper.toAdProduct(any(), any())).willAnswer { adResponse(it.getArgument(1)) }

        val result = service.getAdProducts(7L)

        assertEquals(listOf(adResponse(first), adResponse(second)), result.products)
    }

    // ----- [#42][#68] 하이브리드 검색 -----

    private fun service() = AdService(productFinder, productMapper, adRecommender)

    // 벡터 점수는 같게 두고(vecNorm 1) 태그로만 순위가 갈리게 함
    private fun hit(id: Long, vararg features: String) = VectorHit(id, 0.5, features.toSet())

    // raw == canonical인 매칭 결과 (검색 로직은 canonical만 쓰므로 raw 값은 무관)
    private fun tags(vararg canonicals: String) = ProductFeatures(canonicals.map { FeatureMapping(it, it) })


    private fun adResponse(product: ProductEntity) = AdProductResponse(
        product.id, "prompt-${product.id}", product.mallId, product.name, product.price,
        product.imageUrl, product.productLink, product.category.name, product.clothType.name,
    )

    private fun product(id: Long, category: Category, clothType: ClothType) = ProductEntity(
        mallId = 1L,
        price = 10000L,
        name = "상품-$id",
        imageUrl = "products/$id.jpg",
        productLink = "https://www.musinsa.com/products/$id",
        category = category,
        clothType = clothType,
    ).apply { this.id = id }

    private fun info(product: ProductEntity) = ProductInfo(
        productId = product.id,
        mallId = product.mallId,
        productPrice = product.price,
        productName = product.name,
        productImage = product.imageUrl,
        productCategory = product.category.name,
        productClothType = product.clothType.name,
    )
}
