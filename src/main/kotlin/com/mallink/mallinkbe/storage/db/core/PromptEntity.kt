package com.mallink.mallinkbe.storage.db.core

import jakarta.persistence.Entity
import jakarta.persistence.Table

@Entity
@Table(name = "prompt")
class PromptEntity (

    val prompt : String,

) : BaseEntity()