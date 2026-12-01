package com.mallink.mallinkbe.support

import com.fasterxml.jackson.databind.ObjectMapper
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class QdrantClientTest {

    private lateinit var server: MockWebServer
    private lateinit var client: QdrantClient

    @BeforeEach
    fun setUp() {
        server = MockWebServer()
        server.start()
        client = QdrantClient(
            host = server.hostName,
            port = server.port,
            apiKey = "test-key",
        )
    }

    @AfterEach
    fun tearDown() {
        server.shutdown()
    }

    @Test
    fun `포인트를 컬렉션에 업서트한다`() {
        server.enqueue(MockResponse().setBody("""{"status":"ok"}"""))

        client.upsert(
            collection = "product_search_text",
            id = "test-id",
            vector = listOf(0.1, 0.2),
            payload = mapOf("text" to "검색어"),
        )

        val request = server.takeRequest()
        val json = ObjectMapper().readTree(request.body.readUtf8())

        assertEquals("PUT", request.method)
        assertEquals("test-key", request.getHeader("api-key"))
        assertEquals("test-id", json.path("points").path(0).path("id").asText())
    }

    @Test
    fun `검색 결과를 productId·score·payload features로 파싱한다`() {
        server.enqueue(
            MockResponse().setBody(
                """{"result":[
                    {"payload":{"productId":1,"features":["시크"]},"score":0.31},
                    {"payload":{"productId":2,"features":[]},"score":0.30},
                    {"payload":{"productId":3},"score":0.29}
                ]}"""
            )
        )

        val result = client.search(collection = "product", vector = listOf(0.1, 0.2), limit = 20)

        val request = server.takeRequest()
        val json = ObjectMapper().readTree(request.body.readUtf8())

        assertEquals("POST", request.method)
        assertEquals("test-key", request.getHeader("api-key"))
        assertEquals(20, json.path("limit").asInt())
        assertEquals(0.2, json.path("score_threshold").asDouble())
        assertEquals(
            listOf(VectorHit(1L, 0.31, setOf("시크")), VectorHit(2L, 0.30, emptySet()), VectorHit(3L, 0.29, null)),
            result,
        )
    }

    @Test
    fun `payload 조건이 있으면 그 조건을 만족하는 포인트 안에서만 검색한다`() {
        server.enqueue(MockResponse().setBody("""{"result":[]}"""))

        client.search("products", listOf(0.1), 100, mapOf("category" to "OUTER", "clothType" to "JACKET"))

        val must = ObjectMapper().readTree(server.takeRequest().body.readUtf8()).path("filter").path("must")
        assertEquals(
            setOf("category" to "OUTER", "clothType" to "JACKET"),
            must.map { it.path("key").asText() to it.path("match").path("value").asText() }.toSet(),
        )
    }

    @Test
    fun `payload 조건이 없으면 filter를 보내지 않는다`() {
        server.enqueue(MockResponse().setBody("""{"result":[]}"""))

        client.search("products", listOf(0.1), 100)

        assertTrue(ObjectMapper().readTree(server.takeRequest().body.readUtf8()).path("filter").isMissingNode)
    }
}
