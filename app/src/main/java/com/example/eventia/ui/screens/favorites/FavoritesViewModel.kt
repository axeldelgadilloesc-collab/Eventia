package com.example.eventia.ui.screens.favorites

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.eventia.data.network.ConnectivityObserver
import com.example.eventia.domain.model.Event
import com.example.eventia.domain.repository.EventRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class FavoritesUiState(
    val favorites: List<Event> = emptyList(),
    val isOffline: Boolean = false,
    val removedFavoriteForUndo: Event? = null
)

@HiltViewModel
class FavoritesViewModel @Inject constructor(
    private val eventRepository: EventRepository,
    connectivityObserver: ConnectivityObserver
) : ViewModel() {

    private val removedFavoriteForUndo = MutableStateFlow<Event?>(null)

    val uiState: StateFlow<FavoritesUiState> = combine(
        eventRepository.observeFavorites(),
        connectivityObserver.isOnline,
        removedFavoriteForUndo
    ) { favorites, isOnline, undoEvent ->
        FavoritesUiState(
            favorites = favorites,
            isOffline = !isOnline,
            removedFavoriteForUndo = undoEvent
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = FavoritesUiState(isOffline = !connectivityObserver.isOnline.value)
    )

    fun removeFavorite(event: Event) {
        viewModelScope.launch {
            eventRepository.removeFavorite(event.id)
            removedFavoriteForUndo.value = event
        }
    }

    fun restoreFavorite(event: Event) {
        viewModelScope.launch {
            eventRepository.addFavorite(event)
            removedFavoriteForUndo.value = null
        }
    }

    fun clearFavoriteUndo() {
        removedFavoriteForUndo.value = null
    }
}
