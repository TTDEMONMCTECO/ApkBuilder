package com.example.domain.model

enum class AndroidConfidence {
    VERIFIED,
    LIKELY,
    UNKNOWN
}

enum class BuildType(
    val displayName: String,
    val shortLabel: String,
    val gradleTaskSuffix: String,
    val artifactSubdir: String
) {
    DEBUG(
        displayName = "Debug APK",
        shortLabel = "Debug",
        gradleTaskSuffix = "assembleDebug",
        artifactSubdir = "debug"
    ),
    RELEASE(
        displayName = "Release APK",
        shortLabel = "Release",
        gradleTaskSuffix = "assembleRelease",
        artifactSubdir = "release"
    )
}

data class GitHubUser(
    val id: Long,
    val login: String,
    val name: String?,
    val avatarUrl: String,
    val htmlUrl: String,
    val publicRepos: Int,
    val totalPrivateRepos: Int
)

data class GitHubRepo(
    val id: Long,
    val name: String,
    val fullName: String,
    val ownerLogin: String,
    val ownerAvatarUrl: String,
    val description: String?,
    val isPrivate: Boolean,
    val defaultBranch: String,
    val language: String?,
    val updatedAt: String,
    val htmlUrl: String,
    val stargazersCount: Int,
    val androidConfidence: AndroidConfidence
)

data class RepoInspection(
    val owner: String,
    val repo: String,
    val branch: String,
    val branches: List<String>,
    val hasGradleWrapper: Boolean,
    val hasKotlinGradle: Boolean,
    val hasGroovyGradle: Boolean,
    val hasAppModule: Boolean,
    val hasVersionCatalog: Boolean,
    val existingWorkflows: List<String>,
    val detectedJavaVersion: String
) {
    val isAndroidProject: Boolean
        get() = hasAppModule || hasKotlinGradle || hasGroovyGradle
}

data class WorkflowConfig(
    val owner: String,
    val repo: String,
    val branch: String,
    val buildType: BuildType,
    val javaVersion: String = "17",
    val moduleName: String = "app",
    val workflowFileName: String = defaultFileName(buildType),
    val useGradleWrapper: Boolean = true,
    val triggerOnPush: Boolean = false,
    val includeReleaseSigningSecrets: Boolean = false,
    val gradleVersion: String = "9.3.1"
) {
    val workflowPath: String
        get() = ".github/workflows/${workflowFileName.trim().ifBlank { defaultFileName(buildType) }}"

    companion object {
        fun defaultFileName(buildType: BuildType): String = when (buildType) {
            BuildType.DEBUG -> "forge-apk-debug.yml"
            BuildType.RELEASE -> "forge-apk-release.yml"
        }
    }
}

data class GeneratedWorkflow(
    val fileName: String,
    val filePath: String,
    val yamlContent: String,
    val commitMessage: String
)

data class WorkflowRun(
    val id: Long,
    val name: String,
    val runNumber: Int,
    val status: String,
    val conclusion: String?,
    val event: String,
    val headBranch: String?,
    val headSha: String,
    val htmlUrl: String,
    val createdAt: String,
    val updatedAt: String
) {
    val isQueuedOrRunning: Boolean
        get() = status == "queued" || status == "in_progress" || status == "waiting" || status == "requested"

    val isSuccess: Boolean
        get() = status == "completed" && conclusion == "success"

    val isFailure: Boolean
        get() = status == "completed" && conclusion != null && conclusion != "success"
}

data class WorkflowStep(
    val number: Int,
    val name: String,
    val status: String,
    val conclusion: String?
)

data class WorkflowJob(
    val id: Long,
    val name: String,
    val status: String,
    val conclusion: String?,
    val steps: List<WorkflowStep>
)

data class BuildArtifact(
    val id: Long,
    val name: String,
    val sizeInBytes: Long,
    val expired: Boolean,
    val archiveDownloadUrl: String,
    val createdAt: String
)

data class BuildTriggerResult(
    val workflowFilePath: String,
    val commitSha: String,
    val branch: String,
    val triggeredRun: WorkflowRun?
)
