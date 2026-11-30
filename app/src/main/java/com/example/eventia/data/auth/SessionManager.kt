package com.example.eventia.data.auth

import com.example.eventia.data.local.TokenDataStore
import com.example.eventia.domain.model.User
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SessionManager @Inject constructor(
    private val tokenDataStore: TokenDataStore
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _token = MutableStateFlow<String?>(null)
    val token: StateFlow<String?> = _token.asStateFlow()

    private val _currentUser = MutableStateFlow<User?>(null)
    val currentUser: StateFlow<User?> = _currentUser.asStateFlow()

    private val _isSessionLoaded = MutableStateFlow(false)
    val isSessionLoaded: StateFlow<Boolean> = _isSessionLoaded.asStateFlow()

    private val _sessionExpiredEvents = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val sessionExpiredEvents: SharedFlow<Unit> = _sessionExpiredEvents.asSharedFlow()

    init {
        scope.launch {
            val savedToken = tokenDataStore.getToken()
            _token.value = savedToken
            _isSessionLoaded.value = true
        }
    }

    fun getTokenForRequest(): String? {
        if (_isSessionLoaded.value) {
            return _token.value
        }
        return runBlocking {
            val saved = tokenDataStore.getToken()
            _token.value = saved
            _isSessionLoaded.value = true
            saved
        }
    }

    suspend fun saveSession(token: String, user: User?) {
        tokenDataStore.saveToken(token)
        _token.value = token
        if (user != null) {
            _currentUser.value = user
        }
        _isSessionLoaded.value = true
    }

    fun updateUser(user: User) {
        _currentUser.value = user
    }

    suspend fun clearSession() {
        tokenDataStore.clearToken()
        _token.value = null
        _currentUser.value = null
        _isSessionLoaded.value = true
    }

    fun handleUnauthorized() {
        val hadToken = !_token.value.isNullOrBlank()
        _token.value = null
        _currentUser.value = null
        scope.launch {
            tokenDataStore.clearToken()
        }
        if (hadToken) {
            _sessionExpiredEvents.tryEmit(Unit)
        }
    }
}
