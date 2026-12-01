package com.mallink.mallinkbe.core.domain.search

import org.junit.jupiter.api.Test
import java.io.File
import kotlin.test.assertEquals

class PromptValuesTest {

    // Mallink-ML experiments/one-call-embed/prompts/v3.py 를 렌더링한 결과 (enum 목록 포함). 실험에서 측정한 프롬프트와 글자 단위로 같아야 숫자를 쓸 수 있다
    @Test
    fun `검색 파서 프롬프트는 고정본(extract-v5)과 같다`() {
        val expected = File(javaClass.getResource("/prompts/extract-v5.txt")!!.toURI()).readText()
        assertEquals(expected, PromptValues.PRODUCT_PARSE)
    }
}
