package com.example.eventia

import com.example.eventia.data.local.dao.CatalogCacheDao
import com.example.eventia.data.local.dao.FavoriteEventDao
import com.example.eventia.data.local.entity.CachedCategoryEntity
import com.example.eventia.data.local.entity.CachedEventEntity
import com.example.eventia.data.local.entity.FavoriteEventEntity
import com.example.eventia.data.remote.EventiaApiService
import com.example.eventia.data.remote.dto.AuthResponseDto
import com.example.eventia.data.remote.dto.CategoryDto
import com.example.eventia.data.remote.dto.EventDto
import com.example.eventia.data.remote.dto.EventVenueDto
import com.example.eventia.data.remote.dto.LoginRequestDto
import com.example.eventia.data.remote.dto.RegisterRequestDto
import com.example.eventia.data.remote.dto.UserDto
import com.example.eventia.data.remote.dto.VenueDto
import com.example.eventia.data.repository.EventRepositoryImpl
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

class EventRepositoryCacheTest {

    @Test
    fun getEventsWithCache_savesToCacheAndFallsBackWhenOffline() = runBlocking {
        val fakeApi = FakeEventiaApiService(
            events = listOf(
                sampleEventDto(id = 1, title = "Feria del Libro", categoryId = 1, categoryName = "Cultura"),
                sampleEventDto(id = 2, title = "Festival de Jazz", categoryId = 2, categoryName = "Música")
            )
        )
        val favoriteDao = FakeFavoriteEventDao()
        val cacheDao = FakeCatalogCacheDao()
        val repository = EventRepositoryImpl(fakeApi, favoriteDao, cacheDao)

        // Primera carga online: debe guardar en caché y retornar isFromCache = false
        val onlineResult = repository.getEventsWithCache()
        assertFalse(onlineResult.isFromCache)
        assertEquals(2, onlineResult.events.size)
        assertEquals(2, cacheDao.getAllEvents().size)

        // Simulamos pérdida de conexión
        fakeApi.shouldThrowIo = true

        // Sin filtros: debe devolver los 2 eventos cacheados con isFromCache = true
        val offlineAll = repository.getEventsWithCache()
        assertTrue(offlineAll.isFromCache)
        assertEquals(listOf(1, 2), offlineAll.events.map { it.id })

        // Con búsqueda y categoría offline: debe filtrar localmente sobre el caché
        val offlineFiltered = repository.getEventsWithCache(query = "jazz", categoryId = 2)
        assertTrue(offlineFiltered.isFromCache)
        assertEquals(listOf(2), offlineFiltered.events.map { it.id })
    }

    @Test(expected = IOException::class)
    fun getEventsWithCache_throwsWhenOfflineAndCacheIsEmpty() {
        runBlocking {
            val fakeApi = FakeEventiaApiService(emptyList()).apply { shouldThrowIo = true }
            val repository = EventRepositoryImpl(
                fakeApi,
                FakeFavoriteEventDao(),
                FakeCatalogCacheDao()
            )
            repository.getEventsWithCache()
        }
    }

    @Test
    fun toggleFavorite_persistsAndRemovesOfflineWithoutNetwork() = runBlocking {
        val fakeApi = FakeEventiaApiService(
            events = listOf(sampleEventDto(id = 10, title = "Danza Folklórica", categoryId = 1, categoryName = "Cultura"))
        )
        val favoriteDao = FakeFavoriteEventDao()
        val cacheDao = FakeCatalogCacheDao()
        val repository = EventRepositoryImpl(fakeApi, favoriteDao, cacheDao)

        val onlineEvents = repository.getEventsWithCache().events
        val event = onlineEvents.first()

        // Desconectamos la red
        fakeApi.shouldThrowIo = true

        // Agregar a favoritos sin conexión
        val added = repository.toggleFavorite(event)
        assertTrue(added)
        assertEquals(setOf(10), repository.observeFavoriteIds().first())
        assertEquals(listOf(10), repository.observeFavorites().first().map { it.id })

        // También podemos consultar el detalle offline
        val offlineDetail = repository.getEventById(10)
        assertEquals("Danza Folklórica", offlineDetail.title)

        // Quitar de favoritos sin conexión
        val stillFavorite = repository.toggleFavorite(event)
        assertFalse(stillFavorite)
        assertTrue(repository.observeFavorites().first().isEmpty())
    }

