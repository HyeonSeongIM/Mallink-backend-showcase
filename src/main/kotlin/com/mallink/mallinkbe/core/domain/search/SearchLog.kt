package com.mallink.mallinkbe.core.domain.search

// 성공한 검색 1건의 단계별 변형 결과
data class SearchLog(
    val userId: Long,
    val text: String,
    val latencyMs: Long,
    val parsed: ProductJson,
    val mappings: List<FeatureMapping>,
    val candidateCount: Int,
    val resultIds: List<Long>,
)
