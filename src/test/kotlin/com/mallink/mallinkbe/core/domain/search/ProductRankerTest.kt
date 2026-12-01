package com.mallink.mallinkbe.core.domain.search

import com.mallink.mallinkbe.storage.db.core.ProductEntity
import com.mallink.mallinkbe.storage.db.core.enum.Category
import com.mallink.mallinkbe.storage.db.core.enum.ClothType
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals

class ProductRankerTest {

    @Test
    fun `category와 clothType이 주어지면 둘 다 일치하는 후보만 남긴다`() {
        val pants = product(1L, Category.BOTTOM, ClothType.SLACKS)
        val jacket = product(2L, Category.OUTER, ClothType.JACKET)
        val leather = product(3L, Category.OUTER, ClothType.LEATHER_JACKET)
        val featuresById = mapOf(1L to setOf("스트릿"), 2L to setOf("스트릿"), 3L to setOf("스트릿"))

        val result = ProductRanker().rank(
            listOf(pants, jacket, leather), emptyMap(), featuresById, tags("스트릿"), Category.OUTER, ClothType.LEATHER_JACKET,
        )

        assertEquals(listOf(leather), result.map { it.product })
    }

    @Test
    fun `clothType이 카테고리 수준 fallback 값이면 clothType 필터를 건너뛰고 category로만 거른다`() {
        val jeans = product(1L, Category.BOTTOM, ClothType.JEANS)
        val slacks = product(2L, Category.BOTTOM, ClothType.SLACKS)
        val hoodie = product(3L, Category.TOP, ClothType.HOODIE)
        val featuresById = mapOf(1L to setOf("데일리"), 2L to setOf("데일리"), 3L to setOf("데일리"))

        val result = ProductRanker().rank(
            listOf(jeans, slacks, hoodie), emptyMap(), featuresById, tags("데일리"), Category.BOTTOM, ClothType.BOTTOM,
        )

        assertEquals(listOf(jeans, slacks), result.map { it.product })
    }

    @Test
    fun `category 없이 clothType만 fallback 값이어도 clothType 필터를 건너뛴다`() {
        val jeans = product(1L, Category.BOTTOM, ClothType.JEANS)
        val hoodie = product(2L, Category.TOP, ClothType.HOODIE)
        val featuresById = mapOf(1L to setOf("데일리"), 2L to setOf("데일리"))

        val result = ProductRanker().rank(
            listOf(jeans, hoodie), emptyMap(), featuresById, tags("데일리"), null, ClothType.BOTTOM,
        )

        assertEquals(listOf(jeans, hoodie), result.map { it.product })
    }

    @Test
    fun `category와 clothType이 없으면 필터 없이 점수만 본다`() {
        val pants = product(1L, Category.BOTTOM, ClothType.SLACKS)
        val jacket = product(2L, Category.OUTER, ClothType.JACKET)
        val featuresById = mapOf(1L to setOf("스트릿"), 2L to setOf("스트릿"))

        val result = ProductRanker().rank(
            listOf(pants, jacket), emptyMap(), featuresById, tags("스트릿"), null, null)

        assertEquals(listOf(pants, jacket), result.map { it.product })
    }

    @Test
    fun `태그 매칭 점수 합이 큰 순으로 정렬하고 동점이면 입력 순서를 유지한다`() {
        val oneTag = product(1L, Category.OUTER, ClothType.JACKET)
        val twoTags = product(2L, Category.OUTER, ClothType.JACKET)
        val oneTagLater = product(3L, Category.OUTER, ClothType.JACKET) // oneTag와 동점, 입력상 뒤
        val featuresById = mapOf(
            1L to setOf("스트릿", "미니멀"),
            2L to setOf("스트릿", "빈티지"),
            3L to setOf("빈티지"),
        )

        val result = ProductRanker().rank(
            listOf(oneTag, twoTags, oneTagLater), emptyMap(), featuresById, tags("스트릿", "빈티지"), null, null,
        )

        assertEquals(listOf(twoTags, oneTag, oneTagLater), result.map { it.product })
    }

