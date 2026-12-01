package com.mallink.mallinkbe.support

import com.fasterxml.jackson.databind.ObjectMapper
import com.fasterxml.jackson.module.kotlin.registerKotlinModule
import com.google.api.core.ApiFutureCallback
import com.google.api.core.ApiFutures
import com.google.cloud.pubsub.v1.Publisher
import com.google.protobuf.ByteString
import com.google.pubsub.v1.PubsubMessage
import com.mallink.mallinkbe.support.logging.TraceIdContext
import com.google.pubsub.v1.TopicName
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import java.time.ZoneId
import java.util.UUID
import java.util.concurrent.TimeUnit

val KST: ZoneId = ZoneId.of("Asia/Seoul")
private val mapper = ObjectMapper().registerKotlinModule()

// 토픽 하나에 대한 Pub/Sub 발행기 (GCS subscription -> Airflow -> BigQuery)
// 인증은 GOOGLE_APPLICATION_CREDENTIALS 환경변수의 서비스 계정 키로 처리
class PubSubPublisher(
    private val projectId: String,
    private val topic: String,
) {
    private val log: Logger = LoggerFactory.getLogger(javaClass)

    // 로컬/테스트처럼 인증 정보가 없는 환경에서도 앱이 뜨도록 첫 발행 시점에 생성
    private val lazyPublisher = lazy { Publisher.newBuilder(TopicName.of(projectId, topic)).build() }
    private val publisher: Publisher by lazyPublisher

    // 로그 적재 실패가 본 요청을 막으면 안 되므로 예외는 삼키고 warn만 남김
    // eventId : 메시지 단위 발행 성공/실패 추적용 (messageId는 성공해야만 생기므로 직접 발급)
    // eventId를 넘기면 그 값으로 발행 (검색 로그는 응답 헤더 searchId와 같은 값을 써야 클릭과 조인됨)
    fun publish(payload: Map<String, Any?>, eventId: String = UUID.randomUUID().toString()): String {
        try {
            val future = publisher.publish(message(eventId, payload))
            // 권한/토픽 오류는 publish()가 아니라 future로 늦게 오므로 결과는 콜백에서 확인
            ApiFutures.addCallback(future, object : ApiFutureCallback<String> {
                override fun onSuccess(messageId: String) {
                    log.info("Pub/Sub 발행 성공 : topic={}, eventId={}, messageId={}", topic, eventId, messageId)
                }

                override fun onFailure(t: Throwable) {
                    log.warn("Pub/Sub 발행 실패 : topic={}, eventId={}, message={}", topic, eventId, t.message)
                }
            }, Runnable::run)
        } catch (e: Exception) {
            log.warn("Pub/Sub 발행 실패 : topic={}, eventId={}, message={}", topic, eventId, e.message)
        }
        return eventId
    }

    // traceId는 페이로드가 아니라 속성으로 — GCS 적재 JSON 형식은 그대로, consumer는 속성에서 꺼냄
    fun message(eventId: String, payload: Map<String, Any?>): PubsubMessage =
        PubsubMessage.newBuilder()
            .setData(ByteString.copyFromUtf8(pubSubMessage(eventId, payload)))
            .apply { TraceIdContext.current()?.let { putAttributes("traceId", it) } }
            .build()

    // GCS subscription(text)이 메시지마다 한 줄씩 쓰므로 한 줄 JSON = NDJSON
    fun pubSubMessage(eventId: String, payload: Map<String, Any?>): String =
        mapper.writeValueAsString(mapOf("eventId" to eventId) + payload)


    fun shutdown() {
        if (!lazyPublisher.isInitialized()) return
        publisher.shutdown()
        publisher.awaitTermination(10, TimeUnit.SECONDS)
    }
}