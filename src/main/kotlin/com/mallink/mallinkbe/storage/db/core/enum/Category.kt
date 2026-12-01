package com.mallink.mallinkbe.storage.db.core.enum

enum class Category(
    val label: String,
    val keywords: List<String>, // 검색어 사전 매칭 + LLM 프롬프트 품목 목록 (공백 없이 적는다)
) {
    TOP(
        "상의",
        listOf(
            "상의", "티셔츠", "반팔티", "긴팔티", "민소매", "나시", "나시티", "크롭티", "헨리넥",
            "셔츠", "블라우스", "폴로셔츠", "카라티", "럭비셔츠",
            "니트", "스웨터", "가디건", "목폴라", "터틀넥", "반폴라", "조끼", "베스트",
            "후드티", "후드집업", "맨투맨", "스웻셔츠",
        ),
    ),
    BOTTOM(
        "하의",
        listOf(
            "하의", "바지", "팬츠", "청바지", "슬랙스", "면바지", "치노팬츠", "카고바지", "와이드팬츠", "슬림팬츠",
            "반바지", "퀼로트", "멜빵바지", "조거팬츠", "츄리닝바지", "트레이닝바지", "잠옷바지", "레깅스",
            "치마", "스커트", "미니스커트", "미디스커트", "롱스커트", "플리츠스커트", "청치마", "테니스스커트",
        ),
    ),
    OUTER(
        "아우터",
        listOf(
            "아우터", "코트", "트렌치", "트렌치코트", "떡볶이코트", "퍼코트",
            "패딩", "롱패딩", "숏패딩", "패딩조끼", "패딩베스트", "경량조끼", "퀼팅자켓", "깔깔이",
            "자켓", "재킷", "점퍼", "청자켓", "트러커자켓", "가죽자켓", "레더자켓", "무스탕",
            "블레이저", "정장자켓", "블루종", "바시티자켓", "과잠", "필드자켓", "사파리자켓", "나일론자켓",
            "플리스", "후리스", "뽀글이", "바람막이", "아노락", "파카", "마운틴파카", "판초", "케이프",
        ),
    );

    companion object {
        // 긴 키워드부터 매칭해 "패딩조끼"가 "조끼"(TOP)로 잡히지 않게 한다
        private val keywordIndex: List<Pair<String, Category>> =
            entries.flatMap { c -> c.keywords.map { it to c } }.sortedByDescending { it.first.length }

        // 검색어에서 품목 키워드로 카테고리 결정. 키워드가 없거나 여러 카테고리가 섞이면 null → LLM fallback
        fun fromKeyword(text: String): Category? {

            val s = text.replace(" ", "")

            val taken = BooleanArray(s.length)

            val hits = mutableSetOf<Category>()

            for ((keyword, category) in keywordIndex) {
                var i = s.indexOf(keyword)

                while (i >= 0) {
                    val range = i until i + keyword.length
                    if (range.none { taken[it] }) {
                        range.forEach { taken[it] = true }
                        hits += category
                    }
                    i = s.indexOf(keyword, i + 1)
                }

            }

            return hits.singleOrNull()
        }

        // LLM 프롬프트용 "- TOP (상의): 티셔츠, 반팔티, ..." 목록
        fun promptList(): String =
            entries.joinToString("\n") { "- ${it.name} (${it.label}): ${it.keywords.joinToString(", ")}" }
    }
}
