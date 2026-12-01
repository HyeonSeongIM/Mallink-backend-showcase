package com.mallink.mallinkbe.core.api.v1

import com.mallink.mallinkbe.core.api.v1.response.*
import com.mallink.mallinkbe.core.domain.product.ProductService
import com.mallink.mallinkbe.support.Page
import com.mallink.mallinkbe.support.response.ApiResponse
import org.springframework.web.bind.annotation.*

@RestController
@RequestMapping("/api/v1/product")
class ProductController(
    private val productService: ProductService,
) {

    // 1. 사용자들이 매칭한 프롬프트와 상품 반환 API
    @GetMapping
    fun getProductWithPrompt(): ApiResponse<List<PromptProductInfo>> {
        val result = productService.getProductWithPrompt()

        return ApiResponse.success(result)
    }

    // 2. 전체 등록되어 있는 상품 반환 API
    @GetMapping("/all")
    fun getRecommendedProducts(
        @RequestParam(required = false) cursor: Long?,
        @RequestParam(defaultValue = "20") size: Int,
    ): ApiResponse<Page<ProductInfo>> {
        val result = productService.getAllProducts(cursor, size)

        return ApiResponse.success(result)
    }

    // 3. 상품 상세 조회 API
    @GetMapping("/{productId}")
    fun getProduct(@PathVariable productId: Long): ApiResponse<ProductDetailInfo> {
        val result = productService.getProduct(productId)

        return ApiResponse.success(result)
    }


    // ------------------ SEO -------------------
    // 사이트맵용 전체 상품 id + 수정일 (프론트 sitemap.xml)
    @GetMapping("/sitemap")
    fun getProductSitemap(): ApiResponse<List<ProductSitemapEntry>> {
        return ApiResponse.success(productService.getSitemapEntries())
    }
}