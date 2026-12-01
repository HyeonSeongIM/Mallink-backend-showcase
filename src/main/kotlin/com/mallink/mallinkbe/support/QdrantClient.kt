package com.mallink.mallinkbe.support

import com.mallink.mallinkbe.support.HttpValues
import com.fasterxml.jackson.databind.ObjectMapper
import com.fasterxml.jackson.module.kotlin.registerKotlinModule
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Component
import java.util.concurrent.TimeUnit

// [#68] features == null : payload에 features 키 없음 (백필 전), [] : 태그 없는 상품
data class VectorHit(val productId: Long, val score: Double, val features: Set<String>?)

@Component
class QdrantClient(
    @Value("\${qdrant.host}") private val host: String,
    @Value("\${qdrant.port}") private val port: Int,
    @Value("\${qdrant.api-key}") private val apiKey: String,
    @Value("\${qdrant.score-threshold}") private val scoreThreshold: Double = 0.2,
) {
    private val log: Logger = LoggerFactory.getLogger(javaClass)

    private val mapper = ObjectMapper().registerKotlinModule()

    private val client = OkHttpClient.Builder()
        .readTimeout(30, TimeUnit.SECONDS)
        .build()

    // [#40] feat : 벡터 저장
    fun upsert(collection: String, id: String, vector: List<Double>, payload: Map<String, Any?>) {
        val body = mapper.writeValueAsString(
            mapOf("points" to listOf(mapOf("id" to id, "vector" to vector, "payload" to payload)))
        )

        val request = Request.Builder()
            .url("http://$host:$port/collections/$collection/points?wait=true")
            .addHeader("api-key", apiKey)
            .put(body.toRequestBody(HttpValues.JSON))
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IllegalStateException("Qdrant 저장 실패 (${response.code}): ${response.body?.string()}")
            }
        }
    }

    // [#40] feat : 벡터 유사도 검색, 유사도순 hit 반환
    // [#68] refactor : 랭킹용 score와 payload features(태그 이름)도 함께 반환 — MySQL 태그 조회 생략
    // must : payload 정확 일치 조건 (예: category=OUTER) — 비어 있으면 전체에서 검색
    fun search(collection: String, vector: List<Double>, limit: Int, must: Map<String, String> = emptyMap()): List<VectorHit> {
        val query = mutableMapOf<String, Any>("vector" to vector, "limit" to limit, "with_payload" to true, "score_threshold" to scoreThreshold)
        if (must.isNotEmpty()) {
            query["filter"] = mapOf("must" to must.map { (key, value) -> mapOf("key" to key, "match" to mapOf("value" to value)) })
        }
        val body = mapper.writeValueAsString(query)

        val request = Request.Builder()
            .url("http://$host:$port/collections/$collection/points/search")
            .addHeader("api-key", apiKey)
            .post(body.toRequestBody(HttpValues.JSON))
            .build()

        client.newCall(request).execute().use { response ->
            val raw = response.body?.string() ?: throw IllegalStateException("빈 응답")

            if (!response.isSuccessful) {
                throw IllegalStateException("Qdrant 검색 실패 (${response.code}): $raw")
            }

            val hits = mapper.readTree(raw).path("result")
            log.info("Qdrant 검색 점수 (threshold=$scoreThreshold): " + hits.joinToString { "${it.path("payload").path("productId").asLong()}:${it.path("score").asDouble()}" })
            return hits.map { hit ->
                val payload = hit.path("payload")
                VectorHit(
                    productId = payload.path("productId").asLong(),
                    score = hit.path("score").asDouble(),
                    features = if (payload.has("features")) payload.path("features").map { it.asText() }.toSet() else null,
                )
            }
        }
    }
}
