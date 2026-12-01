package com.mallink.mallinkbe.storage.db.core

import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@DataJpaTest
class ProductFeatureRepositoryTest {

    @Autowired
    lateinit var featureRepository: FeatureRepository

    @Autowired
    lateinit var productFeatureRepository: ProductFeatureRepository

    // data.sql이 features/products_feature를 명시 id로 시드해서 새로 insert하면 PK가 충돌 — 시드 데이터로 검증
    @Test
    fun `요청한 상품들의 feature 이름만 상품 id와 함께 조회한다`() {
        val requested = listOf(1L, 2L)
        val featureNameById = featureRepository.findAll().associate { it.id to it.feature }
        val expected = productFeatureRepository.findAll()
            .filter { it.productId in requested }
            .map { it.productId to featureNameById.getValue(it.featureId) }
            .toSet()

        val result = productFeatureRepository.findFeatureNames(requested)
            .map { it.productId to it.feature }
            .toSet()

        assertTrue(expected.isNotEmpty())
        assertEquals(expected, result)
    }

    @Autowired
    lateinit var productRepository: ProductRepository

    // 시드 데이터 기준 기대값 : category 필터 -> 겹친 태그 수 desc -> id asc 상위 limit
    @Test
    fun `요청한 feature가 많이 겹치는 상품 id를 상한만큼 조회한다`() {
        val featureNameById = featureRepository.findAll().associate { it.id to it.feature }
        val requested = productFeatureRepository.findAll().groupBy { it.featureId }
            .entries.sortedByDescending { it.value.size }.take(3).map { featureNameById.getValue(it.key) }.toSet()

        fun expected(category: String?, limit: Int): List<Long> {
            val categoryById = productRepository.findAll().associate { it.id to it.category.name }
            return productFeatureRepository.findAll()
                .filter { featureNameById.getValue(it.featureId) in requested }
                .filter { category == null || categoryById[it.productId] == category }
                .groupingBy { it.productId }.eachCount()
                .entries.sortedWith(compareByDescending<Map.Entry<Long, Int>> { it.value }.thenBy { it.key })
                .take(limit).map { it.key }
        }

        val all = productFeatureRepository.findTopProductIdsByFeatureNames(requested, null, null, 100)
        val limited = productFeatureRepository.findTopProductIdsByFeatureNames(requested, null, null, 2)
        val category = categoryOf(all.first())
        val byCategory = productFeatureRepository.findTopProductIdsByFeatureNames(requested, category, null, 100)

        assertTrue(all.size > 2)
        assertEquals(expected(null, 100), all)
        assertEquals(expected(null, 2), limited)
        assertEquals(expected(category, 100), byCategory)
    }

    @Test
    fun `clothType 조건을 주면 그 품목 상품만 조회한다`() {
        val featureNames = featureRepository.findAll().map { it.feature }.toSet()
        val product = productRepository.findById(
            productFeatureRepository.findTopProductIdsByFeatureNames(featureNames, null, null, 1).first()
        ).get()

        val result = productFeatureRepository.findTopProductIdsByFeatureNames(featureNames, null, product.clothType.name, 100)

        assertTrue(result.isNotEmpty())
        assertTrue(productRepository.findAllById(result).all { it.clothType == product.clothType })
    }

    // 광고 추천 : Redis 최근 검색 태그 이름 -> feature id
    @Test
    fun `태그 이름으로 feature를 조회하고 없는 이름은 무시한다`() {
        val seeded = featureRepository.findAll().take(2)

        val result = featureRepository.findByFeatureIn(seeded.map { it.feature } + "없는태그")

        assertEquals(seeded.map { it.id }.toSet(), result.map { it.id }.toSet())
    }

    // 광고 추천 : 광고 상품 중 그 feature를 가진 연결만
    @Test
    fun `요청한 feature와 상품에 모두 해당하는 연결만 조회한다`() {
        val all = productFeatureRepository.findAll()
        val featureIds = all.map { it.featureId }.distinct().take(2)
        val productIds = all.map { it.productId }.distinct().take(3)
        val expected = all.filter { it.featureId in featureIds && it.productId in productIds }
            .map { it.productId to it.featureId }.toSet()

        val result = productFeatureRepository.findByFeatureIdInAndProductIdIn(featureIds, productIds)
            .map { it.productId to it.featureId }.toSet()

        assertTrue(expected.isNotEmpty())
        assertEquals(expected, result)
    }

    private fun categoryOf(productId: Long) = productRepository.findById(productId).get().category.name
}
