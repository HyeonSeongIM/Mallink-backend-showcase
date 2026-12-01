package com.mallink.mallinkbe.storage.db.core

import org.springframework.data.domain.Pageable
import org.springframework.data.domain.Slice
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import org.springframework.stereotype.Repository

@Repository
interface ProductRepository : JpaRepository<ProductEntity, Long> {
    // [#27] 전체 상품 - id 커서 기반 (cursor 이후로 최신 등록 순, cursor 가 null 이면 첫 페이지)
    @Query("SELECT p FROM ProductEntity p WHERE (:cursor IS NULL OR p.id < :cursor) ORDER BY p.id DESC")
    fun findByCursor(@Param("cursor") cursor: Long?, pageable: Pageable): Slice<ProductEntity>

    // 사이트맵용 — 전체 상품, 최근 수정 순
    fun findAllByOrderByUpdatedAtDesc(): List<ProductEntity>
}