package com.mallink.mallinkbe.storage.db.core.enum

import org.junit.jupiter.api.Test
import kotlin.test.assertEquals

class ClothTypeTest {

    @Test
    fun `모든 Category 이름은 fallback 용 ClothType 으로 존재한다`() {
        val clothTypeNames = ClothType.entries.map { it.name }.toSet()

        val missing = Category.entries.map { it.name }.filterNot { it in clothTypeNames }

        assertEquals(emptyList(), missing, "ClothType 에 없는 Category fallback: $missing")
    }

    @Test
    fun `운영 데이터에 저장된 카테고리 수준 값도 파싱된다 - OUTER 회귀`() {
        assertEquals(ClothType.OUTER, java.lang.Enum.valueOf(ClothType::class.java, "OUTER"))
    }

    @Test
    fun `enum 이름에 중복이 없다`() {
        val names = ClothType.entries.map { it.name }

        assertEquals(names.size, names.toSet().size)
    }
}
