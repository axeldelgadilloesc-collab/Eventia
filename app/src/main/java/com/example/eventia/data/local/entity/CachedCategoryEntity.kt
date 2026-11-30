package com.example.eventia.data.local.entity

import androidx.room3.Entity
import androidx.room3.PrimaryKey

@Entity(tableName = "cached_categories")
data class CachedCategoryEntity(
    @PrimaryKey val id: Int,
    val name: String
)
