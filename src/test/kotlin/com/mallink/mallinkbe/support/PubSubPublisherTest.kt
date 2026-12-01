package com.mallink.mallinkbe.support

import com.mallink.mallinkbe.support.logging.TraceIdContext
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals

class PubSubPublisherTest {

    @Test
    fun `메시지는 eventId를 맨 앞에 붙인 한 줄 JSON이다`() {
        val message = PubSubPublisher("project", "topic").pubSubMessage("evt-1", mapOf("a" to 1, "b" to null))

        assertEquals("""{"eventId":"evt-1","a":1,"b":null}""", message)
    }

    @AfterEach
    fun tearDown() = TraceIdContext.clear()

    // consumer가 속성에서 traceId를 꺼냄 — 페이로드 JSON(GCS 적재 형식)은 그대로
    @Test
    fun `traceId를 메시지 속성에 넣는다`() {
        TraceIdContext.set("t1")

        val message = PubSubPublisher("project", "topic").message("evt-1", mapOf("a" to 1))

        assertEquals("t1", message.attributesMap["traceId"])
        assertEquals("""{"eventId":"evt-1","a":1}""", message.data.toStringUtf8())
    }

    @Test
    fun `traceId가 없으면 속성을 넣지 않는다`() {
        val message = PubSubPublisher("project", "topic").message("evt-1", mapOf("a" to 1))

        assertEquals(0, message.attributesCount)
    }
}
