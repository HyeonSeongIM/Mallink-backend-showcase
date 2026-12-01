package com.mallink.mallinkbe.storage.db.core

import org.springframework.data.jpa.repository.JpaRepository

interface ProductPromptRepository : JpaRepository<ProductPromptEntity, Long> {
    fun findByPromptIdIn(promptIds: List<Long>): List<ProductPromptEntity>
}