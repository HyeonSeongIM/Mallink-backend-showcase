package com.mallink.mallinkbe.core.api.v1.request

import com.mallink.mallinkbe.core.domain.event.EventSource
import com.mallink.mallinkbe.core.domain.event.EventType
import java.util.UUID

data class EventRequest(
    val eventType: EventType,
    val productId: Long,
    val source: EventSource,
    val searchId: UUID? = null, // [#72] 검색 결과에서 온 클릭만 (UUID 형식 아니면 400)
)
