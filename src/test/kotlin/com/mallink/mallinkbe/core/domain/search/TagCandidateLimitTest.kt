package com.mallink.mallinkbe.core.domain.search

import com.mallink.mallinkbe.storage.db.core.ProductEntity
import com.mallink.mallinkbe.storage.db.core.enum.Category
import com.mallink.mallinkbe.storage.db.core.enum.ClothType
import org.junit.jupiter.api.Test
import kotlin.random.Random
import kotlin.test.assertEquals

// 태그 경로 후보 상한 근거 — 전체 후보로 랭킹한 상위 20 vs (겹친 태그 수 desc, id asc) 상위 N만 랭킹한 상위 20
// 데이터 : loadtest/seed.py와 같은 가정 (태그 98개, 상품당 3~7개, Zipf s=1), 질의 태그 2~3개
class TagCandidateLimitTest {

    private val ranker = ProductRanker()

    @Test
    fun `매칭 점수가 모두 같으면 상한이 결과 개수 이상일 때 상위 결과가 전체 후보 랭킹과 같다`() {
        val world = World(products = 10_000, seed = 1)
        repeat(200) { q ->
            val query = world.query(Random(q), equalWeights = true)
            assertEquals(world.full(query), world.capped(query, SearchValues.RESULT_LIMIT), "query #$q")
        }
    }

    // 가중치가 다르면 태그 수가 적어도 점수가 높은 상품이 있어 차이가 날 수 있음 — 상한별 일치율 기록용 (단언 없음)
    @Test
    fun `매칭 점수가 다를 때 상한별 상위 결과 일치율`() {
        for (size in listOf(10_000, 100_000)) {
            val world = World(products = size, seed = 2)
            val queries = (0 until 200).map { world.query(Random(1000 + it), equalWeights = false) }
            val full = queries.map { world.full(it) }
            for (limit in listOf(20, 50, 100, 200, 500)) {
                var same = 0
                var overlap = 0.0
                queries.forEachIndexed { i, q ->
                    val capped = world.capped(q, limit)
                    if (capped == full[i]) same++
                    overlap += if (full[i].isEmpty()) 1.0 else capped.intersect(full[i].toSet()).size.toDouble() / full[i].size
                }
                println("[후보 상한] 상품=$size N=$limit 순서까지 동일=${same * 100 / queries.size}% 상위20 겹침=${"%.1f".format(overlap * 100 / queries.size)}%")
            }
        }
    }

    private data class Query(val tagScores: Map<String, Double>, val category: Category?)

    private inner class World(products: Int, seed: Int) {
        private val tags = (1..98).map { "tag$it" }
        private val categories = Category.entries
        private val catalog: List<ProductEntity>
        private val featuresById: Map<Long, Set<String>>

        init {
            val rnd = Random(seed)
            val weights = tags.indices.map { 1.0 / (it + 1) }
            val total = weights.sum()
            fun pick(): String {
                var r = rnd.nextDouble() * total
                for (i in tags.indices) { r -= weights[i]; if (r <= 0) return tags[i] }
                return tags.last()
            }
            catalog = (1L..products).map { id ->
                ProductEntity(1L, 1000L, "p$id", "i", "l", categories[rnd.nextInt(categories.size)], ClothType.T_SHIRT)
                    .apply { this.id = id }
            }
            featuresById = catalog.associate { p ->
                val n = rnd.nextInt(3, 8)
                val set = mutableSetOf<String>()
                while (set.size < n) set += pick()
                p.id to set
            }
        }

        fun query(rnd: Random, equalWeights: Boolean): Query {
            val picked = tags.shuffled(rnd).take(rnd.nextInt(2, 4))
            return Query(
                picked.associateWith { if (equalWeights) 1.0 else 0.6 + 0.4 * rnd.nextDouble() },
                if (rnd.nextInt(3) == 0) categories[rnd.nextInt(categories.size)] else null,
            )
        }

        // 기존 : 태그가 하나라도 겹치는 모든 상품 (id순)
        fun full(q: Query): List<Long> = rank(catalog.filter { featuresById.getValue(it.id).any(q.tagScores::containsKey) }, q)

        // 상한 : SQL과 같은 규칙 — 카테고리 필터 후 겹친 태그 수 desc, id asc 상위 limit개를 다시 id순으로
        fun capped(q: Query, limit: Int): List<Long> {
            val top = catalog
                .filter { q.category == null || it.category == q.category }
                .map { it to featuresById.getValue(it.id).count(q.tagScores::containsKey) }
                .filter { it.second > 0 }
                .sortedWith(compareByDescending<Pair<ProductEntity, Int>> { it.second }.thenBy { it.first.id })
                .take(limit)
                .map { it.first }
                .sortedBy { it.id }
            return rank(top, q)
        }

        private fun rank(candidates: List<ProductEntity>, q: Query): List<Long> =
            ranker.rank(candidates, emptyMap(), featuresById, q.tagScores, q.category, null)
                .take(SearchValues.RESULT_LIMIT)
                .map { it.product.id }
    }
}