    private fun sampleEventDto(
        id: Int,
        title: String,
        categoryId: Int,
        categoryName: String
    ): EventDto {
        return EventDto(
            id = id,
            title = title,
            summary = "Resumen de $title",
            description = "Descripción de $title",
            startsAt = "2026-12-01T18:00:00-04:00",
            endsAt = null,
            category = CategoryDto(id = categoryId, name = categoryName),
            imageUrl = null,
            venue = EventVenueDto(
                id = id,
                name = "Lugar $id",
                address = "Dirección $id",
                lat = -17.39,
                lng = -66.15
            ),
            capacity = 100,
            availableSpots = 40
        )
    }

    private class FakeEventiaApiService(
        private val events: List<EventDto>
    ) : EventiaApiService {
        var shouldThrowIo: Boolean = false

        override suspend fun register(request: RegisterRequestDto): AuthResponseDto =
            throw UnsupportedOperationException()

        override suspend fun login(request: LoginRequestDto): AuthResponseDto =
            throw UnsupportedOperationException()

        override suspend fun getMe(): UserDto =
            throw UnsupportedOperationException()

        override suspend fun getEvents(query: String?, categoryId: Int?): List<EventDto> {
            if (shouldThrowIo) throw IOException("Sin conexión")
            return events
        }

        override suspend fun getEventById(id: Int): EventDto {
            if (shouldThrowIo) throw IOException("Sin conexión")
            return events.first { it.id == id }
        }

        override suspend fun attendEvent(id: Int): EventDto =
            throw UnsupportedOperationException()

        override suspend fun cancelAttendance(id: Int): EventDto =
            throw UnsupportedOperationException()

        override suspend fun getMyAttendances(): List<EventDto> = emptyList()

        override suspend fun getCategories(): List<CategoryDto> {
            if (shouldThrowIo) throw IOException("Sin conexión")
            return events.map { it.category }.distinctBy { it.id }
        }

        override suspend fun getVenues(): List<VenueDto> = emptyList()
        override suspend fun getVenueById(id: Int): VenueDto = throw UnsupportedOperationException()
        override suspend fun getVenueEvents(id: Int): List<EventDto> = emptyList()
    }

    private class FakeFavoriteEventDao : FavoriteEventDao {
        private val items = MutableStateFlow<Map<Int, FavoriteEventEntity>>(emptyMap())

        override fun observeAll(): Flow<List<FavoriteEventEntity>> =
            items.map { it.values.sortedByDescending { e -> e.savedAt } }

        override fun observeFavoriteIds(): Flow<List<Int>> =
            items.map { it.keys.toList() }

        override suspend fun getById(id: Int): FavoriteEventEntity? = items.value[id]

        override suspend fun upsert(entity: FavoriteEventEntity) {
            items.value = items.value + (entity.id to entity)
        }

        override suspend fun deleteById(eventId: Int) {
            items.value = items.value - eventId
        }
    }

    private class FakeCatalogCacheDao : CatalogCacheDao {
        private val events = mutableMapOf<Int, CachedEventEntity>()
        private val categories = mutableMapOf<Int, CachedCategoryEntity>()

        override suspend fun getAllEvents(): List<CachedEventEntity> =
            events.values.sortedBy { it.startsAt }

        override suspend fun getEventById(id: Int): CachedEventEntity? = events[id]

        override suspend fun getLastCachedAt(): Long? =
            events.values.maxOfOrNull { it.cachedAt }

        override suspend fun upsertEvents(events: List<CachedEventEntity>) {
            events.forEach { this.events[it.id] = it }
        }

        override suspend fun clearEvents() {
            events.clear()
        }

        override suspend fun getAllCategories(): List<CachedCategoryEntity> =
            categories.values.sortedBy { it.id }

        override suspend fun upsertCategories(categories: List<CachedCategoryEntity>) {
            categories.forEach { this.categories[it.id] = it }
        }

        override suspend fun clearCategories() {
            categories.clear()
        }
    }
}
