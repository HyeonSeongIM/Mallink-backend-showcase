package com.mallink.mallinkbe.core.domain.search

import com.mallink.mallinkbe.storage.db.core.enum.Category
import com.mallink.mallinkbe.support.AIGenerator
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Component

@Component
class ProductHandler(
    private val aiGenerator: AIGenerator,
) {
    private val log: Logger = LoggerFactory.getLogger(javaClass)

    // [#4] feat : 텍스트에서 JSON으로 변환
    fun textToJson(text: String): ProductJson {
        val keywordCategory = Category.fromKeyword(text)
        val parsed = try {
            aiGenerator.generate<ProductJson>(text, PromptValues.PRODUCT_PARSE)
        } catch (e: Exception) {
            // LLM 호출/파싱 실패(타임아웃·k3s readiness 차단 포함) 시 fallback: 검색어 원문으로 임베딩 검색만 (키워드로 잡힌 category는 유지)
            log.error("[검색] LLM 파싱 실패, 임베딩 검색 fallback : text={}", text, e)
            return ProductJson(category = keywordCategory, clothType = null, visualQuery = text, parseFailed = true)
        }

        val category = keywordCategory ?: classifyCategory(text)
        log.info("[검색] category 결정 : {} (keyword={}, parse={})", category, keywordCategory, parsed.category)

        // 파서의 clothType은 파서가 고른 category 기준이라, category가 바뀌면 필터가 어긋나지 않게 버림
        if (category == parsed.category) return parsed
        return parsed.copy(category = category, clothType = null)
    }

    // 키워드 사전에 안 걸린 검색어만 LLM 분류기로 category 하나를 고름. 실패하면 null (category 필터 없이 검색)
    private fun classifyCategory(text: String): Category? =
        try {
            aiGenerator.generateWithSchema<CategoryJson>(text, PromptValues.CATEGORY_CLASSIFY, PromptValues.CATEGORY_SCHEMA).category
        } catch (e: Exception) {
            log.warn("[검색] category 분류 실패, category 없이 검색 : text={}", text, e)
            null
        }

    internal data class CategoryJson(val category: Category?)
}
