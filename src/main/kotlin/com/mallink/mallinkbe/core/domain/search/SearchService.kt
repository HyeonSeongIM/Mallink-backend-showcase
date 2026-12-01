package com.mallink.mallinkbe.core.domain.search

import com.mallink.mallinkbe.core.api.v1.response.ProductInfo
import com.mallink.mallinkbe.core.domain.product.ProductFinder
import com.mallink.mallinkbe.core.domain.product.ProductMapper
import com.mallink.mallinkbe.core.domain.prompt.PromptStore
import com.mallink.mallinkbe.storage.db.core.ProductEntity
import com.mallink.mallinkbe.support.EventPublisher
import com.mallink.mallinkbe.support.VectorHit
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import java.util.*

@Service
class SearchService(
    private val productHandler: ProductHandler,
    private val searchMatcher: SearchMatcher,
    private val productFinder: ProductFinder,
    private val productMapper: ProductMapper,
    private val productRanker: ProductRanker,
    private val promptStore: PromptStore,
    private val eventPublisher: EventPublisher,
) {
    private val log: Logger = LoggerFactory.getLogger(javaClass)

    // [#42] feat : 시각 속성은 CLIP 벡터 검색으로 후보군을 만들고, 맥락 태그로 후보군 안에서 재정렬
    fun searchProductsByEmbedding(text: String, userId: Long): SearchResult {

        val searchId = UUID.randomUUID().toString()

        val start = System.currentTimeMillis() // 시작 시간
        log.info("[검색] 시작 : userId={}, text={}", userId, text)

        return SearchResult(searchId, search(text, userId, searchId, start))
    }

    // 검색 로그는 성공한 검색만 분석 대상 — 끝까지 성공했을 때만 발행 (실패는 예외 로그로 확인)
    private fun search(text: String, userId: Long, searchId: String, start: Long): List<ProductInfo> {

        // LLM 호출 -> 텍스트 JSON화 -> visualQuery와 rawFeatures 생성
        val parsedJson = productHandler.textToJson(text) //category, clothType, features, visualQuery
        log.info("[검색] 1. LLM 파싱 완료 ({}ms) : {}", System.currentTimeMillis() - start, parsedJson)

        // 세부 품목(SLIM_PANTS 등)에 맞는 상품이 없으면 0개 대신 같은 category 안에서 다시 찾음
        // ponytail: 재검색 때 태그 매칭도 다시 호출 — 지연이 문제 되면 featureMatched 재사용
        var retrieved = retrieve(text, parsedJson, start)
        if (retrieved.products.isEmpty() && parsedJson.clothType?.let { !isCategoryFallback(it) } == true) {
            log.info("[검색] clothType={} 결과 0개 → category만으로 재검색", parsedJson.clothType)
            retrieved = retrieve(text, parsedJson.copy(clothType = null), start)
        }
        val (featureMatched, productMatched, products) = retrieved
        val resultIds = products.map { it.id }

        val productInfoList = products.map(productMapper::toProductInfo)

        if (products.isNotEmpty()) {
            promptStore.save(text, resultIds) // 프롬프트-상품 매칭 이력 저장
        }

        val latencyMs = System.currentTimeMillis() - start
        val eventId = eventPublisher.publishSearch(
            searchId,
            SearchLog(userId, text, latencyMs, parsedJson, featureMatched.mappings, productMatched.size, resultIds)
        )
        log.info("[검색] 완료 ({}ms) : eventId={}", latencyMs, eventId)

        return productInfoList
    }

    // 2~4단계 : 태그 매칭 + 벡터 검색 → 후보 조회 → 랭킹
    private fun retrieve(text: String, parsedJson: ProductJson, start: Long): Retrieved {
        val (featureMatched, productMatched) = searchMatcher.match(text, parsedJson) // ProductFeatures, List<VectorHit>
        log.info(
            "[검색] 2. 태그 매칭 + 벡터 검색 완료 ({}ms) : processedFeatures={}, 후보 {}개",
            System.currentTimeMillis() - start,
            featureMatched.processedFeatures,
            productMatched.size
        )

        val (featuresById, candidates) = productFinder.findCandidates(
            featureMatched.processedFeatures.toSet(),
            productMatched,
            parsedJson.category,
            parsedJson.clothType,
        ) // Map<Long, Set<String>>, List<ProductEntity>

        log.info(
            "[검색] 3. 후보 상품 조회 완료 ({}ms) : 상품 {}개, feature 보유 {}개",
            System.currentTimeMillis() - start,
            candidates.size,
            featuresById.size
        )

        // 상품군 랭크 알고리즘
        val ranked = productRanker.rank(
            candidates,
            productMatched.associate { it.productId to it.score },
            featuresById,
            featureMatched.tagScores,
            parsedJson.category,
            parsedJson.clothType,
        ).take(SearchValues.RESULT_LIMIT) // List<RankedProduct>
        val products = ranked.map { it.product }

        log.info(
            "[검색] 4. 랭킹 완료 ({}ms) : 결과 {}개, ids={}",
            System.currentTimeMillis() - start,
            products.size,
            products.map { it.id }
        )

        return Retrieved(featureMatched, productMatched, products)
    }

    private data class Retrieved(val featureMatched: ProductFeatures, val productMatched: List<VectorHit>, val products: List<ProductEntity>)
}
