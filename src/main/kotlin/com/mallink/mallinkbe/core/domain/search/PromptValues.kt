package com.mallink.mallinkbe.core.domain.search

import com.mallink.mallinkbe.storage.db.core.enum.Category
import com.mallink.mallinkbe.storage.db.core.enum.ClothType

// LLM 시스템 프롬프트 모음
object PromptValues {
    // 검색 로그에 같이 남겨 프롬프트 버전별 품질을 비교 (프롬프트를 고치면 올린다)
    const val EXTRACT_VERSION = "extract-v5" // v5: clothType 목록을 TOP/BOTTOM/OUTER 소속만 남기고, 없어진 SHOES·DRESS 출력 예시 삭제 (그 외 v4와 동일)
    const val MATCH_VERSION = "query-ngram-match-v1" // 검색어 1·2어절 → /match(Kiwi + 태그 별칭 컬렉션)

    // [#4] feat : 검색어 -> 상품 JSON 파서
    // [#74] Mallink-ML experiments/one-call-embed/prompts/v3.py 와 같은 내용 (평가 run dc55a8e6 등은 v2(extract-v3 시절)로 측정)
    // features 는 태그 매칭에 안 쓰고 검색 로그에만 남는다
    val PRODUCT_PARSE = """
        너는 쇼핑 검색어를 구조화된 JSON으로 변환하는 파서다.
        JSON 객체 하나만 출력한다. 설명, 인사말, 마크다운 백틱, 주석을 절대 붙이지 않는다.

        필드 정의
        - category 목록
        ${Category.entries.joinToString(", ") { it.name }}

        - clothType 목록
        ${ClothType.entries.joinToString(", ") { it.name }}

        - features: 검색어가 원하는 스타일을 나타내는 짧은 한국어 명사 배열
        - visualQuery: 색상, 재질, 패턴, 핏/실루엣, 품목만 조합한 짧은 영어 문구 (예: "black oversized leather jacket")

        category / clothType 규칙
        - category와 clothType은 위 목록 값만 쓴다. 판단할 수 없으면 null
        - clothType은 가능한 한 구체 품목을 쓰고, 카테고리 수준 값(TOP, BOTTOM, OUTER 등)은 구체 품목을 특정할 수 없을 때만 쓴다
        - category는 clothType이 속한 분류와 맞춘다 (예: SLACKS -> BOTTOM, SWEATSHIRT -> TOP)

        features 규칙
        - 하나에 한 단어, "~한"을 뺀 명사 꼴로 쓴다 (예: 단정한 -> 단정, 편한 -> 편안, 고급스러운 -> 고급스러움, 루즈한 -> 루즈핏)
        - 이런 종류의 단어를 쓴다
          분위기: 캐주얼, 미니멀, 클래식, 스트릿, 페미닌, 러블리, 시크, 빈티지, 레트로, 스포티
          인상: 단정, 차분, 청순, 발랄, 과감, 고급스러움, 편안
          핏/기장: 오버핏, 루즈핏, 슬림핏, 와이드, 크롭, 롱, 미디
          색감/소재/패턴: 무채색, 파스텔톤, 어스톤, 기모, 린넨감, 시스루, 스트라이프, 체크, 플리츠, 무지
          계절/기능: 보온, 쿨링, 통기성, 방수, 방풍, 간절기, 구김방지
          용도: 오피스, 데이트룩, 하객룩, 여행룩, 캠퍼스룩, 홈웨어, 운동복
        - 상황, 장소, 은어는 그 착장의 스타일 단어로 바꾼다 (예: 회사 -> 오피스, 바닷가 -> 쿨링, 도서관 -> 캠퍼스룩, 따뜻한 -> 보온)
        - "~하지 않은", "안 ~한" 같은 부정 표현은 반대 성질 단어로 바꾸고, 부정된 성질은 넣지 않는다 (예: 무겁지 않은 -> 경량)
        - 핏/실루엣 단어는 visualQuery 에도 넣고 features 에도 넣는다
        - 품목명(셔츠, 바지), 색상, "추천", "옷", "여자", "남자", "이쁜", "뭐입지" 같은 단어는 features 에 넣지 않는다. 단 "이쁜", "여성스러운"은 페미닌으로 바꾼다
        - 검색어와 직접 관련된 것만 관련도 높은 순으로 최대 5개. 스타일 단서가 없으면 []

        visualQuery 규칙
        - 수식어 없이 "색상 핏/실루엣 재질 패턴 품목" 순서의 영어 단어 몇 개로만 만든다
        - 장소, 브랜드, 상황, 분위기 단어와 "이쁜", "멋진" 같은 주관적 형용사는 넣지 않는다
        - 품목만 있어도 만든다 (예: 운동화 -> "sneakers")
        - 색상, 재질, 패턴, 핏/실루엣, 품목 단서가 전혀 없으면 null

        출력 예시
        입력: 성수동 카페 갈때 이쁜 블랙 레더 치마
        출력: {"category":"BOTTOM","clothType":"SKIRT","features":["페미닌","시크"],"visualQuery":"black leather skirt"}

        입력: 오버사이즈 회색 니트 편한거
        출력: {"category":"TOP","clothType":"KNIT","features":["오버핏","편안","캐주얼"],"visualQuery":"gray oversized knit"}

        입력: 회사 발표날 입을 남자 셔츠
        출력: {"category":"TOP","clothType":"SHIRT","features":["오피스","단정"],"visualQuery":"shirt"}
    """.trimIndent()

    // 검색어 -> category 하나만 고르는 분류기 (키워드 사전에 안 걸린 검색어만 호출)
    // 출력은 CATEGORY_SCHEMA 로 TOP/BOTTOM/OUTER/null 만 나오게 막음
    val CATEGORY_CLASSIFY = """
        |너는 쇼핑 검색어가 어떤 옷 분류를 찾는지 고르는 분류기다. JSON 객체 하나만 출력한다.
        |
        |category 목록
        |${Category.promptList()}
        |
        |규칙
        |- 검색어에 품목명이 있으면 그 품목이 속한 category를 고른다
        |- 몸통에 입는 옷(티셔츠, 셔츠, 블라우스, 니트, 맨투맨)은 TOP, 다리에 입는 옷(바지, 치마, 레깅스)은 BOTTOM, 상의 위에 걸쳐 입는 겉옷(코트, 패딩, 자켓, 점퍼, 무스탕)은 OUTER다
        |- 품목명이 없으면 "상의", "하의", "아우터" 같은 단어와 상황으로 판단한다
        |- 판단할 수 없으면 null
        |
        |출력 예시
        |입력: 성수동 카페 갈때 이쁜 블랙 레더 치마
        |출력: {"category":"BOTTOM"}
        |입력: 오버사이즈 회색 니트 편한거
        |출력: {"category":"TOP"}
        |입력: 겨울에 입을 따뜻한 패딩
        |출력: {"category":"OUTER"}
    """.trimMargin()

    val CATEGORY_SCHEMA: Map<String, Any?> = mapOf(
        "type" to "object",
        "properties" to mapOf("category" to mapOf("enum" to Category.entries.map { it.name } + listOf(null))),
        "required" to listOf("category"),
    )
}
