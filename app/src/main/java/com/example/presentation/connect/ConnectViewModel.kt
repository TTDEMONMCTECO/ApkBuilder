package com.example.presentation.connect

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.domain.model.GitHubUser
import com.example.domain.usecase.ValidateAndConnectTokenUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ConnectUiState(
    val tokenInput: String = "",
    val isConnecting: Boolean = false,
    val errorMessage: String? = null,
    val connectedUser: GitHubUser? = null
)

@HiltViewModel
class ConnectViewModel @Inject constructor(
    private val validateAndConnectTokenUseCase: ValidateAndConnectTokenUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(ConnectUiState())
    val uiState: StateFlow<ConnectUiState> = _uiState.asStateFlow()

    fun onTokenChanged(value: String) {
        _uiState.update { it.copy(tokenInput = value, errorMessage = null) }
    }

    fun connectWithToken() {
        val currentToken = _uiState.value.tokenInput
        viewModelScope.launch {
            _uiState.update { it.copy(isConnecting = true, errorMessage = null) }
            val result = validateAndConnectTokenUseCase(currentToken)
            result.fold(
                onSuccess = { user ->
                    _uiState.update {
                        it.copy(
                            isConnecting = false,
                            connectedUser = user,
                            errorMessage = null
                        )
                    }
                },
                onFailure = { throwable ->
                    _uiState.update {
                        it.copy(
                            isConnecting = false,
                            errorMessage = throwable.message ?: "Unable to connect to GitHub."
                        )
                    }
                }
            )
        }
    }
}
