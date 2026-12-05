package com.example.presentation.navigation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.domain.repository.AuthRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface SessionBootstrapState {
    data object Loading : SessionBootstrapState
    data object Authenticated : SessionBootstrapState
    data object Unauthenticated : SessionBootstrapState
}

@HiltViewModel
class AppSessionViewModel @Inject constructor(
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _sessionState = MutableStateFlow<SessionBootstrapState>(SessionBootstrapState.Loading)
    val sessionState: StateFlow<SessionBootstrapState> = _sessionState.asStateFlow()

    init {
        viewModelScope.launch {
            val token = authRepository.restoreSession()
            _sessionState.value = if (!token.isNullOrBlank()) {
                SessionBootstrapState.Authenticated
            } else {
                SessionBootstrapState.Unauthenticated
            }
        }
    }
}
