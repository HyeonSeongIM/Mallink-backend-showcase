package com.mallink.mallinkbe.storage.db.core

import jakarta.persistence.Entity
import jakarta.persistence.Table

@Entity
@Table(name = "ad_product")
class AdProductEntity(
    val productId: Long,
    val prompt: String,
) : BaseEntity()
