package com.mallink.mallinkbe.core.domain.event

// [#63] feat : 상품 클릭 이벤트 종류
enum class EventType {
    PRODUCT_CLICK,  // 상품 카드 -> 상세
    AD_PRODUCT_CLICK, // 광고 상품 클릭
    PURCHASE_CLICK, // 구매하러 가기 (외부 몰)
    MALL_CLICK,     // 브랜드 매장 보기
}
