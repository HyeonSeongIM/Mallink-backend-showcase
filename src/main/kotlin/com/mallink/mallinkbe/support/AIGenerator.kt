package com.mallink.mallinkbe.support

import com.mallink.mallinkbe.core.domain.search.FeatureMapping
import com.mallink.mallinkbe.support.HttpValues
import com.fasterxml.jackson.core.JacksonException
import com.fasterxml.jackson.core.type.TypeReference
import com.fasterxml.jackson.databind.DeserializationFeature
import com.fasterxml.jackson.databind.ObjectMapper
import com.fasterxml.jackson.module.kotlin.jacksonTypeRef
import com.fasterxml.jackson.module.kotlin.registerKotlinModule
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import com.mallink.mallinkbe.support.logging.TraceIdContext
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Component
import java.util.concurrent.TimeUnit

private const val MAX_PARSE_ATTEMPTS = 3

@Component
class AIGenerator(
    @Value("\${llm.endpoint}") private val endpoint: String,
    @Value("\${llm.model}") private val model: String,
    @Value("\${embed.endpoint}") private val embeddingEndpoint: String,
    @Value("\${embed.api-key}") private val embeddingApiKey: String,
    @Value("\${match.endpoint}") private val matchEndpoint: String,
) {
    private val log: Logger = LoggerFactory.getLogger(javaClass)

    private val mapper = ObjectMapper()
        .registerKotlinModule()
        .enable(DeserializationFeature.READ_UNKNOWN_ENUM_VALUES_AS_NULL)
        .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)

    // 추론 서버가 멈춰도 요청이 무한 대기하지 않게 호출 전체 상한 35s — 넘으면 호출부 fallback
    // readTimeout 기본 10s가 먼저 끊지 않게 같이 늘림 (Pi 실측 p95 5.2s, 느린 응답도 35s까진 기다림)
    private val client = OkHttpClient.Builder()
        .readTimeout(35, TimeUnit.SECONDS)
        .callTimeout(35, TimeUnit.SECONDS)
        .addInterceptor(TraceIdContext.interceptor) // 임베딩/match/LLM 서버로 traceId 전파
        .build()

    // [#5] refactor : AI API 사용을 하나의 COMMON으로 두고 사용
    final inline fun <reified T> generate(input: Any, prompt: String): T =
        generate(input, prompt, jacksonTypeRef<T>())

    fun <T> generate(input: Any, prompt: String, typeRef: TypeReference<T>): T {
        val request = buildRequest(prompt, toContent(input))
        return callAndParse(request, typeRef)
    }

    // 출력 JSON 스키마를 지정해 목록 밖 값이 디코딩 단계에서 못 나오게 함 (temperature 0 고정)
    final inline fun <reified T> generateWithSchema(input: Any, prompt: String, schema: Map<String, Any?>): T =
        generateWithSchema(input, prompt, schema, jacksonTypeRef<T>())

    fun <T> generateWithSchema(input: Any, prompt: String, schema: Map<String, Any?>, typeRef: TypeReference<T>): T {
        val request = buildRequest(prompt, toContent(input), schema)
        return callAndParse(request, typeRef)
    }

    // [#40] feat : 텍스트 임베딩 생성 (자체 임베딩 서버, 512차원 네이티브)
    fun embed(text: String?): List<Double> {
        val body = mapper.writeValueAsString(mapOf("text" to text))
        val request = Request.Builder()
            .url(embeddingEndpoint)
            .addHeader("X-API-KEY", embeddingApiKey)
            .post(body.toRequestBody(HttpValues.JSON))
            .build()

        val raw = execute(request)
        return mapper.readTree(raw).path("vector").map { it.asDouble() }
    }

    // [#68] feat : 자유 키워드 -> 등록 태그 top-1 매칭 (임베딩 서버 /match, 임계값은 호출부에서)
    fun match(texts: List<String>): List<FeatureMapping> {
        val body = mapper.writeValueAsString(mapOf("texts" to texts, "top_k" to 1, "score_threshold" to null))
        val request = Request.Builder()
            .url(matchEndpoint)
            .addHeader("X-API-KEY", embeddingApiKey)
            .post(body.toRequestBody(HttpValues.JSON))
            .build()

        val results = mapper.readTree(execute(request)).path("results")
        return texts.mapIndexed { i, raw ->
            val top = results.path(i).path(0)
            if (top.isMissingNode) FeatureMapping(raw)
            else FeatureMapping(raw, top.path("tag").asText(), top.path("score").asDouble())
        }
    }

    // [#14] chore : 재시도+파싱 공통 흐름
    private fun <T> callAndParse(request: Request, typeRef: TypeReference<T>): T {
        var lastError: JacksonException? = null

        repeat(MAX_PARSE_ATTEMPTS) { attempt ->
            val raw = execute(request)
            try {
                return parse(raw, typeRef)
            } catch (e: JacksonException) {
                lastError = e
                log.warn("LLM 응답 JSON 파싱 실패 (시도 ${attempt + 1}/$MAX_PARSE_ATTEMPTS): ${e.message}")
            }
        }

        throw IllegalStateException("LLM 응답 JSON 파싱 반복 실패 ($MAX_PARSE_ATTEMPTS 회 시도)", lastError)
    }

    // [#11] fix : 요청 조립 공통 흐름 (content 형태만 호출부에서 다르게 넘김)
    private fun buildRequest(prompt: String, userContent: Any, schema: Map<String, Any?>? = null): Request {
        val body = mapper.writeValueAsString(
            mapOf(
                "model" to model,
                "messages" to listOf(
                    mapOf("role" to "system", "content" to prompt),
                    mapOf("role" to "user", "content" to userContent)
                ),
                "temperature" to if (schema == null) 1 else 0,
                "max_tokens" to 8192,
                "stream" to false,
                "response_format" to if (schema == null) mapOf("type" to "json_object")
                else mapOf("type" to "json_schema", "json_schema" to mapOf("name" to "output", "schema" to schema))
            )
        )

        return Request.Builder()
            .url(endpoint)
            .post(body.toRequestBody(HttpValues.JSON))
            .build()
    }

    private fun toContent(input: Any): String =
        if (input is String) input else mapper.writeValueAsString(input)


    // [#4] chore : LLM 호출 로직
    private fun execute(request: Request): String {
        client.newCall(request).execute().use { response ->
            val raw = response.body?.string()
                ?: throw IllegalStateException("빈 응답")

            if (!response.isSuccessful) {
                throw IllegalStateException("LLM 호출 실패 (${response.code}): $raw")
            }

            return raw
        }
    }

    // [#4] chore : Json을 임의 타입 T로 변경 로직
    private fun <T> parse(raw: String, typeRef: TypeReference<T>): T {
        val choice = mapper.readTree(raw).path("choices").path(0)

        val finishReason = choice.path("finish_reason").asText()
        if (finishReason != "stop") {
            throw IllegalStateException("응답 비정상 종료: $finishReason")
        }

        val content = choice.path("message").path("content").asText()
            .trim()
            .removePrefix("```json")
            .removePrefix("```")
            .removeSuffix("```")
            .trim()

        try {
            return mapper.readValue(content, typeRef)
        } catch (e: JacksonException) {
            log.warn("LLM 응답 JSON 파싱 실패, 원문: $content")
            throw e
        }
    }
}