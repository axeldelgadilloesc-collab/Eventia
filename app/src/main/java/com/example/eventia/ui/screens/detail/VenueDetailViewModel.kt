package com.example.eventia.ui.screens.detail

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.eventia.domain.model.Event
import com.example.eventia.domain.model.Venue
import com.example.eventia.domain.repository.VenueRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import retrofit2.HttpException
import java.io.IOException
import javax.inject.Inject

sealed interface VenueDetailUiState {
    data object Loading : VenueDetailUiState
    data class Success(
        val venue: Venue,
        val events: List<Event>
    ) : VenueDetailUiState

    data class Error(val message: String) : VenueDetailUiState
}

@HiltViewModel
class VenueDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val venueRepository: VenueRepository
) : ViewModel() {

    private val venueId: Int = checkNotNull(savedStateHandle["venueId"])

    private val _uiState = MutableStateFlow<VenueDetailUiState>(VenueDetailUiState.Loading)
    val uiState: StateFlow<VenueDetailUiState> = _uiState.asStateFlow()

    init {
        loadVenueDetail()
    }

    fun loadVenueDetail() {
        viewModelScope.launch {
            _uiState.value = VenueDetailUiState.Loading
            try {
                coroutineScope {
                    val venueDeferred = async { venueRepository.getVenueById(venueId) }
                    val eventsDeferred = async { venueRepository.getVenueEvents(venueId) }
                    _uiState.value = VenueDetailUiState.Success(
                        venue = venueDeferred.await(),
                        events = eventsDeferred.await()
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: IOException) {
                _uiState.value = VenueDetailUiState.Error(
                    "No pudimos conectarnos al servidor. Revisa tu conexión e inténtalo de nuevo."
                )
            } catch (e: HttpException) {
                val message = if (e.code() == 404) {
                    "Este lugar ya no está disponible."
                } else {
                    "El servidor respondió con un error (${e.code()}). Inténtalo nuevamente."
                }
                _uiState.value = VenueDetailUiState.Error(message)
            } catch (_: Exception) {
                _uiState.value = VenueDetailUiState.Error(
                    "Ocurrió un error inesperado al cargar el lugar."
                )
            }
        }
    }
}
