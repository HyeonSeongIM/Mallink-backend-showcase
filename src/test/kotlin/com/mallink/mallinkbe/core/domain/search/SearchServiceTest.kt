package com.mallink.mallinkbe.core.domain.search

import com.mallink.mallinkbe.core.domain.prompt.PromptFinder
import com.mallink.mallinkbe.core.domain.prompt.PromptStore
import com.mallink.mallinkbe.core.domain.recommend.AdRecommender
import com.mallink.mallinkbe.core.domain.recommend.AdWithProduct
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
import com.mallink.mallinkbe.core.domain.product.Candidates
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
class SearchServiceTest {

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
    fun `visualQuery가 없으면 벡터 검색 없이 추출 태그를 가진 상품을 태그 점수순으로 반환하고 이력을 저장한다`() {
        val text = "학교에서 흔히 입는 데일리 티셔츠"
        val productJson = ProductJson(category = Category.TOP, clothType = null, rawFeatures = listOf("학교"), visualQuery = null)
        val oneTag = product(1L, Category.TOP, ClothType.T_SHIRT)    // 태그 1/2
        val pants = product(2L, Category.BOTTOM, ClothType.SLACKS)   // category 다름 → 제거
        val twoTags = product(3L, Category.TOP, ClothType.T_SHIRT)   // 태그 2/2
        val featuresById = mapOf(
            1L to setOf("데일리"),
            2L to setOf("데일리", "캐주얼"),
            3L to setOf("데일리", "캐주얼"),
        )

        given(productHandler.textToJson(text)).willReturn(productJson)
        given(featureMatcher.match(FeatureMatcher.ngrams(text))).willReturn(tags("데일리", "캐주얼"))
        given(productMatcher.match(null, productJson.category, productJson.clothType)).willReturn(emptyList())
        given(productFinder.findCandidates(setOf("데일리", "캐주얼"), emptyList(), productJson.category, productJson.clothType)).willReturn(Candidates(featuresById, listOf(oneTag, pants, twoTags)))
        given(productMapper.toProductInfo(any())).willAnswer { info(it.getArgument(0)) }

        val result = service().searchProductsByEmbedding(text, 1L).products

        assertEquals(listOf(info(twoTags), info(oneTag)), result)
        verify(promptStore).save(text, listOf(3L, 1L))
    }

    @Test
    fun `visualQuery가 공백이면 폴백하고 추출 태그를 가진 상품이 없으면 빈 결과를 반환한다`() {
        val text = "학교에서 흔히 입는 옷"
        val productJson = ProductJson(category = null, clothType = null, rawFeatures = listOf("학교"), visualQuery = " ")

        given(productHandler.textToJson(text)).willReturn(productJson)
        given(featureMatcher.match(FeatureMatcher.ngrams(text))).willReturn(tags("데일리"))
        given(productMatcher.match(" ", productJson.category, productJson.clothType)).willReturn(emptyList())
        given(productFinder.findCandidates(setOf("데일리"), emptyList(), productJson.category, productJson.clothType)).willReturn(Candidates(emptyMap(), emptyList()))

        val result = service().searchProductsByEmbedding(text, 1L).products

        assertEquals(emptyList(), result)
        verify(promptStore, never()).save(any(), any())
    }

