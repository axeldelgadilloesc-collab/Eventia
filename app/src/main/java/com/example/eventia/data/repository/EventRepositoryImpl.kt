package com.example.eventia.data.repository

import com.example.eventia.data.local.dao.CatalogCacheDao
import com.example.eventia.data.local.dao.FavoriteEventDao
import com.example.eventia.data.local.mapper.toCachedEntity
import com.example.eventia.data.local.mapper.toDomain
import com.example.eventia.data.local.mapper.toFavoriteEntity
import com.example.eventia.data.remote.ApiErrorParser
import com.example.eventia.data.remote.EventiaApiService
import com.example.eventia.data.remote.mapper.toDomain
import com.example.eventia.domain.model.Category
import com.example.eventia.domain.model.Event
import com.example.eventia.domain.repository.EventFullException
import com.example.eventia.domain.repository.EventRepository
import com.example.eventia.domain.repository.EventsLoadResult
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import retrofit2.HttpException
import javax.inject.Inject

class EventRepositoryImpl @Inject constructor(
    private val apiService: EventiaApiService,
    private val favoriteEventDao: FavoriteEventDao,
    private val catalogCacheDao: CatalogCacheDao
) : EventRepository {

    override suspend fun getEvents(
        query: String?,
        categoryId: Int?
    ): List<Event> {
        return getEventsWithCache(query = query, categoryId = categoryId).events
    }

    override suspend fun getEventsWithCache(
        query: String?,
        categoryId: Int?
    ): EventsLoadResult {
        val cleanQuery = query?.trim()?.takeIf { it.isNotEmpty() }
        return try {
            val events = apiService.getEvents(
                query = cleanQuery,
                categoryId = categoryId
            ).map { it.toDomain() }

            val now = System.currentTimeMillis()
            if (cleanQuery == null && categoryId == null) {
                catalogCacheDao.replaceAllEvents(events.map { it.toCachedEntity(now) })
            } else if (events.isNotEmpty()) {
                catalogCacheDao.upsertEvents(events.map { it.toCachedEntity(now) })
            }

            EventsLoadResult(
                events = events,
                isFromCache = false,
                lastUpdatedAt = now
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val cachedEvents = catalogCacheDao.getAllEvents().map { it.toDomain() }
            if (cachedEvents.isEmpty()) {
                throw e
            }

            val filtered = filterCachedEvents(
                events = cachedEvents,
                query = cleanQuery,
                categoryId = categoryId
            )
            EventsLoadResult(
                events = filtered,
                isFromCache = true,
                lastUpdatedAt = catalogCacheDao.getLastCachedAt()
            )
        }
    }

    override suspend fun getEventById(id: Int): Event {
        return try {
            val event = apiService.getEventById(id).toDomain()
            catalogCacheDao.upsertEvents(listOf(event.toCachedEntity()))
            event
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            catalogCacheDao.getEventById(id)?.toDomain()
                ?: favoriteEventDao.getById(id)?.toDomain()
                ?: throw e
        }
    }

    override suspend fun getCategories(): List<Category> {
        return try {
            val categories = apiService.getCategories().map { it.toDomain() }
            catalogCacheDao.replaceAllCategories(categories.map { it.toCachedEntity() })
            categories
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val cached = catalogCacheDao.getAllCategories().map { it.toDomain() }
            if (cached.isNotEmpty()) cached else throw e
        }
    }

    override fun observeFavoriteIds(): Flow<Set<Int>> {
        return favoriteEventDao.observeFavoriteIds().map { it.toSet() }
    }

    override fun observeFavorites(): Flow<List<Event>> {
        return favoriteEventDao.observeAll().map { entities ->
            entities.map { it.toDomain() }
        }
    }

    override suspend fun addFavorite(event: Event) {
        favoriteEventDao.upsert(event.toFavoriteEntity())
    }

    override suspend fun removeFavorite(eventId: Int) {
        favoriteEventDao.deleteById(eventId)
    }

    override suspend fun toggleFavorite(event: Event): Boolean {
        val existing = favoriteEventDao.getById(event.id)
        return if (existing != null) {
            favoriteEventDao.deleteById(event.id)
            false
        } else {
            favoriteEventDao.upsert(event.toFavoriteEntity())
            true
        }
    }

    override suspend fun attendEvent(eventId: Int): Event {
        return try {
            val updated = apiService.attendEvent(eventId).toDomain()
            syncUpdatedEventLocally(updated)
            updated
        } catch (e: CancellationException) {
            throw e
        } catch (e: HttpException) {
            val parsed = ApiErrorParser.parse(e)
            if (e.code() == 409 || parsed.code == "EVENT_FULL") {
                throw EventFullException(
                    parsed.message ?: "Este evento ya no tiene cupos disponibles."
                )
            }
            throw e
        }
    }

    override suspend fun cancelAttendance(eventId: Int): Event {
        val updated = apiService.cancelAttendance(eventId).toDomain()
        syncUpdatedEventLocally(updated)
        return updated
    }

    override suspend fun getMyAttendances(): List<Event> {
        return apiService.getMyAttendances().map { it.toDomain() }
    }

    private suspend fun syncUpdatedEventLocally(event: Event) {
        catalogCacheDao.upsertEvents(listOf(event.toCachedEntity()))
        val existingFav = favoriteEventDao.getById(event.id)
        if (existingFav != null) {
            favoriteEventDao.upsert(event.toFavoriteEntity(savedAt = existingFav.savedAt))
        }
    }

    companion object {
        internal fun filterCachedEvents(
            events: List<Event>,
            query: String?,
            categoryId: Int?
        ): List<Event> {
            val normalizedQuery = query?.trim()?.lowercase()?.takeIf { it.isNotEmpty() }
            return events.filter { event ->
                val matchesCategory = categoryId == null || event.category.id == categoryId
                val matchesQuery = normalizedQuery == null ||
                    event.title.lowercase().contains(normalizedQuery) ||
                    (event.summary?.lowercase()?.contains(normalizedQuery) == true) ||
                    (event.description?.lowercase()?.contains(normalizedQuery) == true) ||
                    event.venue.name.lowercase().contains(normalizedQuery) ||
                    event.category.name.lowercase().contains(normalizedQuery)
                matchesCategory && matchesQuery
            }
        }
    }
}
