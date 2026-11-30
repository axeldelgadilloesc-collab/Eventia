package com.example.eventia.data.repository

import com.example.eventia.data.auth.SessionManager
import com.example.eventia.data.remote.EventiaApiService
import com.example.eventia.data.remote.dto.LoginRequestDto
import com.example.eventia.data.remote.dto.RegisterRequestDto
import com.example.eventia.data.remote.mapper.toDomain
import com.example.eventia.domain.model.User
import com.example.eventia.domain.repository.AuthRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class AuthRepositoryImpl @Inject constructor(
    private val apiService: EventiaApiService,
    private val sessionManager: SessionManager
) : AuthRepository {

    override val token: StateFlow<String?> = sessionManager.token

    override val isAuthenticated: Flow<Boolean> = sessionManager.token.map { !it.isNullOrBlank() }

    override val currentUser: StateFlow<User?> = sessionManager.currentUser

    override val isSessionLoaded: StateFlow<Boolean> = sessionManager.isSessionLoaded

    override val sessionExpiredEvents: SharedFlow<Unit> = sessionManager.sessionExpiredEvents

    override suspend fun login(email: String, password: String): User {
        val response = apiService.login(
            LoginRequestDto(
                email = email.trim(),
                password = password
            )
        )
        val initialUser = response.user?.toDomain()
        sessionManager.saveSession(token = response.token, user = initialUser)
        return initialUser ?: apiService.getMe().toDomain().also { sessionManager.updateUser(it) }
    }

    override suspend fun register(name: String, email: String, password: String): User {
        val response = apiService.register(
            RegisterRequestDto(
                name = name.trim(),
                email = email.trim(),
                password = password
            )
        )
        val initialUser = response.user?.toDomain()
        sessionManager.saveSession(token = response.token, user = initialUser)
        return initialUser ?: apiService.getMe().toDomain().also { sessionManager.updateUser(it) }
    }

    override suspend fun fetchCurrentUser(): User? {
        val currentToken = sessionManager.getTokenForRequest()
        if (currentToken.isNullOrBlank()) {
            return null
        }
        val user = apiService.getMe().toDomain()
        sessionManager.updateUser(user)
        return user
    }

    override suspend fun logout() {
        sessionManager.clearSession()
    }
}
