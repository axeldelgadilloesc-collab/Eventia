package com.example.eventia.data.local

import androidx.room3.Database
import androidx.room3.RoomDatabase
import com.example.eventia.data.local.dao.CatalogCacheDao
import com.example.eventia.data.local.dao.FavoriteEventDao
import com.example.eventia.data.local.entity.CachedCategoryEntity
import com.example.eventia.data.local.entity.CachedEventEntity
import com.example.eventia.data.local.entity.FavoriteEventEntity

@Database(
    entities = [
        FavoriteEventEntity::class,
        CachedEventEntity::class,
        CachedCategoryEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class EventiaDatabase : RoomDatabase() {
    abstract fun favoriteEventDao(): FavoriteEventDao
    abstract fun catalogCacheDao(): CatalogCacheDao

    companion object {
        const val DB_NAME = "eventia-db"
    }
}
