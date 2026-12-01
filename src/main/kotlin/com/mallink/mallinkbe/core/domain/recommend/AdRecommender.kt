package com.mallink.mallinkbe.core.domain.recommend

import com.mallink.mallinkbe.core.domain.product.ProductFinder
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Component

// [#74] feat : 광고 피드 추천 — Mallink-consumer가 Redis에 적재한 사용자 최근 검색 태그 queue로 광고 정렬
// 광고가 가진 태그들의 queue 등장 횟수 합 desc -> 같으면 기존 광고 순서 (안정 정렬)
@Component
class AdRecommender(
    private val productRedis: ProductUseRedis,
    private val productFinder: ProductFinder,
) {
    private val log: Logger = LoggerFactory.getLogger(javaClass)

    // Redis 실패/타임아웃이면 기존 광고 순서 (피드를 막지 않음)
    fun recommend(userId: Long?, ads: List<AdWithProduct>): List<AdWithProduct> {
        // 0) 비로그인 사용자 및 광고 상품이 없을 때 일반적으로 등록되어 있는 광고 상품들 반환
        if (userId == null || ads.isEmpty()) return ads

        // 1) userId의 최근 검색 태그 queue Redis에서 추출 (같은 태그가 여러 번 = 여러 번 검색)
        val tags = try {
            productRedis.getFeaturesByUser(userId)
        } catch (e: Exception) {
            log.warn("[광고 추천] Redis 조회 실패, 기본 광고 순서로 대체 : userId={}, {}", userId, e.message)
            return ads
        }
        if (tags.isEmpty()) {
            log.info("[광고 추천] 최근 검색 태그 없음, 기본 광고 순서 : userId={}", userId)
            return ads
        }
        val countByTag = tags.groupingBy { it }.eachCount()
        log.info("[광고 추천] Redis 데이터 추출 : userId={}, queue={}, 태그별 횟수={}", userId, tags, countByTag)

        // 2) 태그 이름 -> 피쳐 id, 피쳐별 가중치 = 그 태그의 등장 횟수
        val featureIdByName = productFinder.findFeatureIdsByFeatures(countByTag.keys)
        if (featureIdByName.isEmpty()) { // features 테이블에 없는 태그뿐
            log.info("[광고 추천] 등록된 태그 없음, 기본 광고 순서 : userId={}, 최근 태그={}", userId, countByTag.keys)
            return ads
        }
        val weightByFeatureId = featureIdByName.entries.associate { (name, id) -> id to countByTag.getValue(name) }
        log.info("[광고 추천] 피쳐 가중치 : userId={}, {}", userId, weightByFeatureId)

        // 3) 광고 상품별 가진 피쳐들의 가중치 합 (DB 검색)
        val scoreByProduct = productFinder.findAdProductsByFeatures(
            ads.map { it.product.id },
            weightByFeatureId
        )
        log.info("[광고 추천] 광고별 가중치 합 : userId={}, {}", userId, scoreByProduct)

        // 4) 겹치는 광고만, 가중치 합 높은 순 (같으면 기존 순서, 안정 정렬)
        val rankedProducts = ads
            .filter { it.product.id in scoreByProduct }
            .sortedByDescending { scoreByProduct.getValue(it.product.id) }

        log.info("[광고 추천] 랭킹 후 광고 상품 추출 : userId={}, ids={}", userId, rankedProducts.map { it.product.id })

        return rankedProducts.ifEmpty { ads } // 맞는 광고가 없으면 피드가 비지 않게 전체 광고
    }

    companion object {
        fun userKey(userId: Long) = "user:$userId:tags" // consumer SearchStore.key
    }
}
