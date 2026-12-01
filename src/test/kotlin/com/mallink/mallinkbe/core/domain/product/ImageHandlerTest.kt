package com.mallink.mallinkbe.core.domain.product

import org.junit.jupiter.api.Test
import kotlin.test.assertEquals

class ImageHandlerTest {

    private fun imageHandler() = ImageHandler("https://cdn.example.com")

    @Test
    fun `공개 URL과 key를 결합해 이미지 URL을 만든다`() {
        val result = imageHandler().resolve("products/1.jpg")

        assertEquals("https://cdn.example.com/products/1.jpg", result)
    }
}
