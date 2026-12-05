package com.example.data.remote.dto

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class GitHubUserDto(
    @Json(name = "id") val id: Long,
    @Json(name = "login") val login: String,
    @Json(name = "name") val name: String?,
    @Json(name = "avatar_url") val avatarUrl: String,
    @Json(name = "html_url") val htmlUrl: String,
    @Json(name = "public_repos") val publicRepos: Int = 0,
    @Json(name = "total_private_repos") val totalPrivateRepos: Int = 0
)

@JsonClass(generateAdapter = true)
data class GitHubOwnerDto(
    @Json(name = "login") val login: String,
    @Json(name = "avatar_url") val avatarUrl: String
)

@JsonClass(generateAdapter = true)
data class GitHubRepoDto(
    @Json(name = "id") val id: Long,
    @Json(name = "name") val name: String,
    @Json(name = "full_name") val fullName: String,
    @Json(name = "owner") val owner: GitHubOwnerDto,
    @Json(name = "description") val description: String?,
    @Json(name = "private") val isPrivate: Boolean,
    @Json(name = "default_branch") val defaultBranch: String = "main",
    @Json(name = "language") val language: String?,
    @Json(name = "updated_at") val updatedAt: String = "",
    @Json(name = "html_url") val htmlUrl: String,
    @Json(name = "stargazers_count") val stargazersCount: Int = 0,
    @Json(name = "topics") val topics: List<String>? = null
)

@JsonClass(generateAdapter = true)
data class GitHubBranchDto(
    @Json(name = "name") val name: String
)

@JsonClass(generateAdapter = true)
data class GitHubContentDto(
    @Json(name = "name") val name: String,
    @Json(name = "path") val path: String,
    @Json(name = "sha") val sha: String,
    @Json(name = "type") val type: String,
    @Json(name = "content") val content: String? = null
)

@JsonClass(generateAdapter = true)
data class UpsertFileRequestDto(
    @Json(name = "message") val message: String,
    @Json(name = "content") val content: String,
    @Json(name = "branch") val branch: String,
    @Json(name = "sha") val sha: String? = null
)

@JsonClass(generateAdapter = true)
data class CommitInfoDto(
    @Json(name = "sha") val sha: String
)

@JsonClass(generateAdapter = true)
data class UpsertFileResponseDto(
    @Json(name = "commit") val commit: CommitInfoDto
)

@JsonClass(generateAdapter = true)
data class WorkflowDispatchRequestDto(
    @Json(name = "ref") val ref: String
)

@JsonClass(generateAdapter = true)
data class WorkflowRunsResponseDto(
    @Json(name = "total_count") val totalCount: Int = 0,
    @Json(name = "workflow_runs") val workflowRuns: List<WorkflowRunDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class WorkflowRunDto(
    @Json(name = "id") val id: Long,
    @Json(name = "name") val name: String?,
    @Json(name = "run_number") val runNumber: Int = 0,
    @Json(name = "status") val status: String = "queued",
    @Json(name = "conclusion") val conclusion: String?,
    @Json(name = "event") val event: String = "",
    @Json(name = "head_branch") val headBranch: String?,
    @Json(name = "head_sha") val headSha: String = "",
    @Json(name = "html_url") val htmlUrl: String = "",
    @Json(name = "created_at") val createdAt: String = "",
    @Json(name = "updated_at") val updatedAt: String = ""
)

@JsonClass(generateAdapter = true)
data class WorkflowStepDto(
    @Json(name = "number") val number: Int = 0,
    @Json(name = "name") val name: String = "",
    @Json(name = "status") val status: String = "queued",
    @Json(name = "conclusion") val conclusion: String?
)

@JsonClass(generateAdapter = true)
data class WorkflowJobDto(
    @Json(name = "id") val id: Long,
    @Json(name = "name") val name: String = "",
    @Json(name = "status") val status: String = "queued",
    @Json(name = "conclusion") val conclusion: String?,
    @Json(name = "steps") val steps: List<WorkflowStepDto>? = null
)

@JsonClass(generateAdapter = true)
data class WorkflowJobsResponseDto(
    @Json(name = "total_count") val totalCount: Int = 0,
    @Json(name = "jobs") val jobs: List<WorkflowJobDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class ArtifactDto(
    @Json(name = "id") val id: Long,
    @Json(name = "name") val name: String = "",
    @Json(name = "size_in_bytes") val sizeInBytes: Long = 0L,
    @Json(name = "expired") val expired: Boolean = false,
    @Json(name = "archive_download_url") val archiveDownloadUrl: String = "",
    @Json(name = "created_at") val createdAt: String = ""
)

@JsonClass(generateAdapter = true)
data class ArtifactsResponseDto(
    @Json(name = "total_count") val totalCount: Int = 0,
    @Json(name = "artifacts") val artifacts: List<ArtifactDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class GitHubErrorDto(
    @Json(name = "message") val message: String? = null
)
