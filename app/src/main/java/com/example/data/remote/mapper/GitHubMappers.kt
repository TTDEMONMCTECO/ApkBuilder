package com.example.data.remote.mapper

import com.example.data.remote.dto.ArtifactDto
import com.example.data.remote.dto.GitHubRepoDto
import com.example.data.remote.dto.GitHubUserDto
import com.example.data.remote.dto.WorkflowJobDto
import com.example.data.remote.dto.WorkflowRunDto
import com.example.data.remote.dto.WorkflowStepDto
import com.example.domain.model.AndroidConfidence
import com.example.domain.model.BuildArtifact
import com.example.domain.model.GitHubRepo
import com.example.domain.model.GitHubUser
import com.example.domain.model.WorkflowJob
import com.example.domain.model.WorkflowRun
import com.example.domain.model.WorkflowStep

fun GitHubUserDto.toDomain(): GitHubUser = GitHubUser(
    id = id,
    login = login,
    name = name,
    avatarUrl = avatarUrl,
    htmlUrl = htmlUrl,
    publicRepos = publicRepos,
    totalPrivateRepos = totalPrivateRepos
)

fun GitHubRepoDto.toDomain(): GitHubRepo {
    val combinedText = listOfNotNull(
        name,
        description,
        language,
        topics?.joinToString(" ")
    ).joinToString(" ").lowercase()

    val confidence = when {
        topics?.any { it.equals("android", ignoreCase = true) || it.contains("compose") } == true ->
            AndroidConfidence.LIKELY
        language.equals("Kotlin", ignoreCase = true) || language.equals("Java", ignoreCase = true) ->
            if (combinedText.contains("android") || combinedText.contains("apk") || combinedText.contains("compose")) {
                AndroidConfidence.LIKELY
            } else {
                AndroidConfidence.LIKELY
            }
        combinedText.contains("android") -> AndroidConfidence.LIKELY
        else -> AndroidConfidence.UNKNOWN
    }

    return GitHubRepo(
        id = id,
        name = name,
        fullName = fullName,
        ownerLogin = owner.login,
        ownerAvatarUrl = owner.avatarUrl,
        description = description,
        isPrivate = isPrivate,
        defaultBranch = defaultBranch,
        language = language,
        updatedAt = updatedAt,
        htmlUrl = htmlUrl,
        stargazersCount = stargazersCount,
        androidConfidence = confidence
    )
}

fun WorkflowRunDto.toDomain(): WorkflowRun = WorkflowRun(
    id = id,
    name = name ?: "Android Build",
    runNumber = runNumber,
    status = status,
    conclusion = conclusion,
    event = event,
    headBranch = headBranch,
    headSha = headSha,
    htmlUrl = htmlUrl,
    createdAt = createdAt,
    updatedAt = updatedAt
)

fun WorkflowStepDto.toDomain(): WorkflowStep = WorkflowStep(
    number = number,
    name = name,
    status = status,
    conclusion = conclusion
)

fun WorkflowJobDto.toDomain(): WorkflowJob = WorkflowJob(
    id = id,
    name = name,
    status = status,
    conclusion = conclusion,
    steps = steps?.map { it.toDomain() } ?: emptyList()
)

fun ArtifactDto.toDomain(): BuildArtifact = BuildArtifact(
    id = id,
    name = name,
    sizeInBytes = sizeInBytes,
    expired = expired,
    archiveDownloadUrl = archiveDownloadUrl,
    createdAt = createdAt
)
