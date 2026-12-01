package com.mallink.mallinkbe.core.domain.search

// [#40] feat : 검색어 -> JSON 변환 결과 비동기 적재용 이벤트
data class ProductSearchTextEvent(
    val text: String,
    val productJson: ProductJson,
    val embedding: List<Double>,
)
