package com.mallink.mallinkbe.core.domain.search

import com.fasterxml.jackson.databind.ObjectMapper
import com.fasterxml.jackson.module.kotlin.readValue
import com.fasterxml.jackson.module.kotlin.registerKotlinModule
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals

class ProductFeaturesTest {

    @Test
    fun `매칭 응답의 mappings에서 canonical이 있는 값만 중복 없이 features로 쓴다`() {
        val response: ProductFeatures = ObjectMapper().registerKotlinModule().readValue(
            """{"mappings":[
                {"raw":"여성스러운","canonical":"페미닌"},
                {"raw":"이쁜","canonical":"페미닌"},
                {"raw":"행궁동","canonical":null}
            ]}"""
        )

        assertEquals(
            listOf(FeatureMapping("여성스러운", "페미닌"), FeatureMapping("이쁜", "페미닌"), FeatureMapping("행궁동", null)),
            response.mappings,
        )
        assertEquals(listOf("페미닌"), response.processedFeatures)
    }

    @Test
    fun `같은 canonical은 최대 score 하나만 센다`() {
        val features = ProductFeatures(
            listOf(FeatureMapping("여성스러운", "페미닌", 0.8), FeatureMapping("이쁜", "페미닌", 0.9), FeatureMapping("행궁동", null, 0.4))
        )

        assertEquals(mapOf("페미닌" to 0.9), features.tagScores)
    }
}
