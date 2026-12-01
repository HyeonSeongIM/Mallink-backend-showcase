package com.mallink.mallinkbe.core.domain.search

import com.mallink.mallinkbe.support.VectorHit

// features : 검색어 어절 태그 매칭 결과 (실패 시 빈 태그), hits : 상품 벡터 매칭 결과 (실패 시 빈 리스트)
data class SearchMatch(
    val features: ProductFeatures,
    val hits: List<VectorHit>,
)
