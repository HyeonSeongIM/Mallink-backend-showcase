package com.mallink.mallinkbe.storage.db.core

import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.stereotype.Repository

@Repository
interface FeatureRepository : JpaRepository<FeatureEntity, Long> {
    // 광고 추천 : Redis 최근 검색 태그 이름 -> feature
    fun findByFeatureIn(features: Collection<String?>): List<FeatureEntity>
}