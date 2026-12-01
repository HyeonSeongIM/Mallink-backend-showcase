package com.mallink.mallinkbe.core.domain.product

import com.mallink.mallinkbe.storage.db.core.ProductEntity

// featuresById : 후보 상품별 등록 태그, products : 후보 상품 (벡터 hit이 있으면 유사도순)
data class Candidates(
    val featuresById: Map<Long, Set<String>>,
    val products: List<ProductEntity>,
)
