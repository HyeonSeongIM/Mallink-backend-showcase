package com.mallink.mallinkbe.core.domain.recommend

import com.mallink.mallinkbe.core.domain.product.ProductFinder
import com.mallink.mallinkbe.core.domain.product.ProductMapper
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import java.util.*

@Service
class AdService(
    private val productFinder: ProductFinder,
    private val productMapper: ProductMapper,
    private val adRecommender: AdRecommender,
) {
    private val log: Logger = LoggerFactory.getLogger(javaClass)

    // 광고 상품 조회 — AdRecommender 추천 순서로 반환, 피드 조회마다 recommendId 발급 (광고 클릭 이벤트와 조인용)
    fun getAdProducts(userId: Long?): AdFeed {
        val recommendId = UUID.randomUUID().toString()

        // 광고 목록 자체를 못 가져오면 보여줄 게 없음 — 실패 로그 남기고 그대로 에러 응답
        val ads = try {
            productFinder.findAdProducts()
        } catch (e: Exception) {
            log.error("[광고 피드] 광고 상품 조회 실패 : userId={}, recommendId={}", userId, recommendId, e)
            throw e
        }

        // 추천(Redis·태그 DB 조회) 실패는 피드를 막지 않음 — 실패 로그 남기고 기본 광고 순서
        val products = try {
            adRecommender.recommend(userId, ads)
        } catch (e: Exception) {
            log.error("[광고 피드] 추천 실패, 기본 광고 순서로 대체 : userId={}, recommendId={}", userId, recommendId, e)
            ads
        }
        log.info("[광고 피드] userId={}, recommendId={}, {}개, ids={}", userId, recommendId, products.size, products.map { it.product.id })

        return AdFeed(recommendId, products.map { productMapper.toAdProduct(it.adProduct, it.product) })
    }
}
