package com.mallink.mallinkbe.core.domain.common

import com.fasterxml.jackson.databind.ObjectMapper
import com.mallink.mallinkbe.core.domain.search.FeatureMapping
import com.mallink.mallinkbe.support.AIGenerator
import com.mallink.mallinkbe.support.logging.TraceIdContext
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse

class AIGeneratorTest {

    private lateinit var server: MockWebServer
    private lateinit var generator: AIGenerator

    @BeforeEach
    fun setUp() {
        server = MockWebServer()
        server.start()
        generator = AIGenerator(
            endpoint = server.url("/").toString(),
            model = "test-model",
            embeddingEndpoint = server.url("/").toString(),
            embeddingApiKey = "embed-key",
            matchEndpoint = server.url("/match").toString(),
        )
    }

    @AfterEach
    fun tearDown() {
        server.shutdown()
    }

    @Test
    fun `요청 본문에 top_p 파라미터를 포함하지 않는다`() {
        server.enqueue(
            MockResponse().setBody(
                """{"choices":[{"finish_reason":"stop","message":{"content":"{}"}}]}"""
            )
        )

        generator.generate<Map<String, Any>>("input", "prompt")

        val requestBody = server.takeRequest().body.readUtf8()
        val json = ObjectMapper().readTree(requestBody)

        assertFalse(json.has("top_p"))
    }

    // 임베딩/match/LLM은 같은 client — 하나로 연결 확인
    @Test
    fun `요청 traceId를 X-Trace-Id 헤더로 보낸다`() {
        server.enqueue(MockResponse().setBody("""{"vector":[0.1]}"""))

        TraceIdContext.set("t1")
        try {
            generator.embed("텍스트")
        } finally {
            TraceIdContext.clear()
        }

        assertEquals("t1", server.takeRequest().getHeader("X-Trace-Id"))
    }

    @Test
    fun `임베딩 응답에서 벡터를 추출한다`() {
        server.enqueue(
            MockResponse().setBody(
                """{"vector":[0.1,0.2,0.3],"model":"m","dim":3}"""
            )
        )

        val vector = generator.embed("텍스트")

        assertEquals(listOf(0.1, 0.2, 0.3), vector)
        val request = server.takeRequest()
        assertEquals("embed-key", request.getHeader("X-API-KEY"))
        assertEquals("텍스트", ObjectMapper().readTree(request.body.readUtf8()).path("text").asText())
    }

    @Test
    fun `match는 texts를 한 번에 보내고 순서대로 top-1 매핑을 돌려준다`() {
        server.enqueue(
            MockResponse().setBody(
                """{"results":[[{"tag":"페미닌","score":0.91}],[{"tag":"홍대","score":0.42}]]}"""
            )
        )

        val mappings = generator.match(listOf("여성스러운", "행궁동"))

        assertEquals(
            listOf(FeatureMapping("여성스러운", "페미닌", 0.91), FeatureMapping("행궁동", "홍대", 0.42)),
            mappings,
        )
        val request = server.takeRequest()
        assertEquals("/match", request.path)
        assertEquals("embed-key", request.getHeader("X-API-KEY"))
        assertEquals(
            ObjectMapper().readTree("""{"texts":["여성스러운","행궁동"],"top_k":1,"score_threshold":null}"""),
            ObjectMapper().readTree(request.body.readUtf8()),
        )
    }

    @Test
    fun `match 서버가 5xx면 IllegalStateException`() {
        server.enqueue(MockResponse().setResponseCode(503).setBody("down"))

        assertFailsWith<IllegalStateException> { generator.match(listOf("오버핏")) }
    }
}
