package com.example.domain.usecase

import com.example.domain.model.RepoInspection
import com.example.domain.repository.GitHubRepository
import javax.inject.Inject

class InspectAndroidRepoUseCase @Inject constructor(
    private val gitHubRepository: GitHubRepository
) {
    suspend operator fun invoke(
        owner: String,
        repo: String,
        defaultBranch: String
    ): Result<RepoInspection> {
        return gitHubRepository.inspectAndroidRepository(owner, repo, defaultBranch)
    }
}