    @Test
    fun `벡터 후보군을 category와 clothType으로 거르고 태그가 안 겹치는 후보도 뒤에 남긴다`() {
        val text = "홍대에서 입는 블랙 레더 자켓"
        val productJson = ProductJson(
            category = Category.OUTER,
            clothType = ClothType.LEATHER_JACKET,
            rawFeatures = listOf("홍대"),
            visualQuery = "black leather jacket",
        )
        val hits = listOf(hit(1L, "스트릿", "빈티지"), hit(2L, "스트릿", "빈티지"), hit(3L, "스트릿"), hit(4L, "미니멀"), hit(5L, "스트릿", "빈티지"))
        val ids = hits.map { it.productId }
        val pants = product(1L, Category.BOTTOM, ClothType.SLACKS)          // category 다름 → 제거
        val jacket = product(2L, Category.OUTER, ClothType.JACKET)          // clothType 다름 → 제거
        val oneTag = product(3L, Category.OUTER, ClothType.LEATHER_JACKET)  // 태그 1/2
        val noTag = product(4L, Category.OUTER, ClothType.LEATHER_JACKET)   // 태그 0/2 → 남지만 맨 뒤
        val twoTags = product(5L, Category.OUTER, ClothType.LEATHER_JACKET) // 태그 2/2

        given(productHandler.textToJson(text)).willReturn(productJson)
        given(productMatcher.match("black leather jacket", productJson.category, productJson.clothType)).willReturn(hits)
        given(featureMatcher.match(FeatureMatcher.ngrams(text))).willReturn(tags("스트릿", "빈티지"))
        given(productFinder.findCandidates(setOf("스트릿", "빈티지"), hits, productJson.category, productJson.clothType))
            .willReturn(Candidates(hits.associate { it.productId to it.features!! }, listOf(pants, jacket, oneTag, noTag, twoTags)))
        given(productMapper.toProductInfo(any())).willAnswer { info(it.getArgument(0)) }

        val result = service().searchProductsByEmbedding(text, 1L).products

        assertEquals(listOf(info(twoTags), info(oneTag), info(noTag)), result)
        verify(promptStore).save(text, listOf(5L, 3L, 4L))
    }

    // LLM이 고른 세부 품목(SLIM_PANTS)에 상품이 없으면 0개 대신 같은 category 상품을 보여준다
    @Test
    fun `clothType 결과가 0개면 category만으로 다시 검색한다`() {
        val text = "슬림 팬츠"
        val productJson = ProductJson(Category.BOTTOM, ClothType.SLIM_PANTS, emptyList(), "slim pants")
        val hits = listOf(hit(1L))
        val slacks = product(1L, Category.BOTTOM, ClothType.SLACKS)

        given(productHandler.textToJson(text)).willReturn(productJson)
        given(featureMatcher.match(FeatureMatcher.ngrams(text))).willReturn(ProductFeatures())
        given(productMatcher.match("slim pants", Category.BOTTOM, ClothType.SLIM_PANTS)).willReturn(emptyList())
        given(productFinder.findCandidates(emptySet(), emptyList(), Category.BOTTOM, ClothType.SLIM_PANTS)).willReturn(Candidates(emptyMap(), emptyList()))
        given(productMatcher.match("slim pants", Category.BOTTOM, null)).willReturn(hits)
        given(productFinder.findCandidates(emptySet(), hits, Category.BOTTOM, null)).willReturn(Candidates(mapOf(1L to emptySet()), listOf(slacks)))
        given(productMapper.toProductInfo(any())).willAnswer { info(it.getArgument(0)) }

        val result = service().searchProductsByEmbedding(text, 1L).products

        assertEquals(listOf(info(slacks)), result)
    }

    @Test
    fun `정렬 결과는 최대 20개만 반환한다`() {
        val text = "스트릿 블랙 자켓"
        val productJson = ProductJson(
            category = null,
            clothType = null,
            rawFeatures = listOf("스트릿"),
            visualQuery = "black jacket",
        )
        val hits = (1L..25L).map { hit(it, "스트릿") }
        val ids = hits.map { it.productId }
        val products = ids.map { product(it, Category.OUTER, ClothType.JACKET) }

        given(productHandler.textToJson(text)).willReturn(productJson)
        given(productMatcher.match("black jacket", productJson.category, productJson.clothType)).willReturn(hits)
        given(featureMatcher.match(FeatureMatcher.ngrams(text))).willReturn(tags("스트릿"))
        given(productFinder.findCandidates(setOf("스트릿"), hits, productJson.category, productJson.clothType)).willReturn(Candidates(ids.associateWith { setOf("스트릿") }, products))
        given(productMapper.toProductInfo(any())).willAnswer { info(it.getArgument(0)) }

        val result = service().searchProductsByEmbedding(text, 1L).products

        assertEquals(products.take(20).map(::info), result)
    }

