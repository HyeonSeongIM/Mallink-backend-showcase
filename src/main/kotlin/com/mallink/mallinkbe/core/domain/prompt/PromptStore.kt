package com.mallink.mallinkbe.core.domain.prompt

import com.mallink.mallinkbe.storage.db.core.ProductPromptEntity
import com.mallink.mallinkbe.storage.db.core.ProductPromptRepository
import com.mallink.mallinkbe.storage.db.core.PromptEntity
import com.mallink.mallinkbe.storage.db.core.PromptRepository
import jakarta.transaction.Transactional
import org.springframework.stereotype.Component

@Component
class PromptStore(
    private val promptRepository: PromptRepository,
    private val productPromptRepository: ProductPromptRepository,
) {
    // [#20] feat : 프롬프트-상품 매칭 이력 저장 (prompt + 연결 행을 한 트랜잭션으로)
    @Transactional
    fun save(promptText: String, productIds: List<Long>): PromptEntity {
        val prompt = promptRepository.save(PromptEntity(prompt = promptText))

        productPromptRepository.saveAll(
            productIds.map { ProductPromptEntity(productId = it, promptId = prompt.id) }
        )

        return prompt
    }
}
