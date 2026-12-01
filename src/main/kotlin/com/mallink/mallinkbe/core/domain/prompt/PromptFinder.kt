package com.mallink.mallinkbe.core.domain.prompt

import com.mallink.mallinkbe.core.domain.product.ProductMapper
import com.mallink.mallinkbe.core.domain.search.SearchValues
import com.mallink.mallinkbe.core.api.v1.response.PromptProductInfo
import com.mallink.mallinkbe.storage.db.core.ProductPromptRepository
import com.mallink.mallinkbe.storage.db.core.ProductRepository
import com.mallink.mallinkbe.storage.db.core.PromptRepository
import org.springframework.stereotype.Component

@Component
class PromptFinder(
    private val promptRepository: PromptRepository,
    private val productPromptRepository: ProductPromptRepository,
    private val productRepository: ProductRepository,
    private val productMapper: ProductMapper,
) {
    // [#20] feat : 최근 프롬프트-상품 매칭 이력 조회
    fun findRecentPromptProducts(): List<PromptProductInfo> {
        val prompts = promptRepository.findTop20ByOrderByCreatedAtDesc()
        if (prompts.isEmpty()) return emptyList()

        val productPrompts = productPromptRepository.findByPromptIdIn(prompts.map { it.id })
        val productIdsByPromptId = productPrompts.groupBy({ it.promptId }, { it.productId })

        val productsById = productRepository.findAllById(productPrompts.map { it.productId }.distinct())
            .associateBy { it.id }

        return prompts.map { prompt ->
            val products = productIdsByPromptId[prompt.id].orEmpty()
                .mapNotNull { productsById[it] }
                .take(SearchValues.MAX_PRODUCTS_PER_PROMPT)
                .map(productMapper::toProductInfo)

            PromptProductInfo(
                promptId = prompt.id,
                prompt = prompt.prompt,
                products = products,
            )
        }
    }
}
