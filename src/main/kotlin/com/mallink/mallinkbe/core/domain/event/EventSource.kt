package com.mallink.mallinkbe.core.domain.event

// [#63] feat : 상품이 노출된 화면
enum class EventSource {
    SEARCH_GALLERY,
    RESULT,
    RESULT_LOADING_AD,
    PRODUCTS,
    PROMPTS,
    DIRECT, // 상세에 외부·직접 유입
}
