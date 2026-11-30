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
import com.example.eventia.domain.repository.EventFullException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException

class AttendanceTest {

    private fun makeEventDto(id: Int, isAttending: Boolean, spots: Int = 50): EventDto {
        return EventDto(
            id = id,
            title = "Evento $id",
            summary = null,
            description = null,
            startsAt = "2026-12-01T18:00:00-04:00",
            endsAt = null,
            category = CategoryDto(id = 1, name = "Cultura"),
            imageUrl = null,
            venue = EventVenueDto(
                id = id,
                name = "Lugar $id",
                address = "Direccion $id",
                lat = -17.39,
                lng = -66.15
            ),
            capacity = 100,
            availableSpots = spots,
            isAttending = isAttending
        )
    }

    @Test
    fun attendEvent_success_returnsEventWithIsAttendingTrue() = runBlocking {
        val eventId = 1
        val updatedDto = makeEventDto(id = eventId, isAttending = true, spots = 49)
        val fakeApi = FakeAttendanceApiService(
            events = listOf(makeEventDto(id = eventId, isAttending = false, spots = 50)),
            attendResult = updatedDto
        )
        val repo = EventRepositoryImpl(fakeApi, FakeEmptyFavoriteDao(), FakeEmptyCacheDao())
        val result = repo.attendEvent(eventId)
        assertTrue(result.isAttending == true)
        assertEquals(49, result.availableSpots)
    }

    @Test(expected = EventFullException::class)
    fun attendEvent_409_throwsEventFullException(): Unit = runBlocking {
        val eventId = 2
        val fakeApi = FakeAttendanceApiService(
            events = listOf(makeEventDto(id = eventId, isAttending = false, spots = 0)),
            attendThrows409 = true
        )
        val repo = EventRepositoryImpl(fakeApi, FakeEmptyFavoriteDao(), FakeEmptyCacheDao())
        repo.attendEvent(eventId)
    }

    @Test
    fun cancelAttendance_success_returnsEventWithIsAttendingFalse() = runBlocking {
        val eventId = 3
        val updatedDto = makeEventDto(id = eventId, isAttending = false, spots = 51)
        val fakeApi = FakeAttendanceApiService(
            events = listOf(makeEventDto(id = eventId, isAttending = true, spots = 50)),
            cancelResult = updatedDto
        )
        val repo = EventRepositoryImpl(fakeApi, FakeEmptyFavoriteDao(), FakeEmptyCacheDao())
        val result = repo.cancelAttendance(eventId)
        assertFalse(result.isAttending == true)
        assertEquals(51, result.availableSpots)
    }

    @Test
    fun getMyAttendances_success_returnsAttendedEvents() = runBlocking {
        val myEvents = listOf(
            makeEventDto(id = 1, isAttending = true),
            makeEventDto(id = 2, isAttending = true)
        )
        val fakeApi = FakeAttendanceApiService(
            events = myEvents,
            myAttendances = myEvents
        )
        val repo = EventRepositoryImpl(fakeApi, FakeEmptyFavoriteDao(), FakeEmptyCacheDao())
        val result = repo.getMyAttendances()
        assertEquals(2, result.size)
        assertTrue(result.all { it.isAttending == true })
    }

    // ---- Fakes ----

    private class FakeAttendanceApiService(
        private val events: List<EventDto>,
        private val attendResult: EventDto? = null,
        private val cancelResult: EventDto? = null,
        private val myAttendances: List<EventDto> = emptyList(),
        private val attendThrows409: Boolean = false
    ) : EventiaApiService {

        override suspend fun register(request: RegisterRequestDto): AuthResponseDto =
            throw UnsupportedOperationException()

        override suspend fun login(request: LoginRequestDto): AuthResponseDto =
            throw UnsupportedOperationException()

        override suspend fun getMe(): UserDto =
            throw UnsupportedOperationException()

        override suspend fun getEvents(query: String?, categoryId: Int?): List<EventDto> = events

        override suspend fun getEventById(id: Int): EventDto =
            events.first { it.id == id }

        override suspend fun attendEvent(id: Int): EventDto {
            if (attendThrows409) {
                val errorBody = """{"code":"EVENT_FULL","message":"Sin cupos.","fields":{}}"""
                    .toResponseBody()
                throw HttpException(Response.error<EventDto>(409, errorBody))
            }
            return attendResult ?: throw IOException("No attendResult set")
        }

        override suspend fun cancelAttendance(id: Int): EventDto =
            cancelResult ?: throw IOException("No cancelResult set")

        override suspend fun getMyAttendances(): List<EventDto> = myAttendances

        override suspend fun getCategories(): List<CategoryDto> = emptyList()

        override suspend fun getVenues(): List<VenueDto> = emptyList()

        override suspend fun getVenueById(id: Int): VenueDto =
            throw UnsupportedOperationException()

        override suspend fun getVenueEvents(id: Int): List<EventDto> = emptyList()
    }

    private class FakeEmptyFavoriteDao : FavoriteEventDao {
        private val items = MutableStateFlow<Map<Int, FavoriteEventEntity>>(emptyMap())

        override fun observeAll(): Flow<List<FavoriteEventEntity>> =
            items.map { it.values.toList() }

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

    private class FakeEmptyCacheDao : CatalogCacheDao {
        private val events = mutableMapOf<Int, CachedEventEntity>()
        private val categories = mutableMapOf<Int, CachedCategoryEntity>()

        override suspend fun getAllEvents(): List<CachedEventEntity> = events.values.toList()
        override suspend fun getEventById(id: Int): CachedEventEntity? = events[id]
        override suspend fun getLastCachedAt(): Long? = events.values.maxOfOrNull { it.cachedAt }

        override suspend fun upsertEvents(events: List<CachedEventEntity>) {
            events.forEach { this.events[it.id] = it }
        }

        override suspend fun clearEvents() { events.clear() }

        override suspend fun getAllCategories(): List<CachedCategoryEntity> = categories.values.toList()
        override suspend fun upsertCategories(categories: List<CachedCategoryEntity>) {
            categories.forEach { this.categories[it.id] = it }
        }
        override suspend fun clearCategories() { categories.clear() }
    }
}