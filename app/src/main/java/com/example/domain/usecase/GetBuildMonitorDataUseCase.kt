package com.example.domain.usecase

import com.example.domain.model.BuildArtifact
import com.example.domain.model.WorkflowJob
import com.example.domain.model.WorkflowRun
import com.example.domain.repository.GitHubRepository
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import javax.inject.Inject

data class RunDetailsSnapshot(
    val run: WorkflowRun,
    val jobs: List<WorkflowJob>,
    val artifacts: List<BuildArtifact>
)

class GetBuildMonitorDataUseCase @Inject constructor(
    private val gitHubRepository: GitHubRepository
) {
    suspend fun fetchRuns(owner: String, repo: String): Result<List<WorkflowRun>> {
        return gitHubRepository.getWorkflowRuns(owner, repo)
    }

    suspend fun fetchRunDetails(
        owner: String,
        repo: String,
        runId: Long
    ): Result<RunDetailsSnapshot> = coroutineScope {
        val runDeferred = async { gitHubRepository.getWorkflowRun(owner, repo, runId) }
        val jobsDeferred = async { gitHubRepository.getRunJobs(owner, repo, runId) }
        val artifactsDeferred = async { gitHubRepository.getRunArtifacts(owner, repo, runId) }

        val runResult = runDeferred.await()
        runResult.map { run ->
            RunDetailsSnapshot(
                run = run,
                jobs = jobsDeferred.await().getOrDefault(emptyList()),
                artifacts = artifactsDeferred.await().getOrDefault(emptyList())
            )
        }
    }
}
