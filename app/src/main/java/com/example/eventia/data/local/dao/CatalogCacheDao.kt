package com.example.eventia.data.local.dao

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.OnConflictStrategy
import androidx.room3.Query
import androidx.room3.Transaction
import com.example.eventia.data.local.entity.CachedCategoryEntity
import com.example.eventia.data.local.entity.CachedEventEntity

@Dao
interface CatalogCacheDao {

    @Query("SELECT * FROM cached_events ORDER BY startsAt ASC")
    suspend fun getAllEvents(): List<CachedEventEntity>

    @Query("SELECT * FROM cached_events WHERE id = :id LIMIT 1")
    suspend fun getEventById(id: Int): CachedEventEntity?

    @Query("SELECT MAX(cachedAt) FROM cached_events")
    suspend fun getLastCachedAt(): Long?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertEvents(events: List<CachedEventEntity>)

    @Query("DELETE FROM cached_events")
    suspend fun clearEvents()

    @Transaction
    suspend fun replaceAllEvents(events: List<CachedEventEntity>) {
        clearEvents()
        if (events.isNotEmpty()) {
            upsertEvents(events)
        }
    }

    @Query("SELECT * FROM cached_categories ORDER BY id ASC")
    suspend fun getAllCategories(): List<CachedCategoryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCategories(categories: List<CachedCategoryEntity>)

    @Query("DELETE FROM cached_categories")
    suspend fun clearCategories()

    @Transaction
    suspend fun replaceAllCategories(categories: List<CachedCategoryEntity>) {
        clearCategories()
        if (categories.isNotEmpty()) {
            upsertCategories(categories)
        }
    }
}
