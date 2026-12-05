package com.example.domain.usecase

import com.example.domain.model.GitHubUser
import com.example.domain.repository.AuthRepository
import javax.inject.Inject

class ValidateAndConnectTokenUseCase @Inject constructor(
    private val authRepository: AuthRepository
) {
    suspend operator fun invoke(rawToken: String): Result<GitHubUser> {
        val cleaned = rawToken.trim()
        if (cleaned.isEmpty()) {
            return Result.failure(IllegalArgumentException("Please enter your GitHub Personal Access Token."))
        }
        return authRepository.validateAndSaveToken(cleaned)
    }
}
