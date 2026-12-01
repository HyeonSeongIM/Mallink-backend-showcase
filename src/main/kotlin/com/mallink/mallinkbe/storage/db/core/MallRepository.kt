package com.mallink.mallinkbe.storage.db.core

import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.stereotype.Repository

@Repository
interface MallRepository : JpaRepository<MallEntity, Long> {

    fun findAllByOrderByNameAsc(): List<MallEntity>
}