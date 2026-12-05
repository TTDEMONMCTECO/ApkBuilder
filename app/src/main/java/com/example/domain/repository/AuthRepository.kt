package com.example.domain.repository

import com.example.domain.model.GitHubUser
import kotlinx.coroutines.flow.Flow

interface AuthRepository {
    fun observeToken(): Flow<String?>
    suspend fun restoreSession(): String?
    suspend fun validateAndSaveToken(token: String): Result<GitHubUser>
    suspend fun getAuthenticatedUser(): Result<GitHubUser>
    suspend fun clearToken()
}
