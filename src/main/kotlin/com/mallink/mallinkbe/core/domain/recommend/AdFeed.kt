package com.mallink.mallinkbe.core.domain.recommend

import com.mallink.mallinkbe.core.api.v1.response.AdProductResponse

// recommendId : 피드 조회 단위 식별자 — 광고 클릭 이벤트가 이 값으로 어떤 추천 노출에서 왔는지 가리킴
data class AdFeed(
    val recommendId: String,
    val products: List<AdProductResponse>,
)
