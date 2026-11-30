package com.example.eventia.ui.screens.catalog

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.eventia.data.network.ConnectivityObserver
import com.example.eventia.domain.model.Category
import com.example.eventia.domain.model.Event
import com.example.eventia.domain.repository.EventRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import retrofit2.HttpException
import java.io.IOException
import javax.inject.Inject

data class EventCatalogUiState(
    val events: List<Event> = emptyList(),
    val categories: List<Category> = emptyList(),
    val favoriteIds: Set<Int> = emptySet(),
    val searchQuery: String = "",
    val selectedCategoryId: Int? = null,
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val isOffline: Boolean = false,
    val isShowingCachedData: Boolean = false,
    val lastSyncedAt: Long? = null,
    val errorMessage: String? = null,
    val nonBlockingError: String? = null,
    val removedFavoriteForUndo: Event? = null
) {
    val hasActiveFilters: Boolean
        get() = searchQuery.isNotBlank() || selectedCategoryId != null

    val isEmpty: Boolean
        get() = !isLoading && errorMessage == null && events.isEmpty()
}

@HiltViewModel
class EventCatalogViewModel @Inject constructor(
    private val eventRepository: EventRepository,
    private val connectivityObserver: ConnectivityObserver
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        EventCatalogUiState(isOffline = !connectivityObserver.isOnline.value)
    )
    val uiState: StateFlow<EventCatalogUiState> = _uiState.asStateFlow()

    private var searchJob: Job? = null
    private var loadJob: Job? = null
    private var wasOffline = !connectivityObserver.isOnline.value

    init {
        observeFavorites()
        observeConnectivity()
        loadCategories()
        loadEvents(isRefresh = false)
    }

    private fun observeFavorites() {
        viewModelScope.launch {
            eventRepository.observeFavoriteIds().collect { ids ->
                _uiState.update { it.copy(favoriteIds = ids) }
            }
        }
    }

    private fun observeConnectivity() {
        viewModelScope.launch {
            connectivityObserver.isOnline.collect { online ->
                _uiState.update { it.copy(isOffline = !online) }
                if (wasOffline && online) {
                    // Al recuperar la conexión, sincronizamos automáticamente con el backend
                    refresh()
                }
                wasOffline = !online
            }
        }
    }

    fun onSearchQueryChange(query: String) {
        _uiState.update { it.copy(searchQuery = query, nonBlockingError = null) }
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            delay(SEARCH_DEBOUNCE_MS)
            loadEvents(isRefresh = false)
        }
    }

    fun onCategorySelected(categoryId: Int?) {
        val nextCategory = if (_uiState.value.selectedCategoryId == categoryId) null else categoryId
        _uiState.update { it.copy(selectedCategoryId = nextCategory, nonBlockingError = null) }
        searchJob?.cancel()
        loadEvents(isRefresh = false)
    }

    fun clearFilters() {
        searchJob?.cancel()
        _uiState.update {
            it.copy(
                searchQuery = "",
                selectedCategoryId = null,
                nonBlockingError = null
            )
        }
        loadEvents(isRefresh = false)
    }

    fun refresh() {
        if (_uiState.value.categories.isEmpty() || _uiState.value.isShowingCachedData) {
            loadCategories()
        }
        loadEvents(isRefresh = _uiState.value.events.isNotEmpty())
    }

    fun toggleFavorite(event: Event) {
        viewModelScope.launch {
            val added = eventRepository.toggleFavorite(event)
            if (!added) {
                _uiState.update { it.copy(removedFavoriteForUndo = event) }
            }
        }
    }

    fun restoreFavorite(event: Event) {
        viewModelScope.launch {
            eventRepository.addFavorite(event)
            _uiState.update { it.copy(removedFavoriteForUndo = null) }
        }
    }

    fun clearFavoriteUndo() {
        _uiState.update { it.copy(removedFavoriteForUndo = null) }
    }

    fun clearNonBlockingError() {
        _uiState.update { it.copy(nonBlockingError = null) }
    }

    private fun loadCategories() {
        viewModelScope.launch {
            try {
                val categories = eventRepository.getCategories()
                _uiState.update { it.copy(categories = categories) }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // Si falla la carga de categorías, el catálogo puede seguir mostrando eventos
            }
        }
    }

    private fun loadEvents(isRefresh: Boolean) {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            _uiState.update { current ->
                current.copy(
                    isLoading = !isRefresh,
                    isRefreshing = isRefresh,
                    errorMessage = if (isRefresh) current.errorMessage else null,
                    nonBlockingError = null
                )
            }

            try {
                val state = _uiState.value
                val result = eventRepository.getEventsWithCache(
                    query = state.searchQuery,
                    categoryId = state.selectedCategoryId
                )
                _uiState.update {
                    it.copy(
                        events = result.events,
                        isShowingCachedData = result.isFromCache,
                        lastSyncedAt = result.lastUpdatedAt,
                        isLoading = false,
                        isRefreshing = false,
                        errorMessage = null
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val message = mapErrorMessage(e)
                _uiState.update { current ->
                    if (isRefresh && current.events.isNotEmpty()) {
                        current.copy(
                            isLoading = false,
                            isRefreshing = false,
                            nonBlockingError = message
                        )
                    } else {
                        current.copy(
                            isLoading = false,
                            isRefreshing = false,
                            errorMessage = message
                        )
                    }
                }
            }
        }
    }

    private fun mapErrorMessage(error: Exception): String {
        return when (error) {
            is IOException -> "No pudimos conectarnos al servidor. Revisa tu conexión a Internet e inténtalo de nuevo."
            is HttpException -> "El servidor respondió con un error (${error.code()}). Inténtalo nuevamente."
            else -> "Ocurrió un error inesperado al cargar los eventos."
        }
    }

    companion object {
        const val SEARCH_DEBOUNCE_MS = 300L
    }
}
