package com.mallink.mallinkbe.core.api.v1

import com.mallink.mallinkbe.core.api.v1.request.AdClickRequest
import com.mallink.mallinkbe.core.api.v1.request.EventRequest
import com.mallink.mallinkbe.support.EventPublisher
import com.mallink.mallinkbe.support.response.ApiResponse
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/v1/events")
class EventController(
    private val eventPublisher: EventPublisher,
) {

    // [#63] feat : 상품 클릭 이벤트 수집 - 인증 선택 (토큰 없음/무효면 userId = null)
    @PostMapping
    fun collect(
        @AuthenticationPrincipal userId: Long?,
        @RequestBody request: EventRequest,
    ): ApiResponse<Any> {
        eventPublisher.publishClick(userId, request.eventType, request.productId, request.source, request.searchId?.toString())
        return ApiResponse.success()
    }

    // 광고 상품 클릭 이벤트 수집 - 인증 선택 (토큰 없음/무효면 userId = null)
    @PostMapping("/ad-click")
    fun collectAdClick(
        @AuthenticationPrincipal userId: Long?,
        @RequestBody request: AdClickRequest,
    ): ApiResponse<Any> {
        eventPublisher.publishAdClick(userId, request.eventType,request.recommendId.toString(), request.productId)
        return ApiResponse.success()
    }
}
