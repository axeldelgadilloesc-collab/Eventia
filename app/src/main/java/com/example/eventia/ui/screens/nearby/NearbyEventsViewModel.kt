package com.example.eventia.ui.screens.nearby

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.eventia.data.location.LocationProvider
import com.example.eventia.domain.location.NearbyEvent
import com.example.eventia.domain.location.NearbyEventsCalculator
import com.example.eventia.domain.location.UserLocation
import com.example.eventia.domain.repository.EventRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import retrofit2.HttpException
import java.io.IOException
import javax.inject.Inject

data class NearbyEventsUiState(
    val hasPermission: Boolean = false,
    val permissionDenied: Boolean = false,
    val userLocation: UserLocation? = null,
    val nearbyEvents: List<NearbyEvent> = emptyList(),
    val isLoading: Boolean = false,
    val isShowingCachedData: Boolean = false,
    val errorMessage: String? = null
)

@HiltViewModel
class NearbyEventsViewModel @Inject constructor(
    private val eventRepository: EventRepository,
    private val locationProvider: LocationProvider
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        NearbyEventsUiState(hasPermission = locationProvider.hasLocationPermission())
    )
    val uiState: StateFlow<NearbyEventsUiState> = _uiState.asStateFlow()

    fun syncPermissionAndLoadIfNeeded() {
        val granted = locationProvider.hasLocationPermission()
        _uiState.update { current ->
            current.copy(
                hasPermission = granted,
                permissionDenied = if (granted) false else current.permissionDenied
            )
        }
        if (granted && _uiState.value.userLocation == null && !_uiState.value.isLoading) {
            refreshNearbyEvents()
        }
    }

    fun onPermissionResult(granted: Boolean) {
        if (granted) {
            _uiState.update {
                it.copy(
                    hasPermission = true,
                    permissionDenied = false,
                    errorMessage = null
                )
            }
            refreshNearbyEvents()
        } else {
            _uiState.update {
                it.copy(
                    hasPermission = false,
                    permissionDenied = true,
                    isLoading = false
                )
            }
        }
    }

    fun refreshNearbyEvents() {
        if (!locationProvider.hasLocationPermission()) {
            _uiState.update {
                it.copy(
                    hasPermission = false,
                    isLoading = false
                )
            }
            return
        }

        if (_uiState.value.isLoading) return

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    hasPermission = true,
                    permissionDenied = false,
                    isLoading = true,
                    errorMessage = null
                )
            }

            try {
                val location = locationProvider.getCurrentLocation()
                if (location == null) {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = "No pudimos obtener tu ubicación actual. Verifica que el GPS esté activado e inténtalo de nuevo."
                        )
                    }
                    return@launch
                }

                val result = eventRepository.getEventsWithCache()
                val sorted = NearbyEventsCalculator.sortEventsByDistance(
                    events = result.events,
                    userLocation = location
                )

                _uiState.update {
                    it.copy(
                        userLocation = location,
                        nearbyEvents = sorted,
                        isShowingCachedData = result.isFromCache,
                        isLoading = false,
                        errorMessage = null
                    )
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
                        errorMessage = "Ocurrió un error inesperado al calcular los eventos cercanos."
                    )
                }
            }
        }
    }
}
