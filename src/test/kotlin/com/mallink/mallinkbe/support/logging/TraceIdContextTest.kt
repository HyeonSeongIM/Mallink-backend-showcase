package com.mallink.mallinkbe.support.logging

import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Test
import java.util.concurrent.CompletableFuture
import java.util.concurrent.Executors
import java.util.function.Supplier
import kotlin.test.assertEquals
import kotlin.test.assertNull

class TraceIdContextTest {

    @AfterEach
    fun tearDown() = TraceIdContext.clear()

    // SearchMatcher가 태그/벡터 매칭을 가상 스레드로 넘김 — 안 넘기면 Qdrant 로그에서 traceId가 끊김
    @Test
    fun `wrap한 작업은 다른 스레드에서도 같은 traceId를 본다`() {
        TraceIdContext.set("t1")

        Executors.newVirtualThreadPerTaskExecutor().use { executor ->
            val seen = CompletableFuture.supplyAsync(TraceIdContext.wrap(Supplier { TraceIdContext.current() }), executor).get()
            assertEquals("t1", seen)
        }
    }

    // @Async 풀 스레드는 재사용 — 작업 뒤에 남으면 다음 작업이 엉뚱한 traceId를 씀
    @Test
    fun `wrap한 작업이 끝나면 실행 스레드에서 traceId가 지워진다`() {
        TraceIdContext.set("t1")

        Executors.newSingleThreadExecutor().use { executor ->
            executor.submit(TraceIdContext.wrap(Runnable { })).get()
            val leftover = executor.submit<String?> { TraceIdContext.current() }.get()
            assertNull(leftover)
        }
    }

    @Test
    fun `traceId가 없을 때 wrap해도 새로 만들지 않는다`() {
        Executors.newSingleThreadExecutor().use { executor ->
            val seen = executor.submit<String?> { TraceIdContext.wrap(Supplier { TraceIdContext.current() }).get() }.get()
            assertNull(seen)
        }
    }

    // 임베딩/match/LLM 서버로 나가는 요청 — 받는 쪽이 같은 id로 로그를 묶을 수 있게
    private fun headerSent(): String? = MockWebServer().use { server ->
        server.enqueue(MockResponse())
        OkHttpClient.Builder().addInterceptor(TraceIdContext.interceptor).build()
            .newCall(Request.Builder().url(server.url("/")).build()).execute().close()
        server.takeRequest().getHeader("X-Trace-Id")
    }

    @Test
    fun `traceId가 있으면 X-Trace-Id 헤더를 붙인다`() {
        TraceIdContext.set("t1")

        assertEquals("t1", headerSent())
    }

    @Test
    fun `traceId가 없으면 헤더를 붙이지 않는다`() {
        assertNull(headerSent())
    }
}
