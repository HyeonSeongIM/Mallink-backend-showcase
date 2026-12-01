package com.mallink.mallinkbe.core.domain.product

import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Component

@Component
class ImageHandler(
    @Value("\${r2.public-url}") private val publicUrl: String,
) {
    // [#12] feat : 이미지 URL 만들기
    fun resolve(key: String): String {
        return "$publicUrl/$key"
    }
}