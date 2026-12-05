package com.example.domain.repository

import com.example.domain.model.BuildArtifact
import com.example.domain.model.BuildTriggerResult
import com.example.domain.model.GitHubRepo
import com.example.domain.model.RepoInspection
import com.example.domain.model.WorkflowConfig
import com.example.domain.model.WorkflowJob
import com.example.domain.model.WorkflowRun
import java.io.File

interface GitHubRepository {
    suspend fun getUserRepositories(page: Int = 1): Result<List<GitHubRepo>>
    suspend fun inspectAndroidRepository(
        owner: String,
        repo: String,
        defaultBranch: String
    ): Result<RepoInspection>
    suspend fun commitWorkflowAndTriggerBuild(
        config: WorkflowConfig,
        yamlContent: String,
        commitMessage: String
    ): Result<BuildTriggerResult>
    suspend fun getWorkflowRuns(owner: String, repo: String): Result<List<WorkflowRun>>
    suspend fun getWorkflowRun(owner: String, repo: String, runId: Long): Result<WorkflowRun>
    suspend fun getRunJobs(owner: String, repo: String, runId: Long): Result<List<WorkflowJob>>
    suspend fun getRunArtifacts(owner: String, repo: String, runId: Long): Result<List<BuildArtifact>>
    suspend fun downloadArtifactZip(
        owner: String,
        repo: String,
        artifactId: Long,
        artifactName: String
    ): Result<File>
}
