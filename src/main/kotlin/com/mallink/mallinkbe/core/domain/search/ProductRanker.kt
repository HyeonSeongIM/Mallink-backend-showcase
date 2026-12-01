package com.mallink.mallinkbe.core.domain.search

import com.mallink.mallinkbe.storage.db.core.ProductEntity
import com.mallink.mallinkbe.storage.db.core.enum.Category
import com.mallink.mallinkbe.storage.db.core.enum.ClothType
import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Component

// 애매한 매칭(0.74)이 확실한 매칭(0.91)과 같은 영향력을 갖지 않게 매칭 점수로 가중한 커버리지 (0~1)
// 검색 랭킹과 광고 피드 추천(AdRecommender)이 같이 씀
fun featureScore(features: Set<String>, tagScores: Map<String, Double>): Double {
    val total = tagScores.values.sum()
    return if (total == 0.0) 0.0 else features.sumOf { tagScores[it] ?: 0.0 } / total
}

// [#42] feat : 벡터 후보군을 category/clothType으로 거르고 추출 태그로 재정렬
// [#68] refactor : final = α·vecNorm + β·featureScore — 태그가 하나도 안 겹쳐도 제외하지 않음 (매칭이 틀려도 형태가 비슷한 옷은 남김)
// vectorScore : 원본 벡터 유사도 (태그 경로면 null), tagScore : 매칭 점수 가중 커버리지 — 피처 로그(학습용)에 그대로 남김
data class RankedProduct(val product: ProductEntity, val vectorScore: Double?, val tagScore: Double)

@Component
class ProductRanker(
    @Value("\${search.rank.alpha:0.5}") private val alpha: Double = 0.5,
    @Value("\${search.rank.beta:0.5}") private val beta: Double = 0.5,
) {

    fun rank(
        candidates: List<ProductEntity>,     // 유사도순
        vectorScores: Map<Long, Double>,     // 없으면 vecNorm 0 (태그 경로)
        featuresById: Map<Long, Set<String>>,
        tagScores: Map<String, Double>,      // canonical -> 매칭 점수
        category: Category?,
        clothType: ClothType?,
    ): List<RankedProduct> {
        val filtered = candidates
            .filter { category == null || it.category == category }
            .filter { clothType == null || isCategoryFallback(clothType) || it.clothType == clothType }

        // 임베딩 유사도는 좁은 구간에 몰려서 후보 집합 안에서 min-max로 0~1로 편다
        val scores = filtered.mapNotNull { vectorScores[it.id] }
        val min = scores.minOrNull() ?: 0.0
        val max = scores.maxOrNull() ?: 0.0

        return filtered
            .map { product ->
                val vecNorm = vectorScores[product.id]?.let { if (max == min) 1.0 else (it - min) / (max - min) } ?: 0.0
                val featureScore = featureScore(featuresById[product.id].orEmpty(), tagScores)
                RankedProduct(product, vectorScores[product.id], featureScore) to
                    alpha * vecNorm + beta * featureScore
            }
            .sortedByDescending { (_, score) -> score } // 안정 정렬 — 동점이면 유사도순 유지
            .map { (ranked, _) -> ranked }
    }

}

// "바지"처럼 품목을 특정 못 하면 clothType이 BOTTOM 같은 카테고리 값으로 옴 — 상품은 구체 품목으로 저장돼 있어 정확 일치로는 다 걸러짐
// 랭커 필터와 태그 후보 SQL(ProductFinder)이 같은 규칙을 씀
fun isCategoryFallback(clothType: ClothType): Boolean =
    Category.entries.any { it.name == clothType.name }
