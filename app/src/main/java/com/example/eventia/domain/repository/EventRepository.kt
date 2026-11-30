package com.example.eventia.domain.repository

import com.example.eventia.domain.model.Category
import com.example.eventia.domain.model.Event
import kotlinx.coroutines.flow.Flow

data class EventsLoadResult(
    val events: List<Event>,
    val isFromCache: Boolean,
    val lastUpdatedAt: Long? = null
)

class EventFullException(message: String) : Exception(message)

interface EventRepository {
    suspend fun getEvents(
        query: String? = null,
        categoryId: Int? = null
    ): List<Event>

    suspend fun getEventsWithCache(
        query: String? = null,
        categoryId: Int? = null
    ): EventsLoadResult

    suspend fun getEventById(id: Int): Event

    suspend fun getCategories(): List<Category>

    fun observeFavoriteIds(): Flow<Set<Int>>

    fun observeFavorites(): Flow<List<Event>>

    suspend fun addFavorite(event: Event)

    suspend fun removeFavorite(eventId: Int)

    suspend fun toggleFavorite(event: Event): Boolean

    suspend fun attendEvent(eventId: Int): Event

    suspend fun cancelAttendance(eventId: Int): Event

    suspend fun getMyAttendances(): List<Event>
}
