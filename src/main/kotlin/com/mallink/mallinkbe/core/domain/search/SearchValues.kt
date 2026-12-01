package com.mallink.mallinkbe.core.domain.search

// 검색 결과 개수 튜닝값
object SearchValues {
    const val CANDIDATE_LIMIT = 100 // 리랭킹 전 벡터 후보군 크기
    const val RESULT_LIMIT = 20
    // 태그 경로(벡터 hit 없음) 후보 상한 — 겹친 태그 수 상위 N개만 로딩 (상품 10만이면 요청당 후보 p95 4.5만개 -> DB 포화)
    // 200 근거 : TagCandidateLimitTest 시뮬레이션, 전체 후보 대비 상위 20 겹침 99.6% / 순서 동일 97~98% (500이면 ~100%)
    const val TAG_CANDIDATE_LIMIT = 200
    const val MAX_PRODUCTS_PER_PROMPT = 3 // 최근 프롬프트 하나에 붙일 상품 수
}
