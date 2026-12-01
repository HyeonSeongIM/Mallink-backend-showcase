package com.mallink.mallinkbe.core.api.v1.response

data class ProductInfo(
    val productId: Long,
    val mallId: Long,
    val productPrice: Long,
    val productName: String,
    val productImage: String,
    val productCategory: String,
    val productClothType: String
) {
}