    @Test
    fun `Qdrant가 실패해도 태그 경로로 결과를 반환한다`() {
        val text = "스트릿 블랙 레더 자켓"
        val productJson = ProductJson(Category.OUTER, ClothType.LEATHER_JACKET, listOf("스트릿"), "black leather jacket")
        val jacket = product(1L, Category.OUTER, ClothType.LEATHER_JACKET)

        given(productHandler.textToJson(text)).willReturn(productJson)
        given(featureMatcher.match(FeatureMatcher.ngrams(text))).willReturn(tags("스트릿"))
        given(productMatcher.match("black leather jacket", productJson.category, productJson.clothType)).willThrow(IllegalStateException("임베딩 서버 실패"))
        given(productFinder.findCandidates(setOf("스트릿"), emptyList(), productJson.category, productJson.clothType)).willReturn(Candidates(mapOf(1L to setOf("스트릿")), listOf(jacket)))
        given(productMapper.toProductInfo(any())).willAnswer { info(it.getArgument(0)) }

        val result = service().searchProductsByEmbedding(text, 1L).products

        assertEquals(listOf(info(jacket)), result)
    }

    @Test
    fun `match가 실패하면 LLM 키워드를 태그로 쓰지 않고 벡터 후보만으로 반환한다`() {
        val text = "시크한 블랙 자켓"
        val productJson = ProductJson(Category.OUTER, ClothType.JACKET, listOf("시크"), "black jacket")
        val hits = listOf(hit(1L), hit(2L, "시크"))
        val plain = product(1L, Category.OUTER, ClothType.JACKET)
        val chic = product(2L, Category.OUTER, ClothType.JACKET)

        given(productHandler.textToJson(text)).willReturn(productJson)
        given(featureMatcher.match(FeatureMatcher.ngrams(text))).willThrow(IllegalStateException("match 서버 실패"))
        given(productMatcher.match("black jacket", productJson.category, productJson.clothType)).willReturn(hits)
        given(productFinder.findCandidates(emptySet(), hits, productJson.category, productJson.clothType)).willReturn(Candidates(mapOf(1L to emptySet(), 2L to setOf("시크")), listOf(plain, chic)))
        given(productMapper.toProductInfo(any())).willAnswer { info(it.getArgument(0)) }

        val result = service().searchProductsByEmbedding(text, 1L).products

        assertEquals(setOf(info(chic), info(plain)), result.toSet())
        val captor = argumentCaptor<SearchLog>()
        verify(eventPublisher).publishSearch(any(), captor.capture())
        assertEquals(emptyList(), captor.firstValue.mappings)
    }

    @Test
    fun `상품 변환에 실패하면 프롬프트 매칭 이력 이벤트를 발행하지 않는다`() {
        val text = "블랙 자켓"
        val productJson = ProductJson(
            category = Category.OUTER,
            clothType = ClothType.JACKET,
            rawFeatures = emptyList(),
            visualQuery = "black jacket",
        )
        val hits = listOf(hit(1L, "스트릿"))
        val product = product(1L, Category.OUTER, ClothType.JACKET)

        given(productHandler.textToJson(text)).willReturn(productJson)
        given(productMatcher.match("black jacket", productJson.category, productJson.clothType)).willReturn(hits)
        given(featureMatcher.match(FeatureMatcher.ngrams(text))).willReturn(tags("스트릿"))
        given(productFinder.findCandidates(setOf("스트릿"), hits, productJson.category, productJson.clothType)).willReturn(Candidates(mapOf(1L to setOf("스트릿")), listOf(product)))
        given(productMapper.toProductInfo(product)).willThrow(IllegalStateException("매핑 실패"))

        assertFailsWith<IllegalStateException> { service().searchProductsByEmbedding(text, 1L) }
        verify(promptStore, never()).save(any(), any())
    }

