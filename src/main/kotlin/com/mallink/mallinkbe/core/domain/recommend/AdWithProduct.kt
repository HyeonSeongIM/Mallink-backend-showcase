package com.mallink.mallinkbe.core.domain.recommend

import com.mallink.mallinkbe.storage.db.core.AdProductEntity
import com.mallink.mallinkbe.storage.db.core.ProductEntity

data class AdWithProduct(
    val adProduct: AdProductEntity,
    val product: ProductEntity,
)
