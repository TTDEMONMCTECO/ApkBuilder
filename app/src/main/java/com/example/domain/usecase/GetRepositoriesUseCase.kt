package com.example.domain.usecase

import com.example.domain.model.GitHubRepo
import com.example.domain.repository.GitHubRepository
import javax.inject.Inject

class GetRepositoriesUseCase @Inject constructor(
    private val gitHubRepository: GitHubRepository
) {
    suspend operator fun invoke(page: Int = 1): Result<List<GitHubRepo>> {
        return gitHubRepository.getUserRepositories(page)
    }
}
