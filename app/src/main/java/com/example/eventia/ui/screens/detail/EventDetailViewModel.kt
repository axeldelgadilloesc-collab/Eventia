package com.example.eventia.ui.screens.detail

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.eventia.domain.model.Event
import com.example.eventia.domain.repository.AuthRepository
import com.example.eventia.domain.repository.EventFullException
import com.example.eventia.domain.repository.EventRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import retrofit2.HttpException
import java.io.IOException
import javax.inject.Inject

sealed interface EventDetailUiState {
    data object Loading : EventDetailUiState
    data class Success(val event: Event) : EventDetailUiState
    data class Error(val message: String) : EventDetailUiState
}

@HiltViewModel
class EventDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val eventRepository: EventRepository,
    private val authRepository: AuthRepository
) : ViewModel() {

    private val eventId: Int = checkNotNull(savedStateHandle["eventId"])

    private val _uiState = MutableStateFlow<EventDetailUiState>(EventDetailUiState.Loading)
    val uiState: StateFlow<EventDetailUiState> = _uiState.asStateFlow()

    val isFavorite: StateFlow<Boolean> = eventRepository.observeFavoriteIds()
        .map { ids -> eventId in ids }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = false
        )

    private val isAuthenticated: StateFlow<Boolean> = authRepository.isAuthenticated
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = !authRepository.token.value.isNullOrBlank()
        )

    private val _isAttendanceSubmitting = MutableStateFlow(false)
    val isAttendanceSubmitting: StateFlow<Boolean> = _isAttendanceSubmitting.asStateFlow()

    private val _attendanceMessage = MutableStateFlow<String?>(null)
    val attendanceMessage: StateFlow<String?> = _attendanceMessage.asStateFlow()

    private val _navigateToLoginEvent = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val navigateToLoginEvent: SharedFlow<Unit> = _navigateToLoginEvent.asSharedFlow()

    private val _removedFavoriteForUndo = MutableStateFlow<Event?>(null)
    val removedFavoriteForUndo: StateFlow<Event?> = _removedFavoriteForUndo.asStateFlow()

    init {
        loadEvent()
        viewModelScope.launch {
            authRepository.isAuthenticated
                .distinctUntilChanged()
                .drop(1)
                .collect { authenticated ->
                    if (authenticated) {
                        loadEvent()
                    }
                }
        }
    }

    fun onAttendanceActionClick() {
        val currentEvent = (_uiState.value as? EventDetailUiState.Success)?.event ?: return
        val hasToken = !authRepository.token.value.isNullOrBlank() || isAuthenticated.value
        if (!hasToken) {
            _navigateToLoginEvent.tryEmit(Unit)
            return
        }

        if (_isAttendanceSubmitting.value) return

        val currentlyAttending = currentEvent.isAttending == true
        if (!currentlyAttending && currentEvent.availableSpots <= 0) {
            _attendanceMessage.value = "Este evento ya no tiene cupos disponibles."
            return
        }

        viewModelScope.launch {
            _isAttendanceSubmitting.value = true
            try {
                val updated = if (currentlyAttending) {
                    eventRepository.cancelAttendance(eventId)
                } else {
                    eventRepository.attendEvent(eventId)
                }
                _uiState.value = EventDetailUiState.Success(updated)
                _attendanceMessage.value = if (currentlyAttending) {
                    "Inscripcion cancelada."
                } else {
                    "Te inscribiste al evento."
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: EventFullException) {
                _attendanceMessage.value = e.message ?: "Este evento ya no tiene cupos disponibles."
                loadEvent()
            } catch (_: IOException) {
                _attendanceMessage.value = "No pudimos conectarnos al servidor. Revisa tu conexion."
            } catch (e: HttpException) {
                if (e.code() != 401) {
                    _attendanceMessage.value = "No se pudo actualizar la inscripcion (${e.code()})."
                }
            } catch (_: Exception) {
                _attendanceMessage.value = "Ocurrio un error inesperado al procesar tu inscripcion."
            } finally {
                _isAttendanceSubmitting.value = false
            }
        }
    }

    fun clearAttendanceMessage() {
        _attendanceMessage.value = null
    }

    fun toggleFavorite() {
        val currentEvent = (uiState.value as? EventDetailUiState.Success)?.event ?: return
        viewModelScope.launch {
            val added = eventRepository.toggleFavorite(currentEvent)
            if (!added) {
                _removedFavoriteForUndo.value = currentEvent
            }
        }
    }

    fun restoreFavorite(event: Event) {
        viewModelScope.launch {
            eventRepository.addFavorite(event)
            _removedFavoriteForUndo.value = null
        }
    }

    fun clearFavoriteUndo() {
        _removedFavoriteForUndo.value = null
    }

    fun loadEvent() {
        viewModelScope.launch {
            _uiState.value = EventDetailUiState.Loading
            try {
                val event = eventRepository.getEventById(eventId)
                _uiState.value = EventDetailUiState.Success(event)
            } catch (e: CancellationException) {
                throw e
            } catch (_: IOException) {
                _uiState.value = EventDetailUiState.Error(
                    "No pudimos conectarnos al servidor. Revisa tu conexion e intentalo de nuevo."
                )
            } catch (e: HttpException) {
                val message = if (e.code() == 404) {
                    "Este evento ya no esta disponible."
                } else {
                    "El servidor respondio con un error (${e.code()}). Intentalo nuevamente."
                }
                _uiState.value = EventDetailUiState.Error(message)
            } catch (_: Exception) {
                _uiState.value = EventDetailUiState.Error(
                    "Ocurrio un error inesperado al cargar el detalle del evento."
                )
            }
        }
    }
}