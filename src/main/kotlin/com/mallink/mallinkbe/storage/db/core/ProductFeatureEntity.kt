package com.mallink.mallinkbe.storage.db.core

import jakarta.persistence.Entity
import jakarta.persistence.Index
import jakarta.persistence.Table

// 인덱스 없으면 태그 조회마다 전체 스캔 — 부하 테스트(docs/2026-11-02-search-load-test.md)에서 검색 병목으로 확인
// (feature_id, product_id) : 태그 -> 상품 조회(findByFeatureNames)를 인덱스만으로 처리 (커버링)
// (product_id) : 상품 -> 태그 조회(findFeatureNames, 벡터 후보/광고 추천)
@Entity
@Table(
    name = "products_feature",
    indexes = [
        Index(name = "idx_products_feature_feature_product", columnList = "feature_id, product_id"),
        Index(name = "idx_products_feature_product", columnList = "product_id"),
    ],
)
class ProductFeatureEntity(

    val productId: Long,
    val featureId: Long

) : BaseEntity()
