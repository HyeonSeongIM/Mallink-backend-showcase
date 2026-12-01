package com.mallink.mallinkbe.core.domain.search

// [#40] feat : 검색어 -> 매칭 상품 결과 비동기 적재용 이벤트
data class ProductSearchResultEvent(
    val text: String,
    val productIds: List<Long>,
)
