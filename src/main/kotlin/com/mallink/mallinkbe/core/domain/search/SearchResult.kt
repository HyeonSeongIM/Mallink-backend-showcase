package com.mallink.mallinkbe.core.domain.search

import com.mallink.mallinkbe.core.api.v1.response.ProductInfo

// [#72] searchId : 검색 로그 eventId — 클릭 이벤트가 이 값으로 검색을 가리킴
data class SearchResult(
    val searchId: String,
    val products: List<ProductInfo>,
)
