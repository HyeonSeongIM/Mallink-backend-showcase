package com.mallink.mallinkbe.core.domain.recommend

import com.mallink.mallinkbe.core.domain.recommend.AdRecommender.Companion.userKey
import org.springframework.data.redis.core.StringRedisTemplate
import org.springframework.stereotype.Component

@Component
class ProductUseRedis(
    private val redis: StringRedisTemplate,
) {
    // 최근 검색 태그 queue (최신 먼저, 검색 간 중복 포함 = 가중치)
    fun getFeaturesByUser(userId: Long): List<String> {
        return redis
            .opsForList()
            .range(userKey(userId), 0, -1)
            .orEmpty()
            .filterNotNull()
    }
}