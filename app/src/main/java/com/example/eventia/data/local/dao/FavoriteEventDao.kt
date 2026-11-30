package com.example.eventia.data.local.dao

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.OnConflictStrategy
import androidx.room3.Query
import com.example.eventia.data.local.entity.FavoriteEventEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface FavoriteEventDao {

    @Query("SELECT * FROM favorite_events ORDER BY savedAt DESC")
    fun observeAll(): Flow<List<FavoriteEventEntity>>

    @Query("SELECT id FROM favorite_events")
    fun observeFavoriteIds(): Flow<List<Int>>

    @Query("SELECT * FROM favorite_events WHERE id = :id LIMIT 1")
    suspend fun getById(id: Int): FavoriteEventEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: FavoriteEventEntity)

    @Query("DELETE FROM favorite_events WHERE id = :eventId")
    suspend fun deleteById(eventId: Int)
}
