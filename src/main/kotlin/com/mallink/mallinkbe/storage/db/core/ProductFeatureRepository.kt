package com.mallink.mallinkbe.storage.db.core

import com.mallink.mallinkbe.core.domain.product.ProductFeatureName
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param

interface ProductFeatureRepository : JpaRepository<ProductFeatureEntity, Long> {
    // [#42] feat : 벡터 후보 상품들의 feature 이름 일괄 조회 (리랭킹용)
    @Query(
        """
        SELECT pf.product_id AS productId, f.feature AS feature
        FROM products_feature pf
        JOIN features f ON f.id = pf.feature_id
        WHERE pf.product_id IN (:productIds)
        """, nativeQuery = true
    )
    fun findFeatureNames(@Param("productIds") productIds: List<Long>): List<ProductFeatureName>

    // [#42] feat : 추출 태그를 가진 상품 (폴백 후보군)
    // 겹친 태그 수 desc -> id asc 상위 limit개 — 랭커의 category/clothType 필터를 먼저 걸어야 상한 안에 맞는 상품이 남음
    @Query(
        """
        SELECT pf.product_id
        FROM products_feature pf
        JOIN features f ON f.id = pf.feature_id
        JOIN products p ON p.id = pf.product_id
        WHERE f.feature IN (:featureNames)
          AND (:category IS NULL OR p.category = :category)
          AND (:clothType IS NULL OR p.cloth_type = :clothType)
        GROUP BY pf.product_id
        ORDER BY COUNT(*) DESC, pf.product_id
        LIMIT :limit
        """, nativeQuery = true
    )
    fun findTopProductIdsByFeatureNames(
        @Param("featureNames") featureNames: Collection<String>,
        @Param("category") category: String?,
        @Param("clothType") clothType: String?,
        @Param("limit") limit: Int,
    ): List<Long>

    // 광고 추천 : 광고 상품(productIds) 중 사용자 최근 검색 태그(featureIds)를 가진 연결 — 인덱스 (feature_id, product_id)
    fun findByFeatureIdInAndProductIdIn(featureIds: Collection<Long>, productIds: Collection<Long>): List<ProductFeatureEntity>
}
