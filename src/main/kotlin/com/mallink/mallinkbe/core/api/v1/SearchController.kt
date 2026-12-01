package com.mallink.mallinkbe.core.api.v1

import com.mallink.mallinkbe.core.api.v1.request.TextRequest
import com.mallink.mallinkbe.core.api.v1.response.ProductInfo
import com.mallink.mallinkbe.core.domain.search.SearchService
import com.mallink.mallinkbe.support.response.ApiResponse
import jakarta.servlet.http.HttpServletResponse
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.web.bind.annotation.*

@RestController
@RequestMapping("/api/v1/product")
class SearchController(
    private val searchService: SearchService,
) {

    // 상품 검색 매칭 API (Qdrant 벡터 유사도 기반)
    @PostMapping
    fun analyzeProduct(
        @AuthenticationPrincipal userId: Long,
        @RequestBody request: TextRequest,
        response: HttpServletResponse,
    ): ApiResponse<List<ProductInfo>> {
        val result = searchService.searchProductsByEmbedding(request.text, userId)

        response.setHeader("X-Search-Id", result.searchId) // 응답 body 형식은 그대로 두려고 헤더로 전달

        return ApiResponse.success(result.products)
    }
}
