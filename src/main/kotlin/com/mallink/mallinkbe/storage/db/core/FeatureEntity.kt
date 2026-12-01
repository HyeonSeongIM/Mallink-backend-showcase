package com.mallink.mallinkbe.storage.db.core

import jakarta.persistence.Entity
import jakarta.persistence.Table

@Entity
@Table(name = "features")
class FeatureEntity(

    val feature: String

) : BaseEntity()