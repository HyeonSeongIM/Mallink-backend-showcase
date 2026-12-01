package com.mallink.mallinkbe.storage.db.core

import org.springframework.data.jpa.repository.JpaRepository

interface PromptRepository : JpaRepository<PromptEntity, Long> {
    fun findTop20ByOrderByCreatedAtDesc(): List<PromptEntity>
}