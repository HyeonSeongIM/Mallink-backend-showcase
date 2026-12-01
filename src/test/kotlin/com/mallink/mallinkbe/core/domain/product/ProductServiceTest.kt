package com.mallink.mallinkbe.core.domain.product

import com.mallink.mallinkbe.core.domain.prompt.PromptFinder
import com.mallink.mallinkbe.core.domain.prompt.PromptStore
import com.mallink.mallinkbe.core.domain.recommend.AdRecommender
import com.mallink.mallinkbe.core.domain.recommend.AdWithProduct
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
class ProductServiceTest {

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
    fun `전체 상품 조회 시 ProductFinder가 반환한 Slice를 커서 Page로 변환한다`() {
        val service = service()

        val product = ProductEntity(
            mallId = 1L,
            price = 29000L,
            name = "페미닌 롱 스커트",
            imageUrl = "products/1.jpg",
            productLink = "https://www.musinsa.com/products/1",
            category = Category.BOTTOM,
            clothType = ClothType.LONG_SKIRT,
        )
        val productInfo = ProductInfo(
            productId = product.id,
            mallId = product.mallId,
            productPrice = product.price,
            productName = product.name,
            productImage = "https://cdn.example.com/products/1.jpg",
            productCategory = product.category.name,
            productClothType = product.clothType.name,
        )

        given(productFinder.findProducts(null, 20))
            .willReturn(SliceImpl(listOf(product), PageRequest.of(0, 20), true))
        given(productMapper.toProductInfo(product)).willReturn(productInfo)

        val result = service.getAllProducts(null, 20)

        assertEquals(listOf(productInfo), result.content)
        assertTrue(result.hasNext)
    }

    @Test
    fun `프롬프트-상품 연관 조회 시 PromptFinder의 결과를 그대로 반환한다`() {
        val service = service()

        val response = listOf(
            PromptProductInfo(
                promptId = 1L,
                prompt = "행궁동에서 이쁜 여자들이 입는 치마",
                products = emptyList(),
            )
        )

        given(promptFinder.findRecentPromptProducts()).willReturn(response)

        val result = service.getProductWithPrompt()

        assertEquals(response, result)
    }

    @Test
    fun `상품 상세 조회 시 ProductFinder가 찾은 상품을 ProductDetailInfo로 변환한다`() {
        val service = service()

        val product = ProductEntity(
            mallId = 1L,
            price = 29000L,
            name = "페미닌 롱 스커트",
            imageUrl = "products/1.jpg",
            productLink = "https://www.musinsa.com/products/1",
            category = Category.BOTTOM,
            clothType = ClothType.LONG_SKIRT,
        )
        val productDetailInfo = ProductDetailInfo(
            productId = product.id,
            mallId = product.mallId,
            mallLink = "https://www.musinsa.com",
            productLink = "https://www.musinsa.com/products/1",
            productPrice = product.price,
            productName = product.name,
            productImage = "https://cdn.example.com/products/1.jpg",
            productCategory = product.category.name,
            productClothType = product.clothType.name,
        )

        given(productFinder.findById(1L)).willReturn(product)
        given(productMapper.toProductDetailInfo(product)).willReturn(productDetailInfo)

        val result = service.getProduct(1L)

        assertEquals(productDetailInfo, result)
    }

    @Test
    fun `존재하지 않는 상품을 조회하면 NOT_FOUND_DATA 예외를 던진다`() {
        val service = service()

        given(productFinder.findById(999L)).willReturn(null)

        val exception = assertFailsWith<CoreException> { service.getProduct(999L) }
        assertEquals(ErrorType.NOT_FOUND_DATA, exception.errorType)
    }

    private fun service() = ProductService(productFinder, productMapper, promptFinder)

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
