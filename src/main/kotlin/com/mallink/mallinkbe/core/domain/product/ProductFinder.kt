package com.mallink.mallinkbe.core.domain.product

import com.mallink.mallinkbe.core.domain.recommend.AdWithProduct
import com.mallink.mallinkbe.core.domain.search.SearchValues
import com.mallink.mallinkbe.core.domain.search.isCategoryFallback
import com.mallink.mallinkbe.storage.db.core.AdProductRepository
import com.mallink.mallinkbe.storage.db.core.FeatureRepository
import com.mallink.mallinkbe.storage.db.core.ProductEntity
import com.mallink.mallinkbe.storage.db.core.ProductFeatureRepository
import com.mallink.mallinkbe.storage.db.core.ProductRepository
import com.mallink.mallinkbe.storage.db.core.enum.Category
import com.mallink.mallinkbe.storage.db.core.enum.ClothType
import com.mallink.mallinkbe.support.VectorHit
import org.springframework.data.domain.PageRequest
import org.springframework.data.domain.Slice
import org.springframework.stereotype.Component

@Component
class ProductFinder(
    private val productRepository: ProductRepository,
    private val adProductRepository: AdProductRepository,
    private val productFeatureRepository: ProductFeatureRepository,
    private val featureRepository: FeatureRepository,
) {
    // 후보 상품과 상품별 태그 조회 — 벡터 hit이 없으면(visualQuery 없음/벡터 검색 실패) 태그를 가진 상품으로 후보 생성
    // category/clothType : 태그 경로 후보 상한을 걸기 전에 랭커와 같은 필터를 SQL에서 먼저 적용
    fun findCandidates(processedFeatures: Set<String>, hits: List<VectorHit>, category: Category?, clothType: ClothType?): Candidates {
        if (hits.isNotEmpty()) {
            return Candidates(featuresOf(hits), findProductsByIds(hits.map { it.productId }))
        }

        // id순 — 랭킹 동점이면 기존처럼 id 오름차순 유지
        val ids = findTopProductIdsByFeatures(processedFeatures, category, clothType).sorted()

        return Candidates(findFeatureNames(ids), findProductsByIds(ids))
    }

    // [#68] feat : 후보 태그는 Qdrant payload 우선, payload에 features가 없는(백필 전) 후보만 MySQL로 보충
    fun featuresOf(hits: List<VectorHit>): Map<Long, Set<String>> {
        val fromPayload = hits.filter { it.features != null }.associate { it.productId to it.features!! }
        val missing = hits.filter { it.features == null }.map { it.productId }

        return fromPayload + findFeatureNames(missing)
    }

    // [#27] fix : 전체 상품 보이게 - id 커서 페이지네이션
    fun findProducts(cursor: Long?, size: Int): Slice<ProductEntity> {
        return productRepository.findByCursor(cursor, PageRequest.of(0, size))
    }

    // 상품 상세 조회
    fun findById(productId: Long): ProductEntity? {
        return productRepository.findById(productId).orElse(null)
    }

    fun findProductsByIds(productIds: List<Long>): List<ProductEntity> {
        val byId = productRepository.findAllById(productIds).associateBy { it.id }
        return productIds.mapNotNull(byId::get) // 요청한 id 순서(유사도순) 유지
    }

    // [#42] feat : 후보 상품들의 feature 이름을 한 번에 조회 (리랭킹용)
    fun findFeatureNames(productIds: List<Long>): Map<Long, Set<String>> {
        if (productIds.isEmpty()) return emptyMap()

        return productFeatureRepository.findFeatureNames(productIds)
            .groupBy({ it.productId }, { it.feature })
            .mapValues { it.value.toSet() }
    }

    // [#42] feat : 추출 태그를 가진 상품 id (폴백 후보군) — 겹친 태그 수 상위 TAG_CANDIDATE_LIMIT개
    // 겹친 태그 "수"로 자르고 랭커는 매칭 "점수" 가중이라 경계에서 드물게 순서가 달라짐 (근거 : TagCandidateLimitTest)
    fun findTopProductIdsByFeatures(processedFeatures: Set<String>, category: Category?, clothType: ClothType?): List<Long> {
        if (processedFeatures.isEmpty()) return emptyList() // 빈 IN () 은 SQL 문법 오류

        return productFeatureRepository.findTopProductIdsByFeatureNames(
            processedFeatures,
            category?.name,
            clothType?.takeUnless(::isCategoryFallback)?.name,
            SearchValues.TAG_CANDIDATE_LIMIT,
        )
    }

    // 광고 상품 가져오기
    fun findAdProducts(): List<AdWithProduct> {
        val adProducts = adProductRepository.findAll()

        val productsById = findProductsByIds(adProducts.map { it.productId })
            .associateBy { it.id }

        return adProducts.mapNotNull { adProduct ->
            productsById[adProduct.productId]
                ?.let { AdWithProduct(adProduct, it) }
        }
    }

    // 광고 추천 : 태그 이름 -> feature id (features 테이블에 없는 이름은 무시)
    fun findFeatureIdsByFeatures(features: Collection<String>): Map<String, Long> {
        if (features.isEmpty()) return emptyMap()

        return featureRepository.findByFeatureIn(features).associate { it.feature to it.id }
    }

    // 광고 추천 : 상품별로 가진 feature들의 가중치 합 — 하나도 없는 상품은 결과에 없음
    fun findAdProductsByFeatures(productIds: List<Long>, weightByFeatureId: Map<Long, Int>): Map<Long, Int> {
        if (productIds.isEmpty() || weightByFeatureId.isEmpty()) return emptyMap() // 빈 IN () 은 SQL 문법 오류

        return productFeatureRepository.findByFeatureIdInAndProductIdIn(weightByFeatureId.keys.toList(), productIds)
            .groupBy { it.productId }
            .mapValues { (_, rows) -> rows.sumOf { weightByFeatureId.getValue(it.featureId) } }
    }

    // ----- SEO -----
    // 사이트맵용 — 전체 상품 (최근 수정 순)
    fun findAllProducts(): List<ProductEntity> {
        return productRepository.findAllByOrderByUpdatedAtDesc()
    }
}