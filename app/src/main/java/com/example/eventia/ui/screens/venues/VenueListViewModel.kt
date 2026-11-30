package com.example.eventia.ui.screens.venues

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.eventia.domain.model.Venue
import com.example.eventia.domain.repository.VenueRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import retrofit2.HttpException
import java.io.IOException
import javax.inject.Inject

sealed interface VenueListUiState {
    data object Loading : VenueListUiState
    data class Success(val venues: List<Venue>) : VenueListUiState
    data object Empty : VenueListUiState
    data class Error(val message: String) : VenueListUiState
}

@HiltViewModel
class VenueListViewModel @Inject constructor(
    private val venueRepository: VenueRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow<VenueListUiState>(VenueListUiState.Loading)
    val uiState: StateFlow<VenueListUiState> = _uiState.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private var allVenues: List<Venue> = emptyList()

    init {
        loadVenues()
    }

    fun onSearchQueryChange(query: String) {
        _searchQuery.value = query
        if (_uiState.value is VenueListUiState.Success) {
            _uiState.value = VenueListUiState.Success(filterVenuesByName(allVenues, query))
        }
    }

    fun loadVenues() {
        viewModelScope.launch {
            _uiState.value = VenueListUiState.Loading
            try {
                val venues = venueRepository.getVenues()
                allVenues = venues
                _uiState.value = if (venues.isEmpty()) {
                    VenueListUiState.Empty
                } else {
                    VenueListUiState.Success(filterVenuesByName(venues, _searchQuery.value))
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: IOException) {
                _uiState.value = VenueListUiState.Error(
                    "No pudimos conectarnos al servidor. Revisa tu conexión a Internet e inténtalo de nuevo."
                )
            } catch (e: HttpException) {
                _uiState.value = VenueListUiState.Error(
                    "El servidor respondió con un error (${e.code()}). Inténtalo nuevamente."
                )
            } catch (_: Exception) {
                _uiState.value = VenueListUiState.Error(
                    "Ocurrió un error inesperado al cargar los lugares."
                )
            }
        }
    }

    companion object {
        fun filterVenuesByName(venues: List<Venue>, query: String): List<Venue> {
            val normalized = query.trim()
            if (normalized.isEmpty()) return venues
            return venues.filter { venue ->
                venue.name.contains(normalized, ignoreCase = true)
            }
        }
    }
}
