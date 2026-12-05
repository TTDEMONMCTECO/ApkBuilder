package com.example.data.repository

import android.content.Context
import android.util.Base64
import com.example.data.remote.GitHubApiService
import com.example.data.remote.dto.GitHubErrorDto
import com.example.data.remote.dto.UpsertFileRequestDto
import com.example.data.remote.dto.WorkflowDispatchRequestDto
import com.example.data.remote.mapper.toDomain
import com.example.domain.model.AndroidConfidence
import com.example.domain.model.BuildArtifact
import com.example.domain.model.BuildTriggerResult
import com.example.domain.model.GitHubRepo
import com.example.domain.model.RepoInspection
import com.example.domain.model.WorkflowConfig
import com.example.domain.model.WorkflowJob
import com.example.domain.model.WorkflowRun
import com.example.domain.repository.GitHubRepository
import com.squareup.moshi.Moshi
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import retrofit2.Response
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipInputStream
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class GitHubRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context,
    private val apiService: GitHubApiService,
    private val moshi: Moshi
) : GitHubRepository {

    override suspend fun getUserRepositories(page: Int): Result<List<GitHubRepo>> = runCatching {
        val response = apiService.getUserRepositories(page = page)
        if (!response.isSuccessful) {
            throw IllegalStateException(parseError(response, "Failed to load repositories"))
        }
        val dtos = response.body().orEmpty()
        dtos.map { it.toDomain() }
    }

    override suspend fun inspectAndroidRepository(
        owner: String,
        repo: String,
        defaultBranch: String
    ): Result<RepoInspection> = runCatching {
        val branchesResponse = apiService.getBranches(owner, repo)
        val branches = if (branchesResponse.isSuccessful) {
            branchesResponse.body().orEmpty().map { it.name }.ifEmpty { listOf(defaultBranch) }
        } else {
            listOf(defaultBranch)
        }

        val targetBranch = if (branches.contains(defaultBranch)) defaultBranch else branches.first()
        val rootResponse = apiService.getRootContents(owner, repo, targetBranch)
        val rootNames = if (rootResponse.isSuccessful) {
            rootResponse.body().orEmpty().map { it.name }
        } else {
            emptyList()
        }

        val hasGradleWrapper = rootNames.contains("gradlew")
        val hasKotlinGradle = rootNames.contains("build.gradle.kts") || rootNames.contains("settings.gradle.kts")
        val hasGroovyGradle = rootNames.contains("build.gradle") || rootNames.contains("settings.gradle")
        val hasAppModule = rootNames.contains("app")

        val gradleDirResponse = apiService.getDirectoryContents(owner, repo, "gradle", targetBranch)
        val hasVersionCatalog = if (gradleDirResponse.isSuccessful) {
            gradleDirResponse.body().orEmpty().any { it.name == "libs.versions.toml" }
        } else {
            false
        }

        val workflowsResponse = apiService.getDirectoryContents(owner, repo, ".github/workflows", targetBranch)
        val existingWorkflows = if (workflowsResponse.isSuccessful) {
            workflowsResponse.body().orEmpty()
                .filter { it.type == "file" && (it.name.endsWith(".yml") || it.name.endsWith(".yaml")) }
                .map { it.name }
        } else {
            emptyList()
        }

        val suggestedJava = if (hasKotlinGradle || hasVersionCatalog) "17" else "17"

        RepoInspection(
            owner = owner,
            repo = repo,
            branch = targetBranch,
            branches = branches,
            hasGradleWrapper = hasGradleWrapper,
            hasKotlinGradle = hasKotlinGradle,
            hasGroovyGradle = hasGroovyGradle,
            hasAppModule = hasAppModule,
            hasVersionCatalog = hasVersionCatalog,
            existingWorkflows = existingWorkflows,
            detectedJavaVersion = suggestedJava
        )
    }

    override suspend fun commitWorkflowAndTriggerBuild(
        config: WorkflowConfig,
        yamlContent: String,
        commitMessage: String
    ): Result<BuildTriggerResult> = runCatching {
        val workflowPath = config.workflowPath
        val workflowFileName = workflowPath.substringAfterLast('/')

        // 1. Check if the workflow file already exists on the selected branch to obtain its SHA
        val existingFileResp = apiService.getFileContent(
            owner = config.owner,
            repo = config.repo,
            path = workflowPath,
            ref = config.branch
        )
        val existingSha = if (existingFileResp.isSuccessful) {
            existingFileResp.body()?.sha
        } else {
            null
        }

        // 2. Commit (create or update) the .github/workflows/*.yml file
        val encodedContent = Base64.encodeToString(yamlContent.toByteArray(Charsets.UTF_8), Base64.NO_WRAP)
        val upsertResponse = apiService.upsertFileContent(
            owner = config.owner,
            repo = config.repo,
            path = workflowPath,
            request = UpsertFileRequestDto(
                message = commitMessage,
                content = encodedContent,
                branch = config.branch,
                sha = existingSha
            )
        )

        if (!upsertResponse.isSuccessful) {
            val rawMsg = parseError(upsertResponse, "Failed to commit workflow YAML")
            if (upsertResponse.code() == 404 || rawMsg.contains("workflow", ignoreCase = true)) {
                throw IllegalStateException(
                    "$rawMsg. Ensure your GitHub token includes both 'repo' and 'workflow' scopes."
                )
            }
            throw IllegalStateException(rawMsg)
        }

        val commitSha = upsertResponse.body()?.commit?.sha.orEmpty()

        // 3. Dispatch the GitHub Actions workflow (retry briefly while GitHub indexes newly added workflow files)
        var dispatched = false
        var lastDispatchError = "Failed to dispatch GitHub Actions workflow"
        for (attempt in 0 until 5) {
            if (attempt > 0) delay(1500L)
            val dispatchResp = apiService.dispatchWorkflow(
                owner = config.owner,
                repo = config.repo,
                workflowId = workflowFileName,
                request = WorkflowDispatchRequestDto(ref = config.branch)
            )
            if (dispatchResp.isSuccessful) {
                dispatched = true
                break
            } else {
                lastDispatchError = parseError(dispatchResp, "Failed to trigger workflow dispatch")
                if (dispatchResp.code() != 404 && dispatchResp.code() != 422) {
                    break
                }
            }
        }

        if (!dispatched) {
            throw IllegalStateException(
                "Workflow committed ($workflowPath), but trigger failed: $lastDispatchError"
            )
        }

        // 4. Poll briefly for the newly created workflow run so we can navigate right into it
        var createdRun: WorkflowRun? = null
        for (attempt in 0 until 4) {
            delay(1200L)
            val runsResp = apiService.getWorkflowRuns(config.owner, config.repo, perPage = 10)
            if (runsResp.isSuccessful) {
                createdRun = runsResp.body()?.workflowRuns
                    ?.firstOrNull {
                        it.headBranch == config.branch &&
                            (it.event == "workflow_dispatch" || it.isQueuedOrRunningCompat())
                    }?.toDomain()
                if (createdRun != null) break
            }
        }

        BuildTriggerResult(
            workflowFilePath = workflowPath,
            commitSha = commitSha,
            branch = config.branch,
            triggeredRun = createdRun
        )
    }

    override suspend fun getWorkflowRuns(owner: String, repo: String): Result<List<WorkflowRun>> = runCatching {
        val resp = apiService.getWorkflowRuns(owner, repo)
        if (!resp.isSuccessful) {
            throw IllegalStateException(parseError(resp, "Failed to load workflow runs"))
        }
        resp.body()?.workflowRuns.orEmpty().map { it.toDomain() }
    }

    override suspend fun getWorkflowRun(owner: String, repo: String, runId: Long): Result<WorkflowRun> = runCatching {
        val resp = apiService.getWorkflowRun(owner, repo, runId)
        if (!resp.isSuccessful) {
            throw IllegalStateException(parseError(resp, "Failed to load run #$runId"))
        }
        resp.body()?.toDomain() ?: throw IllegalStateException("Run not found")
    }

    override suspend fun getRunJobs(owner: String, repo: String, runId: Long): Result<List<WorkflowJob>> = runCatching {
        val resp = apiService.getRunJobs(owner, repo, runId)
        if (!resp.isSuccessful) {
            throw IllegalStateException(parseError(resp, "Failed to load workflow jobs"))
        }
        resp.body()?.jobs.orEmpty().map { it.toDomain() }
    }

    override suspend fun getRunArtifacts(owner: String, repo: String, runId: Long): Result<List<BuildArtifact>> = runCatching {
        val resp = apiService.getRunArtifacts(owner, repo, runId)
        if (!resp.isSuccessful) {
            throw IllegalStateException(parseError(resp, "Failed to load build artifacts"))
        }
        resp.body()?.artifacts.orEmpty().map { it.toDomain() }
    }

    override suspend fun downloadArtifactZip(
        owner: String,
        repo: String,
        artifactId: Long,
        artifactName: String
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val response = apiService.downloadArtifactZip(owner, repo, artifactId)
            if (!response.isSuccessful) {
                throw IllegalStateException(parseError(response, "Failed to download artifact"))
            }
            val body = response.body() ?: throw IllegalStateException("Empty artifact stream")

            val outDir = File(context.cacheDir, "artifacts").apply { mkdirs() }
            val safeName = artifactName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
            val zipFile = File(outDir, "$safeName-$artifactId.zip")

            body.byteStream().use { input ->
                FileOutputStream(zipFile).use { output ->
                    input.copyTo(output)
                }
            }

            // Extract .apk directly from the GitHub Actions artifact zip if present
            var extractedApk: File? = null
            ZipInputStream(zipFile.inputStream()).use { zis ->
                var entry = zis.nextEntry
                while (entry != null) {
                    if (!entry.isDirectory && entry.name.endsWith(".apk", ignoreCase = true)) {
                        val apkName = File(entry.name).name.replace(Regex("[^a-zA-Z0-9._-]"), "_")
                        val targetApk = File(outDir, apkName)
                        FileOutputStream(targetApk).use { out ->
                            zis.copyTo(out)
                        }
                        extractedApk = targetApk
                        break
                    }
                    entry = zis.nextEntry
                }
            }

            extractedApk ?: zipFile
        }
    }

    private fun com.example.data.remote.dto.WorkflowRunDto.isQueuedOrRunningCompat(): Boolean =
        status == "queued" || status == "in_progress" || status == "waiting"

    private fun parseError(response: Response<*>, fallback: String): String {
        val raw = response.errorBody()?.string()
        val msg = raw?.let {
            runCatching { moshi.adapter(GitHubErrorDto::class.java).fromJson(it)?.message }.getOrNull()
        }
        return msg ?: "$fallback (HTTP ${response.code()})"
    }
}
