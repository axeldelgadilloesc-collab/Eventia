package com.example.eventia.ui.screens.map

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.eventia.domain.model.Category
import com.example.eventia.domain.model.Event
import com.example.eventia.domain.repository.EventRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import retrofit2.HttpException
import java.io.IOException
import javax.inject.Inject

data class MapUiState(
    val allEvents: List<Event> = emptyList(),
    val visibleEvents: List<Event> = emptyList(),
    val categories: List<Category> = emptyList(),
    val selectedCategoryId: Int? = null,
    val selectedEvent: Event? = null,
    val isLoading: Boolean = true,
    val errorMessage: String? = null
)

@HiltViewModel
class MapViewModel @Inject constructor(
    private val eventRepository: EventRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(MapUiState())
    val uiState: StateFlow<MapUiState> = _uiState.asStateFlow()

    init {
        loadMapData()
    }

    fun loadMapData() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            try {
                coroutineScope {
                    val eventsDeferred = async { eventRepository.getEvents() }
                    val categoriesDeferred = async {
                        runCatching { eventRepository.getCategories() }.getOrDefault(emptyList())
                    }
                    val events = eventsDeferred.await()
                    val categories = categoriesDeferred.await()

                    _uiState.update { current ->
                        val filtered = filterMapEvents(events, current.selectedCategoryId)
                        current.copy(
                            allEvents = events,
                            visibleEvents = filtered,
                            categories = categories.ifEmpty { current.categories },
                            selectedEvent = current.selectedEvent?.takeIf { sel ->
                                filtered.any { it.id == sel.id }
                            },
                            isLoading = false,
                            errorMessage = null
                        )
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: IOException) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = "No pudimos conectarnos al servidor. Revisa tu conexión a Internet e inténtalo de nuevo."
                    )
                }
            } catch (e: HttpException) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = "El servidor respondió con un error (${e.code()}). Inténtalo nuevamente."
                    )
                }
            } catch (_: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = "Ocurrió un error inesperado al cargar los eventos del mapa."
                    )
                }
            }
        }
    }

    fun onCategorySelected(categoryId: Int?) {
        _uiState.update { current ->
            val nextCategory = if (current.selectedCategoryId == categoryId) null else categoryId
            val filtered = filterMapEvents(current.allEvents, nextCategory)
            current.copy(
                selectedCategoryId = nextCategory,
                visibleEvents = filtered,
                selectedEvent = current.selectedEvent?.takeIf { sel ->
                    filtered.any { it.id == sel.id }
                }
            )
        }
    }

    fun selectEvent(event: Event?) {
        _uiState.update { it.copy(selectedEvent = event) }
    }

    companion object {
        fun hasValidCoordinates(lat: Double?, lng: Double?): Boolean {
            if (lat == null || lng == null) return false
            if (!lat.isFinite() || !lng.isFinite()) return false
            if (lat !in -90.0..90.0 || lng !in -180.0..180.0) return false
            if (lat == 0.0 && lng == 0.0) return false
            return true
        }

        fun filterMapEvents(events: List<Event>, categoryId: Int?): List<Event> {
            return events.filter { event ->
                val matchesCategory = categoryId == null || event.category.id == categoryId
                matchesCategory && hasValidCoordinates(event.venue.lat, event.venue.lng)
            }
        }
    }
}
