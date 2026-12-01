package com.mallink.mallinkbe.core.domain.search

import com.mallink.mallinkbe.support.QdrantValues
import com.mallink.mallinkbe.storage.db.core.enum.Category
import com.mallink.mallinkbe.storage.db.core.enum.ClothType
import com.mallink.mallinkbe.support.AIGenerator
import com.mallink.mallinkbe.support.QdrantClient
import com.mallink.mallinkbe.support.VectorHit
import org.springframework.stereotype.Component

@Component
class ProductMatcher(
    private val aiGenerator: AIGenerator,
    private val qdrantClient: QdrantClient,
) {
    // 임베딩해서 찾은 후보 상품 hit 반환 (유사도순)
    // 랭커가 category/clothType으로 거르므로 후보도 같은 조건 안에서 뽑음 — 안 그러면 상위 후보가 전부 다른 품목일 때 결과 0개
    fun match(visualQuery: String?, category: Category? = null, clothType: ClothType? = null): List<VectorHit> {
        if (visualQuery.isNullOrBlank()) return emptyList()

        val embedding = aiGenerator.embed(visualQuery)
        val must = buildMap {
            category?.let { put("category", it.name) }
            clothType?.takeUnless(::isCategoryFallback)?.let { put("clothType", it.name) }
        }

        return qdrantClient.search(QdrantValues.PRODUCTS, embedding, SearchValues.CANDIDATE_LIMIT, must)
    }
}
