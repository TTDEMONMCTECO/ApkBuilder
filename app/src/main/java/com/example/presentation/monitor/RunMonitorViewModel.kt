package com.example.presentation.monitor

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.example.domain.model.BuildArtifact
import com.example.domain.model.WorkflowJob
import com.example.domain.model.WorkflowRun
import com.example.domain.repository.GitHubRepository
import com.example.domain.usecase.GetBuildMonitorDataUseCase
import com.example.presentation.navigation.RunMonitorRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File
import javax.inject.Inject

data class RunMonitorUiState(
    val owner: String,
    val repo: String,
    val runs: List<WorkflowRun> = emptyList(),
    val selectedRun: WorkflowRun? = null,
    val jobs: List<WorkflowJob> = emptyList(),
    val artifacts: List<BuildArtifact> = emptyList(),
    val isLoading: Boolean = true,
    val isPolling: Boolean = false,
    val errorMessage: String? = null,
    val downloadingArtifactId: Long? = null,
    val downloadedFile: File? = null,
    val downloadError: String? = null
)

@HiltViewModel
class RunMonitorViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val monitorUseCase: GetBuildMonitorDataUseCase,
    private val gitHubRepository: GitHubRepository
) : ViewModel() {

    private val route = savedStateHandle.toRoute<RunMonitorRoute>()

    private val _uiState = MutableStateFlow(
        RunMonitorUiState(owner = route.owner, repo = route.repo)
    )
    val uiState: StateFlow<RunMonitorUiState> = _uiState.asStateFlow()

    private var pollingJob: Job? = null

    init {
        refreshAll(preferredRunId = route.initialRunId.takeIf { it > 0L })
    }

    fun refreshAll(preferredRunId: Long? = _uiState.value.selectedRun?.id) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = it.runs.isEmpty(), errorMessage = null) }
            val runsResult = monitorUseCase.fetchRuns(route.owner, route.repo)
            runsResult.fold(
                onSuccess = { runs ->
                    val targetRun = runs.firstOrNull { it.id == preferredRunId } ?: runs.firstOrNull()
                    _uiState.update {
                        it.copy(
                            runs = runs,
                            selectedRun = targetRun,
                            isLoading = false,
                            errorMessage = null
                        )
                    }
                    if (targetRun != null) {
                        loadRunDetails(targetRun.id)
                    } else {
                        stopPolling()
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = err.message ?: "Failed to load workflow runs."
                        )
                    }
                }
            )
        }
    }

    fun selectRun(runId: Long) {
        val run = _uiState.value.runs.firstOrNull { it.id == runId } ?: return
        _uiState.update {
            it.copy(
                selectedRun = run,
                jobs = emptyList(),
                artifacts = emptyList(),
                downloadError = null
            )
        }
        loadRunDetails(runId)
    }

    private fun loadRunDetails(runId: Long) {
        viewModelScope.launch {
            val detailResult = monitorUseCase.fetchRunDetails(route.owner, route.repo, runId)
            detailResult.onSuccess { snapshot ->
                _uiState.update { current ->
                    val updatedRuns = current.runs.map {
                        if (it.id == snapshot.run.id) snapshot.run else it
                    }
                    current.copy(
                        runs = updatedRuns,
                        selectedRun = snapshot.run,
                        jobs = snapshot.jobs,
                        artifacts = snapshot.artifacts
                    )
                }
                if (snapshot.run.isQueuedOrRunning) {
                    ensurePolling(snapshot.run.id)
                } else {
                    stopPolling()
                }
            }
        }
    }

    private fun ensurePolling(runId: Long) {
        if (pollingJob?.isActive == true) return
        _uiState.update { it.copy(isPolling = true) }
        pollingJob = viewModelScope.launch {
            while (isActive) {
                delay(6000L)
                val targetId = _uiState.value.selectedRun?.id ?: runId
                val detailResult = monitorUseCase.fetchRunDetails(route.owner, route.repo, targetId)
                val run = detailResult.getOrNull()?.run
                detailResult.onSuccess { snapshot ->
                    _uiState.update { current ->
                        val updatedRuns = current.runs.map {
                            if (it.id == snapshot.run.id) snapshot.run else it
                        }
                        current.copy(
                            runs = updatedRuns,
                            selectedRun = snapshot.run,
                            jobs = snapshot.jobs,
                            artifacts = snapshot.artifacts
                        )
                    }
                }
                if (run != null && !run.isQueuedOrRunning) {
                    _uiState.update { it.copy(isPolling = false) }
                    break
                }
            }
        }
    }

    private fun stopPolling() {
        pollingJob?.cancel()
        pollingJob = null
        _uiState.update { it.copy(isPolling = false) }
    }

    fun downloadArtifact(artifact: BuildArtifact) {
        if (_uiState.value.downloadingArtifactId != null) return
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    downloadingArtifactId = artifact.id,
                    downloadError = null,
                    downloadedFile = null
                )
            }
            val result = gitHubRepository.downloadArtifactZip(
                owner = route.owner,
                repo = route.repo,
                artifactId = artifact.id,
                artifactName = artifact.name
            )
            result.fold(
                onSuccess = { file ->
                    _uiState.update {
                        it.copy(
                            downloadingArtifactId = null,
                            downloadedFile = file
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            downloadingArtifactId = null,
                            downloadError = error.message ?: "Unable to download artifact."
                        )
                    }
                }
            )
        }
    }

    fun clearDownloadedFile() {
        _uiState.update { it.copy(downloadedFile = null) }
    }

    override fun onCleared() {
        super.onCleared()
        stopPolling()
    }
}
