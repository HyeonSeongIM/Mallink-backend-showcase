package com.mallink.mallinkbe.core.api.v1.response

data class ProductDetailInfo(
    val productId: Long,
    val mallId: Long,
    val mallLink: String,
    val productLink: String,
    val productPrice: Long,
    val productName: String,
    val productImage: String,
    val productCategory: String,
    val productClothType: String,
)
