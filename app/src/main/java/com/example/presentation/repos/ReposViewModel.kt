package com.example.presentation.repos

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.domain.model.AndroidConfidence
import com.example.domain.model.GitHubRepo
import com.example.domain.model.GitHubUser
import com.example.domain.repository.AuthRepository
import com.example.domain.usecase.GetRepositoriesUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class RepoFilter(val label: String) {
    ALL("All Repos"),
    ANDROID("Android"),
    PRIVATE("Private")
}

data class ReposUiState(
    val user: GitHubUser? = null,
    val allRepos: List<GitHubRepo> = emptyList(),
    val searchQuery: String = "",
    val selectedFilter: RepoFilter = RepoFilter.ALL,
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
    val isSignedOut: Boolean = false
) {
    val filteredRepos: List<GitHubRepo>
        get() = allRepos.filter { repo ->
            val matchesFilter = when (selectedFilter) {
                RepoFilter.ALL -> true
                RepoFilter.ANDROID -> repo.androidConfidence != AndroidConfidence.UNKNOWN ||
                    repo.language.equals("Kotlin", ignoreCase = true) ||
                    repo.language.equals("Java", ignoreCase = true)
                RepoFilter.PRIVATE -> repo.isPrivate
            }
            val q = searchQuery.trim()
            val matchesQuery = q.isEmpty() ||
                repo.name.contains(q, ignoreCase = true) ||
                repo.fullName.contains(q, ignoreCase = true) ||
                (repo.description?.contains(q, ignoreCase = true) == true)
            matchesFilter && matchesQuery
        }
}

@HiltViewModel
class ReposViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val getRepositoriesUseCase: GetRepositoriesUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(ReposUiState())
    val uiState: StateFlow<ReposUiState> = _uiState.asStateFlow()

    init {
        loadRepositories()
    }

    fun loadRepositories() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            val userDeferred = async { authRepository.getAuthenticatedUser() }
            val reposDeferred = async { getRepositoriesUseCase(page = 1) }

            val userResult = userDeferred.await()
            val reposResult = reposDeferred.await()

            reposResult.fold(
                onSuccess = { repos ->
                    _uiState.update {
                        it.copy(
                            user = userResult.getOrNull() ?: it.user,
                            allRepos = repos,
                            isLoading = false,
                            errorMessage = null
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            user = userResult.getOrNull() ?: it.user,
                            isLoading = false,
                            errorMessage = error.message ?: "Unable to fetch GitHub repositories."
                        )
                    }
                }
            )
        }
    }

    fun onSearchQueryChanged(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun onFilterSelected(filter: RepoFilter) {
        _uiState.update { it.copy(selectedFilter = filter) }
    }

    fun disconnectAccount() {
        viewModelScope.launch {
            authRepository.clearToken()
            _uiState.update { it.copy(isSignedOut = true) }
        }
    }
}
