package com.example.domain.usecase

import com.example.domain.model.BuildTriggerResult
import com.example.domain.model.WorkflowConfig
import com.example.domain.repository.GitHubRepository
import javax.inject.Inject

class TriggerApkBuildUseCase @Inject constructor(
    private val gitHubRepository: GitHubRepository
) {
    suspend operator fun invoke(
        config: WorkflowConfig,
        yamlContent: String,
        commitMessage: String
    ): Result<BuildTriggerResult> {
        return gitHubRepository.commitWorkflowAndTriggerBuild(
            config = config,
            yamlContent = yamlContent,
            commitMessage = commitMessage
        )
    }
}
