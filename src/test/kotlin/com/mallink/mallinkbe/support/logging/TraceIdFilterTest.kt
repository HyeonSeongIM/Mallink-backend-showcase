package com.mallink.mallinkbe.support.logging

import jakarta.servlet.FilterChain
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Test
import org.slf4j.MDC
import org.springframework.mock.web.MockHttpServletRequest
import org.springframework.mock.web.MockHttpServletResponse
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue

class TraceIdFilterTest {

    private val filter = TraceIdFilter()

    @AfterEach
    fun tearDown() = TraceIdContext.clear()

    // 체인 안에서 본 (context 값, MDC 값)
    private fun run(header: String?): Triple<String?, String?, MockHttpServletResponse> {
        val request = MockHttpServletRequest().apply { header?.let { addHeader("X-Trace-Id", it) } }
        val response = MockHttpServletResponse()
        var seen: String? = null
        var mdc: String? = null
        filter.doFilter(request, response, FilterChain { _, _ ->
            seen = TraceIdContext.current()
            mdc = MDC.get("traceId")
        })
        return Triple(seen, mdc, response)
    }

    @Test
    fun `X-Trace-Id 헤더가 있으면 그대로 쓰고 응답 헤더에 넣는다`() {
        val (seen, mdc, response) = run("abc-123")

        assertEquals("abc-123", seen)
        assertEquals("abc-123", mdc)
        assertEquals("abc-123", response.getHeader("X-Trace-Id"))
    }

    @Test
    fun `헤더가 없으면 새로 만든다`() {
        val (seen, _, response) = run(null)

        assertTrue(seen!!.matches(Regex("[0-9a-f]{32}")))
        assertEquals(seen, response.getHeader("X-Trace-Id"))
    }

    // 외부 값이 로그에 그대로 찍히므로 개행 등은 받지 않음 (로그 인젝션)
    @Test
    fun `형식이 틀린 X-Trace-Id는 버리고 새로 만든다`() {
        listOf("a\nb", "x".repeat(65)).forEach {
            val (seen, _, _) = run(it)
            assertTrue(seen!!.matches(Regex("[0-9a-f]{32}")), "input=$it")
        }
    }

    // 톰캣 스레드는 재사용 — 안 지우면 다음 요청이 이전 traceId를 씀
    @Test
    fun `요청이 끝나면 traceId가 지워진다`() {
        run("abc-123")

        assertNull(TraceIdContext.current())
        assertNull(MDC.get("traceId"))
    }

    @Test
    fun `체인에서 예외가 나도 traceId가 지워진다`() {
        assertFailsWith<IllegalStateException> {
            filter.doFilter(MockHttpServletRequest(), MockHttpServletResponse(), FilterChain { _, _ -> throw IllegalStateException("boom") })
        }

        assertNull(TraceIdContext.current())
        assertNull(MDC.get("traceId"))
    }
}
