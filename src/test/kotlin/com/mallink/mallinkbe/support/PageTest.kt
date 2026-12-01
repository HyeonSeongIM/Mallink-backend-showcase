// [#23] feat : Page.kt Test하는 코드

package com.mallink.mallinkbe.support

import org.junit.jupiter.api.Test
import kotlin.test.assertEquals

class PageTest {

    @Test
    fun `map은 content를 변환하고 hasNext는 유지한다`() {
        val page = Page(listOf(1, 2, 3), hasNext = true)

        val mapped = page.map { it * 10 }

        assertEquals(listOf(10, 20, 30), mapped.content)
        assertEquals(true, mapped.hasNext)
    }

    @Test
    fun `빈 페이지를 map해도 빈 페이지다`() {
        val page = Page(emptyList<Int>(), hasNext = false)

        val mapped = page.map { it.toString() }

        assertEquals(emptyList(), mapped.content)
        assertEquals(false, mapped.hasNext)
    }
}
