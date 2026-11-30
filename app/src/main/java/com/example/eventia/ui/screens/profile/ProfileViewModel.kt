package com.example.eventia.ui.screens.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.eventia.domain.model.User
import com.example.eventia.domain.repository.AuthRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.IOException
import javax.inject.Inject

data class ProfileUiState(
    val isSessionLoaded: Boolean = false,
    val isAuthenticated: Boolean = false,
    val user: User? = null,
    val isLoadingUser: Boolean = false,
    val errorMessage: String? = null
)

@HiltViewModel
class ProfileViewModel @Inject constructor(
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _isLoadingUser = MutableStateFlow(false)
    private val _errorMessage = MutableStateFlow<String?>(null)

    private val _uiState = MutableStateFlow(ProfileUiState())
    val uiState: StateFlow<ProfileUiState> = _uiState.asStateFlow()

    init {
        observeAuth()
    }

    private fun observeAuth() {
        viewModelScope.launch {
            combine(
                authRepository.isSessionLoaded,
                authRepository.isAuthenticated,
                authRepository.currentUser,
                _isLoadingUser,
                _errorMessage
            ) { loaded, authenticated, user, loadingUser, error ->
                ProfileUiState(
                    isSessionLoaded = loaded,
                    isAuthenticated = authenticated,
                    user = user,
                    isLoadingUser = loadingUser,
                    errorMessage = error
                )
            }.collect { state ->
                _uiState.value = state
                if (state.isSessionLoaded && state.isAuthenticated && state.user == null && !state.isLoadingUser) {
                    loadCurrentUser()
                }
            }
        }
    }

    fun loadCurrentUser() {
        viewModelScope.launch {
            _isLoadingUser.value = true
            _errorMessage.value = null
            try {
                authRepository.fetchCurrentUser()
            } catch (e: CancellationException) {
                throw e
            } catch (_: IOException) {
                _errorMessage.value = "No pudimos actualizar tu perfil. Revisa tu conexión."
            } catch (_: Exception) {
                _errorMessage.value = "No pudimos cargar los datos de tu cuenta."
            } finally {
                _isLoadingUser.value = false
            }
        }
    }

    fun logout() {
        viewModelScope.launch {
            _errorMessage.value = null
            authRepository.logout()
        }
    }
}
