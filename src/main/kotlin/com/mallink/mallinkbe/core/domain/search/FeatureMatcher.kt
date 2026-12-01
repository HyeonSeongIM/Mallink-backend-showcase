package com.mallink.mallinkbe.core.domain.search

import com.mallink.mallinkbe.support.AIGenerator
import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Component

@Component
class FeatureMatcher(
    private val aiGenerator: AIGenerator,
    @Value("\${match.min-score}") private val minScore: Double,
) {
    // [#68] refactor : LLM 정규화 대신 임베딩 top-1 매칭 — 결과가 항상 등록 태그 안에 있음
    fun match(rawFeatures: List<String>): ProductFeatures {
        val texts = rawFeatures.map { it.trim() }.filter { it.isNotEmpty() }.distinct() // 빈 문자열은 서버가 400
        if (texts.isEmpty()) return ProductFeatures()

        return ProductFeatures(
            mappings = aiGenerator.match(texts).map {
                if ((it.score ?: 0.0) < minScore) it.copy(canonical = null) else it // 약한 매칭은 버리되 점수는 분석용으로 남김
            }
        )
    }

    companion object {
        // 검색어 1어절·인접 2어절. LLM 키워드는 정답률이 낮아(0.23 vs 검색어 0.67) 태그 매칭에 안 쓴다.
        // 잡음(동사·어미·품목명)은 /match 서버가 Kiwi로 거르고, 상황어·은어는 태그 별칭 컬렉션이 잡는다 (Mallink-ML one-call-embed)
        fun ngrams(query: String): List<String> {
            val words = query.split(Regex("\\s+")).filter { it.isNotEmpty() }
            return (words + words.zipWithNext { a, b -> "$a $b" }).distinct()
        }
    }
}
