package com.mallink.mallinkbe.core.api.v1.response

data class AdProductResponse(
    val productId: Long,
    val prompt: String,
    val mallId: Long,
    val productName: String,
    val productPrice: Long,
    val productImage: String,
    val productLink: String,
    val productCategory: String,
    val productClothType: String,
)
