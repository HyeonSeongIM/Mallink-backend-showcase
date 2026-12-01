package com.mallink.mallinkbe.storage.db.core

import com.mallink.mallinkbe.storage.db.core.enum.Category
import com.mallink.mallinkbe.storage.db.core.enum.ClothType
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.Table

@Entity
@Table(name = "products")
class ProductEntity(
    val mallId: Long,
    val price: Long,
    val name: String,
    val imageUrl: String,
    val productLink: String,

    @Enumerated(EnumType.STRING)
    val category: Category,

    @Enumerated(EnumType.STRING)
    val clothType: ClothType,
) : BaseEntity()
