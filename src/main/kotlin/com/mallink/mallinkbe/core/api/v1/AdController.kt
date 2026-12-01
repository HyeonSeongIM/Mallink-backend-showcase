package com.mallink.mallinkbe.core.api.v1

import com.mallink.mallinkbe.core.api.v1.response.AdProductResponse
import com.mallink.mallinkbe.core.domain.recommend.AdService
import com.mallink.mallinkbe.support.response.ApiResponse
import jakarta.servlet.http.HttpServletResponse
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.web.bind.annotation.*

@RestController
@RequestMapping("/api/v1/product")
class AdController(
    private val adService: AdService,
) {

    // 광고 상품 반환 API (피드) - 인증 선택, 로그인 사용자는 최근 검색 태그가 룰 점수에 반영
    @GetMapping("/ad")
    fun getAdProduct(
        @AuthenticationPrincipal userId: Long?,
        response: HttpServletResponse,
    ): ApiResponse<List<AdProductResponse>> {
        val result = adService.getAdProducts(userId)

        response.setHeader("X-Recommend-Id", result.recommendId) // 검색과 같이 body 형식은 그대로 두고 헤더로 전달

        return ApiResponse.success(result.products)
    }
}
