package com.mallink.mallinkbe.core.api.v1.response

data class PromptProductInfo(
    val promptId: Long,
    val prompt: String,
    val products: List<ProductInfo>,
)
