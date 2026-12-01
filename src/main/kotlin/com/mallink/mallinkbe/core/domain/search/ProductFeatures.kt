package com.mallink.mallinkbe.core.domain.search

// canonical == null : 매칭 실패 (분석 시 미매핑 raw 집계에 사용)
data class FeatureMapping(
    val raw: String,
    val canonical: String? = null,
    val score: Double? = null, // /match top-1 코사인 점수 (임계값 미만이어도 기록)
)

data class ProductFeatures(
    val mappings: List<FeatureMapping> = emptyList()
) {
    val processedFeatures: List<String>
        get() = mappings.mapNotNull { it.canonical }.distinct()

    // [#68] 랭킹 가중치 — 같은 canonical은 최대 점수 하나만 (raw 두 개가 같은 태그로 가도 두 번 세지 않음), 점수 없으면 확정 매칭(1.0)
    val tagScores: Map<String, Double>
        get() = mappings.filter { it.canonical != null }
            .groupBy({ it.canonical!! }, { it.score ?: 1.0 })
            .mapValues { it.value.max() }
}
