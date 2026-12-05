package com.example.presentation.builder

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.example.domain.model.BuildTriggerResult
import com.example.domain.model.BuildType
import com.example.domain.model.RepoInspection
import com.example.domain.model.WorkflowConfig
import com.example.domain.usecase.GenerateWorkflowYamlUseCase
import com.example.domain.usecase.InspectAndroidRepoUseCase
import com.example.domain.usecase.TriggerApkBuildUseCase
import com.example.presentation.navigation.BuilderRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class BuilderUiState(
    val owner: String,
    val repo: String,
    val isInspecting: Boolean = true,
    val inspection: RepoInspection? = null,
    val inspectionError: String? = null,
    val config: WorkflowConfig,
    val generatedYaml: String = "",
    val commitMessage: String = "",
    val isEditingYaml: Boolean = false,
    val isYamlCustomized: Boolean = false,
    val isBuilding: Boolean = false,
    val buildStageLabel: String = "",
    val buildError: String? = null,
    val buildResult: BuildTriggerResult? = null
)

@HiltViewModel
class BuilderViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val inspectAndroidRepoUseCase: InspectAndroidRepoUseCase,
    private val generateWorkflowYamlUseCase: GenerateWorkflowYamlUseCase,
    private val triggerApkBuildUseCase: TriggerApkBuildUseCase
) : ViewModel() {

    private val route = savedStateHandle.toRoute<BuilderRoute>()

    private val _uiState: MutableStateFlow<BuilderUiState>

    init {
        val initialConfig = WorkflowConfig(
            owner = route.owner,
            repo = route.repo,
            branch = route.defaultBranch,
            buildType = BuildType.DEBUG
        )
        val initialGenerated = generateWorkflowYamlUseCase(initialConfig)
        _uiState = MutableStateFlow(
            BuilderUiState(
                owner = route.owner,
                repo = route.repo,
                config = initialConfig,
                generatedYaml = initialGenerated.yamlContent,
                commitMessage = initialGenerated.commitMessage
            )
        )
        inspectRepository()
    }

    val uiState: StateFlow<BuilderUiState> = _uiState.asStateFlow()

    fun inspectRepository() {
        viewModelScope.launch {
            _uiState.update { it.copy(isInspecting = true, inspectionError = null) }
            val result = inspectAndroidRepoUseCase(route.owner, route.repo, route.defaultBranch)
            result.fold(
                onSuccess = { inspection ->
                    _uiState.update { current ->
                        val updatedConfig = current.config.copy(
                            branch = inspection.branch,
                            useGradleWrapper = inspection.hasGradleWrapper,
                            javaVersion = inspection.detectedJavaVersion
                        )
                        val generated = generateWorkflowYamlUseCase(updatedConfig)
                        current.copy(
                            isInspecting = false,
                            inspection = inspection,
                            config = updatedConfig,
                            generatedYaml = if (current.isYamlCustomized) current.generatedYaml else generated.yamlContent,
                            commitMessage = generated.commitMessage
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isInspecting = false,
                            inspectionError = error.message ?: "Unable to inspect repository structure."
                        )
                    }
                }
            )
        }
    }

    fun selectBuildType(buildType: BuildType) {
        updateConfig { current ->
            val currentDefaultDebug = WorkflowConfig.defaultFileName(BuildType.DEBUG)
            val currentDefaultRelease = WorkflowConfig.defaultFileName(BuildType.RELEASE)
            val nextFileName = if (
                current.workflowFileName == currentDefaultDebug ||
                current.workflowFileName == currentDefaultRelease ||
                current.workflowFileName.isBlank()
            ) {
                WorkflowConfig.defaultFileName(buildType)
            } else {
                current.workflowFileName
            }
            current.copy(
                buildType = buildType,
                workflowFileName = nextFileName
            )
        }
    }

    fun selectBranch(branch: String) {
        updateConfig { it.copy(branch = branch) }
    }

    fun selectJavaVersion(javaVersion: String) {
        updateConfig { it.copy(javaVersion = javaVersion) }
    }

    fun updateModuleName(moduleName: String) {
        updateConfig { it.copy(moduleName = moduleName) }
    }

    fun updateWorkflowFileName(fileName: String) {
        updateConfig { it.copy(workflowFileName = fileName) }
    }

    fun setUseGradleWrapper(enabled: Boolean) {
        updateConfig { it.copy(useGradleWrapper = enabled) }
    }

    fun setTriggerOnPush(enabled: Boolean) {
        updateConfig { it.copy(triggerOnPush = enabled) }
    }

    fun setIncludeReleaseSigningSecrets(enabled: Boolean) {
        updateConfig { it.copy(includeReleaseSigningSecrets = enabled) }
    }

    fun toggleEditYaml() {
        _uiState.update { it.copy(isEditingYaml = !it.isEditingYaml) }
    }

    fun onCustomYamlChanged(newYaml: String) {
        _uiState.update {
            it.copy(
                generatedYaml = newYaml,
                isYamlCustomized = true,
                buildError = null
            )
        }
    }

    fun resetToAutoGeneratedYaml() {
        _uiState.update { current ->
            val regenerated = generateWorkflowYamlUseCase(current.config)
            current.copy(
                generatedYaml = regenerated.yamlContent,
                commitMessage = regenerated.commitMessage,
                isYamlCustomized = false,
                isEditingYaml = false
            )
        }
    }

    fun startBuild() {
        val snapshot = _uiState.value
        if (snapshot.isBuilding) return

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isBuilding = true,
                    buildError = null,
                    buildStageLabel = "Committing ${snapshot.config.workflowPath} & triggering GitHub Actions..."
                )
            }

            val result = triggerApkBuildUseCase(
                config = snapshot.config,
                yamlContent = snapshot.generatedYaml,
                commitMessage = snapshot.commitMessage
            )

            result.fold(
                onSuccess = { triggerResult ->
                    _uiState.update {
                        it.copy(
                            isBuilding = false,
                            buildStageLabel = "",
                            buildResult = triggerResult
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isBuilding = false,
                            buildStageLabel = "",
                            buildError = error.message ?: "Failed to trigger APK build."
                        )
                    }
                }
            )
        }
    }

    fun consumeBuildResult() {
        _uiState.update { it.copy(buildResult = null) }
    }

    private fun updateConfig(transform: (WorkflowConfig) -> WorkflowConfig) {
        _uiState.update { current ->
            val updated = transform(current.config)
            val generated = generateWorkflowYamlUseCase(updated)
            current.copy(
                config = updated,
                generatedYaml = if (current.isYamlCustomized) current.generatedYaml else generated.yamlContent,
                commitMessage = generated.commitMessage,
                buildError = null
            )
        }
    }
}
