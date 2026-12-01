package com.mallink.mallinkbe.core.api.v1.request

import com.mallink.mallinkbe.core.domain.event.EventType
import java.util.UUID

data class AdClickRequest(
    val eventType: EventType,
    val recommendId: UUID,
    val productId: Long,
)
