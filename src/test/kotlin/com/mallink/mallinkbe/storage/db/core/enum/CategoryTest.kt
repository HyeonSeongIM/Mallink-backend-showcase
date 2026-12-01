package com.mallink.mallinkbe.storage.db.core.enum

import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class CategoryTest {

    @Test
    fun `검색어의 품목 키워드로 category를 고른다`() {
        assertEquals(Category.OUTER, Category.fromKeyword("남자 무스탕 추천"))
        assertEquals(Category.TOP, Category.fromKeyword("블라우스 리본 달린거"))
        assertEquals(Category.BOTTOM, Category.fromKeyword("청바지 말고 슬랙스"))
    }

    @Test
    fun `띄어쓰기가 달라도 매칭된다`() {
        assertEquals(Category.OUTER, Category.fromKeyword("가죽 자켓"))
        assertEquals(Category.BOTTOM, Category.fromKeyword("카고 바지"))
    }

    @Test
    fun `긴 키워드가 먼저 잡혀 패딩조끼는 조끼(TOP)가 아니라 OUTER다`() {
        assertEquals(Category.OUTER, Category.fromKeyword("경량 패딩 조끼"))
    }

    @Test
    fun `키워드가 없거나 여러 category가 섞이면 null`() {
        assertNull(Category.fromKeyword("집에서 편하게 입을 옷"))
        assertNull(Category.fromKeyword("셔츠랑 어울리는 슬랙스"))
    }

    @Test
    fun `키워드는 category 사이에 중복되지 않는다`() {
        val all = Category.entries.flatMap { it.keywords }
        assertEquals(all.size, all.toSet().size)
    }
}
