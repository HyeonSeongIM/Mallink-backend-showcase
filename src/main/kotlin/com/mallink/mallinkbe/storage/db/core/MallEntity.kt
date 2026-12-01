package com.mallink.mallinkbe.storage.db.core

import jakarta.persistence.Entity
import jakarta.persistence.Table

@Entity
@Table(name = "mall")
class MallEntity(
    val name: String,
    val link: String,
) : BaseEntity()