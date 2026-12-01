package com.mallink.mallinkbe.storage.db.core

import jakarta.persistence.Entity
import jakarta.persistence.Table

@Entity
@Table(name = "product_prompt")
class ProductPromptEntity (

    val productId: Long,

    val promptId: Long,

) : BaseEntity()