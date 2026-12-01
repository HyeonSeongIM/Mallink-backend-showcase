package com.mallink.mallinkbe.core.domain.search

import com.fasterxml.jackson.databind.ObjectMapper
import com.mallink.mallinkbe.storage.db.core.enum.Category
import com.mallink.mallinkbe.storage.db.core.enum.ClothType
import com.mallink.mallinkbe.support.AIGenerator
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ProductHandlerTest {

    private val server = MockWebServer().apply { start() }

    @AfterEach
    fun tearDown() {
        server.shutdown()
    }

    @Test
    fun `검색어 파싱 프롬프트에 category와 clothType 목록이 실제 enum 값으로 들어간다`() {
        server.enqueue(
            MockResponse().setBody(
                """{"choices":[{"finish_reason":"stop","message":{"content":"{\"category\":null,\"clothType\":null}"}}]}"""
            )
        )
        val aiGenerator = AIGenerator(
            endpoint = server.url("/").toString(),
            model = "test-model",
            embeddingEndpoint = server.url("/").toString(),
            embeddingApiKey = "embed-key",
            matchEndpoint = server.url("/match").toString(),
        )

        ProductHandler(aiGenerator).textToJson("블랙 레더 자켓")

        val body = ObjectMapper().readTree(server.takeRequest().body.readUtf8())
        val systemPrompt = body.path("messages").path(0).path("content").asText()

        assertTrue(systemPrompt.contains(Category.entries.joinToString(", ") { it.name }))
        assertTrue(systemPrompt.contains(ClothType.entries.joinToString(", ") { it.name }))
        assertFalse(systemPrompt.contains("\${"), "템플릿 코드가 그대로 전송됨")
    }

    @Test
    fun `LLM 출력의 features 키는 rawFeatures로 읽힌다`() {
        server.enqueue(
            MockResponse().setBody(
                """{"choices":[{"finish_reason":"stop","message":{"content":"{\"category\":null,\"clothType\":null,\"features\":[\"행궁동\",\"페미닌\"]}"}}]}"""
            )
        )
        val aiGenerator = AIGenerator(
            endpoint = server.url("/").toString(),
            model = "test-model",
            embeddingEndpoint = server.url("/").toString(),
            embeddingApiKey = "embed-key",
            matchEndpoint = server.url("/match").toString(),
        )

        val result = ProductHandler(aiGenerator).textToJson("행궁동 이쁜 치마")

        assertEquals(listOf("행궁동", "페미닌"), result.rawFeatures)
        assertFalse(result.parseFailed)
    }

    @Test
    fun `LLM이 출력에 parseFailed를 넣어도 성공 파싱은 실패로 표시되지 않는다`() {
        server.enqueue(
            MockResponse().setBody(
                """{"choices":[{"finish_reason":"stop","message":{"content":"{\"category\":null,\"clothType\":null,\"parseFailed\":true}"}}]}"""
            )
        )
        val aiGenerator = AIGenerator(
            endpoint = server.url("/").toString(),
            model = "test-model",
            embeddingEndpoint = server.url("/").toString(),
            embeddingApiKey = "embed-key",
            matchEndpoint = server.url("/match").toString(),
        )

        assertFalse(ProductHandler(aiGenerator).textToJson("블랙 자켓").parseFailed)
    }

    @Test
    fun `LLM 호출이 실패하면 검색어 원문으로 임베딩 검색 fallback하고 키워드 category는 유지한다`() {
        server.enqueue(MockResponse().setResponseCode(500).setBody("ollama down"))
        val aiGenerator = AIGenerator(
            endpoint = server.url("/").toString(),
            model = "test-model",
            embeddingEndpoint = server.url("/").toString(),
            embeddingApiKey = "embed-key",
            matchEndpoint = server.url("/match").toString(),
        )

        val result = ProductHandler(aiGenerator).textToJson("블랙 자켓")

        assertEquals(ProductJson(category = Category.OUTER, clothType = null, visualQuery = "블랙 자켓", parseFailed = true), result)
    }

    @Test
    fun `추론이 10초 넘게 걸려도 35초 상한 안이면 fallback하지 않는다 (12초 소요 테스트)`() {
        server.enqueue(
            MockResponse()
                .setHeadersDelay(12, java.util.concurrent.TimeUnit.SECONDS)
                .setBody("""{"choices":[{"finish_reason":"stop","message":{"content":"{\"category\":null,\"clothType\":null}"}}]}""")
        )
        val aiGenerator = AIGenerator(
            endpoint = server.url("/").toString(),
            model = "test-model",
            embeddingEndpoint = server.url("/").toString(),
            embeddingApiKey = "embed-key",
            matchEndpoint = server.url("/match").toString(),
        )

        assertFalse(ProductHandler(aiGenerator).textToJson("블랙 자켓").parseFailed)
    }

    private fun aiGenerator() = AIGenerator(
        endpoint = server.url("/").toString(),
        model = "test-model",
        embeddingEndpoint = server.url("/").toString(),
        embeddingApiKey = "embed-key",
        matchEndpoint = server.url("/match").toString(),
    )

    private fun llmResponse(content: String) =
        MockResponse().setBody(ObjectMapper().writeValueAsString(
            mapOf("choices" to listOf(mapOf("finish_reason" to "stop", "message" to mapOf("content" to content))))
        ))

    @Test
    fun `키워드 사전에 걸리면 파서 category를 무시하고 분류기 호출 없이 키워드 category를 쓴다`() {
        server.enqueue(llmResponse("""{"category":"TOP","clothType":"JACKET","features":[]}"""))

        val result = ProductHandler(aiGenerator()).textToJson("남자 무스탕 추천")

        assertEquals(Category.OUTER, result.category)
        assertEquals(null, result.clothType, "파서 category와 달라지면 clothType은 버린다")
        assertEquals(1, server.requestCount)
    }

    @Test
    fun `키워드 category가 파서와 같으면 clothType을 유지한다`() {
        server.enqueue(llmResponse("""{"category":"OUTER","clothType":"MUSTANG","features":[]}"""))

        val result = ProductHandler(aiGenerator()).textToJson("남자 무스탕 추천")

        assertEquals(Category.OUTER, result.category)
        assertEquals(ClothType.MUSTANG, result.clothType)
    }

    @Test
    fun `키워드가 없으면 스키마 고정 분류기로 category를 고른다`() {
        server.enqueue(llmResponse("""{"category":"TOP","clothType":"T_SHIRT","features":[]}"""))
        server.enqueue(llmResponse("""{"category":"BOTTOM"}"""))

        val result = ProductHandler(aiGenerator()).textToJson("헬스장에서 입을 옷")

        assertEquals(Category.BOTTOM, result.category)
        assertEquals(null, result.clothType)
        server.takeRequest()
        val classify = ObjectMapper().readTree(server.takeRequest().body.readUtf8())
        assertEquals("json_schema", classify.path("response_format").path("type").asText())
        assertEquals(0, classify.path("temperature").asInt())
        assertTrue(classify.path("messages").path(0).path("content").asText().contains("- OUTER (아우터): "))
    }

    @Test
    fun `분류기가 실패하면 category 없이 검색한다`() {
        server.enqueue(llmResponse("""{"category":"TOP","clothType":"T_SHIRT","features":[]}"""))
        server.enqueue(MockResponse().setResponseCode(500).setBody("ollama down"))

        val result = ProductHandler(aiGenerator()).textToJson("헬스장에서 입을 옷")

        assertEquals(null, result.category)
        assertFalse(result.parseFailed)
    }
}
