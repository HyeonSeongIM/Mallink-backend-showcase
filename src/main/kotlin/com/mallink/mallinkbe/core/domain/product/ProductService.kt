package com.mallink.mallinkbe.core.domain.product

import com.mallink.mallinkbe.core.api.v1.response.*
import com.mallink.mallinkbe.core.domain.prompt.PromptFinder
import com.mallink.mallinkbe.support.Page
import com.mallink.mallinkbe.support.error.CoreException
import com.mallink.mallinkbe.support.error.ErrorType
import org.springframework.stereotype.Service

@Service
class ProductService(
    private val productFinder: ProductFinder,
    private val productMapper: ProductMapper,
    private val promptFinder: PromptFinder,
) {

    // [#27] feat : 전체 상품 조회 - id 커서 페이지네이션 (다음 커서는 응답 마지막 productId)
    fun getAllProducts(cursor: Long?, size: Int): Page<ProductInfo> {
        val slice = productFinder.findProducts(cursor, size)

        return Page(slice.content.map(productMapper::toProductInfo), slice.hasNext())
    }

    // [#20] feat : 다른 사용자들이 매칭한 프롬프트와 상품 조회
    fun getProductWithPrompt(): List<PromptProductInfo> {
        return promptFinder.findRecentPromptProducts()
    }

    // 상품 상세 조회
    fun getProduct(productId: Long): ProductDetailInfo {
        val product = productFinder.findById(productId) ?: throw CoreException(ErrorType.NOT_FOUND_DATA)

        return productMapper.toProductDetailInfo(product)
    }

    // ----- SEO -----
    // 사이트맵용 — 전체 상품의 id + 수정일
    fun getSitemapEntries(): List<ProductSitemapEntry> {
        return productFinder.findAllProducts()
            .map { ProductSitemapEntry(productId = it.id, updatedAt = it.updatedAt) }
    }
}
