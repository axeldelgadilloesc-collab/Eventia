package com.example.eventia.ui.navigation

import androidx.lifecycle.ViewModel
import com.example.eventia.domain.repository.AuthRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharedFlow
import javax.inject.Inject

@HiltViewModel
class SessionViewModel @Inject constructor(
    authRepository: AuthRepository
) : ViewModel() {
    val sessionExpiredEvents: SharedFlow<Unit> = authRepository.sessionExpiredEvents
}
