package com.example.eventia.ui.screens.attendances

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.eventia.domain.model.Event
import com.example.eventia.domain.repository.EventRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import retrofit2.HttpException
import java.io.IOException
import javax.inject.Inject

sealed interface MyAttendancesUiState {
    data object Loading : MyAttendancesUiState
    data class Success(val events: List<Event>) : MyAttendancesUiState
    data class Error(val message: String) : MyAttendancesUiState
}

@HiltViewModel
class MyAttendancesViewModel @Inject constructor(
    private val eventRepository: EventRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow<MyAttendancesUiState>(MyAttendancesUiState.Loading)
    val uiState: StateFlow<MyAttendancesUiState> = _uiState.asStateFlow()

    init {
        loadAttendances()
    }

    fun loadAttendances() {
        viewModelScope.launch {
            _uiState.value = MyAttendancesUiState.Loading
            try {
                val events = eventRepository.getMyAttendances()
                _uiState.value = MyAttendancesUiState.Success(events)
            } catch (e: CancellationException) {
                throw e
            } catch (_: IOException) {
                _uiState.value = MyAttendancesUiState.Error(
                    "No pudimos conectarnos al servidor. Revisa tu conexion."
                )
            } catch (e: HttpException) {
                _uiState.value = MyAttendancesUiState.Error(
                    "Error del servidor (${e.code()}). Intentalo nuevamente."
                )
            } catch (_: Exception) {
                _uiState.value = MyAttendancesUiState.Error(
                    "Ocurrio un error inesperado."
                )
            }
        }
    }
}