    // ----- 검색 로그 -----

    @Test
    fun `검색이 끝나면 단계별 변형 결과를 담은 검색 로그를 한 번 발행한다`() {
        val text = "홍대에서 입는 블랙 자켓"
        val productJson = ProductJson(Category.OUTER, ClothType.JACKET, listOf("홍대", "학교"), "black jacket")
        val mappings = listOf(FeatureMapping("홍대", "스트릿", 0.9), FeatureMapping("학교", null, 0.4))
        val hits = listOf(hit(1L, "스트릿"), hit(2L))
        val jacket = product(1L, Category.OUTER, ClothType.JACKET)

        given(productHandler.textToJson(text)).willReturn(productJson)
        given(featureMatcher.match(FeatureMatcher.ngrams(text))).willReturn(ProductFeatures(mappings))
        given(productMatcher.match("black jacket", productJson.category, productJson.clothType)).willReturn(hits)
        given(productFinder.findCandidates(setOf("스트릿"), hits, productJson.category, productJson.clothType)).willReturn(Candidates(mapOf(1L to setOf("스트릿"), 2L to emptySet()), listOf(jacket)))
        given(productMapper.toProductInfo(any())).willAnswer { info(it.getArgument(0)) }

        val result = service().searchProductsByEmbedding(text, 7L)

        val captor = argumentCaptor<SearchLog>()
        verify(eventPublisher).publishSearch(eq(result.searchId), captor.capture()) // 응답 searchId == 검색 로그 eventId
        val log = captor.firstValue
        assertEquals(7L, log.userId)
        assertEquals(text, log.text)
        assertEquals(productJson, log.parsed)
        assertEquals(mappings, log.mappings)
        assertEquals(2, log.candidateCount)
        assertEquals(listOf(1L), log.resultIds)
    }

    @Test
    fun `추출 단계에서 실패하면 검색 로그를 발행하지 않고 원래 예외를 그대로 던진다`() {
        val text = "블랙 자켓"
        val failure = IllegalStateException("LLM 호출 실패 (500)")

        given(productHandler.textToJson(text)).willThrow(failure)

        val error = assertFailsWith<IllegalStateException> { service().searchProductsByEmbedding(text, 7L) }

        assertEquals(failure, error)
        verify(eventPublisher, never()).publishSearch(any(), any())
    }

    @Test
    fun `후보 조회 단계에서 실패하면 검색 로그를 발행하지 않는다`() {
        val text = "홍대에서 입는 블랙 자켓"
        val productJson = ProductJson(Category.OUTER, ClothType.JACKET, listOf("홍대"), "black jacket")
        val hits = listOf(hit(1L, "스트릿"))

        given(productHandler.textToJson(text)).willReturn(productJson)
        given(featureMatcher.match(FeatureMatcher.ngrams(text))).willReturn(tags("스트릿"))
        given(productMatcher.match("black jacket", productJson.category, productJson.clothType)).willReturn(hits)
        given(productFinder.findCandidates(setOf("스트릿"), hits, productJson.category, productJson.clothType)).willThrow(IllegalStateException("DB 실패"))

        assertFailsWith<IllegalStateException> { service().searchProductsByEmbedding(text, 7L) }
        verify(eventPublisher, never()).publishSearch(any(), any())
    }

    // SearchMatcher는 실제 객체 (하위 매처만 목) — 매칭 fallback이 랭킹까지 이어지는지 함께 검증
    private fun service() = SearchService(
        productHandler, SearchMatcher(featureMatcher, productMatcher), productFinder, productMapper,
        ProductRanker(), promptStore, eventPublisher,
    )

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
