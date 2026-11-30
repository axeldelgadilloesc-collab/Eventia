package com.example.eventia.domain.repository

import com.example.eventia.domain.model.User
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow

interface AuthRepository {
    val token: StateFlow<String?>
    val isAuthenticated: Flow<Boolean>
    val currentUser: StateFlow<User?>
    val isSessionLoaded: StateFlow<Boolean>
    val sessionExpiredEvents: SharedFlow<Unit>

    suspend fun login(email: String, password: String): User

    suspend fun register(name: String, email: String, password: String): User

    suspend fun fetchCurrentUser(): User?

    suspend fun logout()
}
