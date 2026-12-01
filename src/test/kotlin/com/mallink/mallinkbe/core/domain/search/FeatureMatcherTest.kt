package com.mallink.mallinkbe.core.domain.search

import com.mallink.mallinkbe.support.AIGenerator
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.mockito.BDDMockito.given
import org.mockito.Mock
import org.mockito.junit.jupiter.MockitoExtension
import org.mockito.kotlin.any
import org.mockito.kotlin.never
import org.mockito.kotlin.verify
import kotlin.test.assertEquals

@ExtendWith(MockitoExtension::class)
class FeatureMatcherTest {

    @Mock
    lateinit var aiGenerator: AIGenerator

    private fun matcher() = FeatureMatcher(aiGenerator, 0.7)

    @Test
    fun `빈 키워드면 match를 호출하지 않는다`() {
        assertEquals(ProductFeatures(emptyList()), matcher().match(listOf(" ", "")))
        verify(aiGenerator, never()).match(any())
    }

    @Test
    fun `trim과 중복 제거 후 한 번만 보낸다`() {
        given(aiGenerator.match(listOf("페미닌", "행궁동"))).willReturn(emptyList())

        matcher().match(listOf(" 페미닌", "페미닌", "행궁동"))

        verify(aiGenerator).match(listOf("페미닌", "행궁동"))
    }

    @Test
    fun `임계값 미만은 canonical을 null로 두고 score는 남긴다`() {
        given(aiGenerator.match(listOf("여성스러운", "행궁동"))).willReturn(
            listOf(FeatureMapping("여성스러운", "페미닌", 0.91), FeatureMapping("행궁동", "홍대", 0.42))
        )

        val result = matcher().match(listOf("여성스러운", "행궁동"))

        assertEquals(listOf(FeatureMapping("여성스러운", "페미닌", 0.91), FeatureMapping("행궁동", null, 0.42)), result.mappings)
        assertEquals(listOf("페미닌"), result.processedFeatures)
    }

    @Test
    fun `검색어를 1어절과 인접 2어절로 나누고 공백과 중복은 정리한다`() {
        assertEquals(
            listOf("결혼식", "하늘하늘한", "원피스", "결혼식 하늘하늘한", "하늘하늘한 원피스"),
            FeatureMatcher.ngrams("  결혼식  하늘하늘한 원피스 "),
        )
        assertEquals(listOf("와이드", "진", "와이드 진", "진 와이드"), FeatureMatcher.ngrams("와이드 진 와이드"))
        assertEquals(emptyList(), FeatureMatcher.ngrams("   "))
    }
}