    @Test
    fun `블로그 예시 - 러블리 0_91과 0_74 중 하나만 가진 86은 둘 다 가진 112보다 뒤`() {
        val p86 = product(86L, Category.TOP, ClothType.HOODIE)
        val p112 = product(112L, Category.TOP, ClothType.HOODIE)
        val featuresById = mapOf(86L to setOf("러블리"), 112L to setOf("러블리", "페미닌"))

        val result = ProductRanker().rank(
            listOf(p86, p112), mapOf(86L to 0.5, 112L to 0.5), featuresById, mapOf("러블리" to 0.91, "페미닌" to 0.74), null, null,
        )

        assertEquals(listOf(p112, p86), result.map { it.product })
    }

    @Test
    fun `겹치는 태그가 없어도 결과에 남는다`() {
        val first = product(1L, Category.OUTER, ClothType.JACKET)
        val second = product(2L, Category.OUTER, ClothType.JACKET) // feature 맵에 없음

        val result = ProductRanker().rank(
            listOf(first, second), mapOf(1L to 0.9, 2L to 0.8), mapOf(1L to setOf("미니멀")), tags("스트릿"), null, null,
        )

        assertEquals(listOf(first, second), result.map { it.product })
    }

    @Test
    fun `벡터 점수가 모두 같으면 vecNorm은 1`() {
        val only = product(1L, Category.OUTER, ClothType.JACKET)

        val result = ProductRanker().rank(listOf(only), mapOf(1L to 0.3), emptyMap(), emptyMap(), null, null)

        assertEquals(listOf(only), result.map { it.product })
    }

    @Test
    fun `A가 비면 벡터 순서를 유지한다`() {
        val low = product(1L, Category.OUTER, ClothType.JACKET)
        val high = product(2L, Category.OUTER, ClothType.JACKET)
        val mid = product(3L, Category.OUTER, ClothType.JACKET)

        val result = ProductRanker().rank(
            listOf(low, high, mid), mapOf(1L to 0.3, 2L to 0.5, 3L to 0.4), emptyMap(), emptyMap(), null, null,
        )

        assertEquals(listOf(high, mid, low), result.map { it.product })
    }

    @Test
    fun `벡터가 약해도 태그가 많이 겹치면 앞선다`() {
        val vectorOnly = product(1L, Category.OUTER, ClothType.JACKET)
        val tagged = product(2L, Category.OUTER, ClothType.JACKET)
        val far = product(3L, Category.OUTER, ClothType.JACKET) // 후보가 둘뿐이면 min-max가 0과 1로 벌려 놓아 동점이 됨

        val result = ProductRanker(alpha = 0.5, beta = 0.5).rank(
            listOf(vectorOnly, tagged, far), mapOf(1L to 0.31, 2L to 0.30, 3L to 0.10), mapOf(2L to setOf("시크")), tags("시크"), null, null,
        )

        assertEquals(listOf(tagged, vectorOnly, far), result.map { it.product })
    }

    @Test
    fun `피처 로그용으로 원본 벡터 점수와 태그 점수를 함께 반환한다`() {
        val vector = product(1L, Category.OUTER, ClothType.JACKET)
        val tagOnly = product(2L, Category.OUTER, ClothType.JACKET) // 벡터 hit 없음 → vectorScore null

        val result = ProductRanker().rank(
            listOf(vector, tagOnly), mapOf(1L to 0.42), mapOf(2L to setOf("시크")), mapOf("시크" to 0.8, "미니멀" to 0.2), null, null,
        )

        assertEquals(setOf(RankedProduct(vector, 0.42, 0.0), RankedProduct(tagOnly, null, 0.8)), result.toSet())
    }

    private fun tags(vararg names: String) = names.associateWith { 1.0 }

    private fun product(id: Long, category: Category, clothType: ClothType) = ProductEntity(
        mallId = 1L,
        price = 10000L,
        name = "상품-$id",
        imageUrl = "products/$id.jpg",
        productLink = "https://www.musinsa.com/products/$id",
        category = category,
        clothType = clothType,
    ).apply { this.id = id }
}
