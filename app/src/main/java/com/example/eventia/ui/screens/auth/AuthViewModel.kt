package com.example.eventia.ui.screens.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.eventia.data.remote.ApiErrorParser
import com.example.eventia.domain.repository.AuthRepository
import com.example.eventia.domain.validation.AuthValidator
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

data class AuthUiState(
    val name: String = "",
    val email: String = "",
    val password: String = "",
    val nameError: String? = null,
    val emailError: String? = null,
    val passwordError: String? = null,
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val isAuthSuccess: Boolean = false
)

@HiltViewModel
class AuthViewModel @Inject constructor(
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    fun onNameChange(value: String) {
        _uiState.update { it.copy(name = value, nameError = null, errorMessage = null) }
    }

    fun onEmailChange(value: String) {
        _uiState.update { it.copy(email = value, emailError = null, errorMessage = null) }
    }

    fun onPasswordChange(value: String) {
        _uiState.update { it.copy(password = value, passwordError = null, errorMessage = null) }
    }

    fun login() {
        val current = _uiState.value
        val emailErr = AuthValidator.validateEmail(current.email)
        val passErr = AuthValidator.validatePassword(current.password)

        if (emailErr != null || passErr != null) {
            _uiState.update {
                it.copy(
                    emailError = emailErr,
                    passwordError = passErr,
                    errorMessage = null
                )
            }
            return
        }

        submitAuth {
            authRepository.login(current.email, current.password)
        }
    }

    fun register() {
        val current = _uiState.value
        val nameErr = AuthValidator.validateName(current.name)
        val emailErr = AuthValidator.validateEmail(current.email)
        val passErr = AuthValidator.validatePassword(current.password)

        if (nameErr != null || emailErr != null || passErr != null) {
            _uiState.update {
                it.copy(
                    nameError = nameErr,
                    emailError = emailErr,
                    passwordError = passErr,
                    errorMessage = null
                )
            }
            return
        }

        submitAuth {
            authRepository.register(current.name, current.email, current.password)
        }
    }

    private fun submitAuth(block: suspend () -> Unit) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            try {
                block()
                _uiState.update { it.copy(isLoading = false, isAuthSuccess = true) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: HttpException) {
                val parsed = ApiErrorParser.parse(e)
                _uiState.update { current ->
                    current.copy(
                        isLoading = false,
                        nameError = parsed.fieldErrors["name"] ?: current.nameError,
                        emailError = parsed.fieldErrors["email"] ?: current.emailError,
                        passwordError = parsed.fieldErrors["password"] ?: current.passwordError,
                        errorMessage = if (parsed.fieldErrors.isEmpty()) {
                            parsed.message ?: "No se pudo completar la autenticación (${e.code()})."
                        } else {
                            parsed.message
                        }
                    )
                }
            } catch (_: IOException) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = "No pudimos conectarnos al servidor. Revisa tu conexión a Internet."
                    )
                }
            } catch (_: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = "Ocurrió un error inesperado al autenticar."
                    )
                }
            }
        }
    }
}
