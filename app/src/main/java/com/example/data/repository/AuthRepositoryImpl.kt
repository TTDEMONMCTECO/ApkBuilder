package com.example.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.core.network.TokenSessionHolder
import com.example.core.security.TokenCryptoManager
import com.example.data.remote.GitHubApiService
import com.example.data.remote.dto.GitHubErrorDto
import com.example.data.remote.mapper.toDomain
import com.example.domain.model.GitHubUser
import com.example.domain.repository.AuthRepository
import com.squareup.moshi.Moshi
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import retrofit2.Response
import javax.inject.Inject
import javax.inject.Singleton

private val Context.authDataStore: DataStore<Preferences> by preferencesDataStore(name = "forge_apk_auth")

@Singleton
class AuthRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context,
    private val apiService: GitHubApiService,
    private val cryptoManager: TokenCryptoManager,
    private val tokenSessionHolder: TokenSessionHolder,
    private val moshi: Moshi
) : AuthRepository {

    private val tokenKey = stringPreferencesKey("encrypted_github_pat")

    override fun observeToken(): Flow<String?> =
        context.authDataStore.data.map { prefs ->
            prefs[tokenKey]?.let { cryptoManager.decrypt(it) }
        }

    override suspend fun restoreSession(): String? {
        val stored = observeToken().first()
        tokenSessionHolder.setToken(stored)
        return stored
    }

    override suspend fun validateAndSaveToken(token: String): Result<GitHubUser> {
        return runCatching {
            val response = apiService.getAuthenticatedUser("Bearer $token")
            if (!response.isSuccessful) {
                throw IllegalStateException(parseErrorMessage(response))
            }
            val userDto = response.body() ?: throw IllegalStateException("Empty GitHub user response.")
            val encrypted = cryptoManager.encrypt(token)
            context.authDataStore.edit { prefs ->
                prefs[tokenKey] = encrypted
            }
            tokenSessionHolder.setToken(token)
            userDto.toDomain()
        }
    }

    override suspend fun getAuthenticatedUser(): Result<GitHubUser> {
        return runCatching {
            val response = apiService.getAuthenticatedUser()
            if (!response.isSuccessful) {
                throw IllegalStateException(parseErrorMessage(response))
            }
            val userDto = response.body() ?: throw IllegalStateException("Empty GitHub user response.")
            userDto.toDomain()
        }
    }

    override suspend fun clearToken() {
        context.authDataStore.edit { prefs ->
            prefs.remove(tokenKey)
        }
        tokenSessionHolder.setToken(null)
    }

    private fun parseErrorMessage(response: Response<*>): String {
        val raw = response.errorBody()?.string()
        val parsed = raw?.let {
            runCatching { moshi.adapter(GitHubErrorDto::class.java).fromJson(it)?.message }.getOrNull()
        }
        return when (response.code()) {
            401 -> "Invalid or expired GitHub token. Check your Personal Access Token."
            403 -> parsed ?: "Access forbidden. Verify token permissions or rate limit."
            else -> parsed ?: "GitHub returned HTTP ${response.code()}"
        }
    }
}
