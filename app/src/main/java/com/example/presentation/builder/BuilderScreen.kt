package com.example.presentation.builder

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.domain.model.BuildType
import com.example.presentation.components.ErrorBanner
import com.example.presentation.components.StatusPill
import com.example.presentation.components.WrapChipRow
import com.example.presentation.components.YamlPreviewCard
import com.example.ui.theme.MonoCodeStyle
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BuilderScreen(
    onBack: () -> Unit,
    onOpenMonitor: (owner: String, repo: String, runId: Long) -> Unit,
    viewModel: BuilderViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    var branchMenuExpanded by remember { mutableStateOf(false) }

    LaunchedEffect(state.buildResult) {
        val result = state.buildResult
        if (result != null) {
            val runId = result.triggeredRun?.id ?: -1L
            viewModel.consumeBuildResult()
            onOpenMonitor(state.owner, state.repo, runId)
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("builder_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(id = R.string.cd_back)
                        )
                    }
                },
                title = {
                    Column {
                        Text(
                            text = state.repo,
                            style = MaterialTheme.typography.titleLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = state.owner,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    OutlinedButton(
                        onClick = { onOpenMonitor(state.owner, state.repo, -1L) },
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier
                            .padding(end = 12.dp)
                            .testTag("view_runs_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.History,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Runs", style = MaterialTheme.typography.labelMedium)
                    }
                }
            )
        },
        bottomBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                tonalElevation = 4.dp
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        modifier = Modifier.widthIn(max = 680.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (state.isBuilding && state.buildStageLabel.isNotBlank()) {
                            Text(
                                text = state.buildStageLabel,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                        Button(
                            onClick = viewModel::startBuild,
                            enabled = !state.isBuilding,
                            shape = MaterialTheme.shapes.medium,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (state.config.buildType == BuildType.DEBUG) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.tertiary
                                },
                                contentColor = if (state.config.buildType == BuildType.DEBUG) {
                                    MaterialTheme.colorScheme.onPrimary
                                } else {
                                    MaterialTheme.colorScheme.onTertiary
                                }
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("build_apk_button")
                        ) {
                            if (state.isBuilding) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.5.dp,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                                Spacer(Modifier.width(10.dp))
                                Text("Building via GitHub Actions...")
                            } else {
                                Icon(
                                    imageVector = Icons.Default.PlayArrow,
                                    contentDescription = null,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "Generate Workflow & Build ${state.config.buildType.shortLabel} APK",
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 680.dp)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // 1. Repository Inspection Summary Card
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Android,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "Android Project Inspection",
                                style = MaterialTheme.typography.titleMedium
                            )
                        }

                        if (state.isInspecting) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp
                                )
                                Text(
                                    text = "Scanning Gradle files & branches...",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        } else if (state.inspectionError != null) {
                            Text(
                                text = state.inspectionError ?: "",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        } else {
                            state.inspection?.let { info ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = if (info.isAndroidProject) {
                                            Icons.Default.CheckCircle
                                        } else {
                                            Icons.Default.Warning
                                        },
                                        contentDescription = null,
                                        tint = if (info.isAndroidProject) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.tertiary
                                        },
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = if (info.isAndroidProject) {
                                            "Android Gradle structure detected"
                                        } else {
                                            "No root Gradle files found — verify module name below"
                                        },
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                }

                                WrapChipRow(
                                    horizontalSpacing = 8.dp,
                                    verticalSpacing = 8.dp
                                ) {
                                    if (info.hasGradleWrapper) {
                                        StatusPill(
                                            label = "./gradlew",
                                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                    }
                                    if (info.hasKotlinGradle) {
                                        StatusPill(
                                            label = "Kotlin DSL (.kts)",
                                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                                        )
                                    }
                                    if (info.hasGroovyGradle) {
                                        StatusPill(
                                            label = "Groovy Gradle",
                                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                                        )
                                    }
                                    if (info.hasAppModule) {
                                        StatusPill(
                                            label = ":app module",
                                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                            contentColor = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                    if (info.hasVersionCatalog) {
                                        StatusPill(
                                            label = "libs.versions.toml",
                                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                            contentColor = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }

                                if (info.existingWorkflows.isNotEmpty()) {
                                    Text(
                                        text = "Existing workflows: ${info.existingWorkflows.joinToString(", ")}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                // 2. Build Variant Selector (Debug vs Release)
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "APK Build Variant",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            BuildVariantOptionCard(
                                title = "Debug APK",
                                subtitle = "assembleDebug",
                                icon = Icons.Default.BugReport,
                                selected = state.config.buildType == BuildType.DEBUG,
                                accentColor = MaterialTheme.colorScheme.primary,
                                onClick = { viewModel.selectBuildType(BuildType.DEBUG) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("build_type_debug")
                            )
                            BuildVariantOptionCard(
                                title = "Release APK",
                                subtitle = "assembleRelease",
                                icon = Icons.Default.Verified,
                                selected = state.config.buildType == BuildType.RELEASE,
                                accentColor = MaterialTheme.colorScheme.tertiary,
                                onClick = { viewModel.selectBuildType(BuildType.RELEASE) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("build_type_release")
                            )
                        }
                    }
                }

                // 3. Pipeline Settings
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text(
                            text = "Workflow Configuration",
                            style = MaterialTheme.typography.titleMedium
                        )

                        // Branch Picker
                        val branches = state.inspection?.branches.orEmpty().ifEmpty { listOf(state.config.branch) }
                        Box {
                            OutlinedButton(
                                onClick = { branchMenuExpanded = true },
                                shape = MaterialTheme.shapes.medium,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("branch_selector_button")
                            ) {
                                Text(
                                    text = "Target Branch: ${state.config.branch}",
                                    modifier = Modifier.weight(1f)
                                )
                                Icon(Icons.Default.KeyboardArrowDown, contentDescription = null)
                            }
                            DropdownMenu(
                                expanded = branchMenuExpanded,
                                onDismissRequest = { branchMenuExpanded = false }
                            ) {
                                branches.forEach { branchName ->
                                    DropdownMenuItem(
                                        text = { Text(branchName) },
                                        onClick = {
                                            branchMenuExpanded = false
                                            viewModel.selectBranch(branchName)
                                        }
                                    )
                                }
                            }
                        }

                        // JDK Version Chips
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Java JDK",
                                style = MaterialTheme.typography.bodyLarge
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf("17", "21").forEach { jdk ->
                                    FilterChip(
                                        selected = state.config.javaVersion == jdk,
                                        onClick = { viewModel.selectJavaVersion(jdk) },
                                        label = { Text("JDK $jdk") },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                            selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer
                                        ),
                                        modifier = Modifier.testTag("jdk_${jdk}_chip")
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedTextField(
                                value = state.config.moduleName,
                                onValueChange = viewModel::updateModuleName,
                                label = { Text("App Module") },
                                singleLine = true,
                                textStyle = MonoCodeStyle,
                                modifier = Modifier
                                    .weight(0.4f)
                                    .testTag("module_name_input")
                            )
                            OutlinedTextField(
                                value = state.config.workflowFileName,
                                onValueChange = viewModel::updateWorkflowFileName,
                                label = { Text("Workflow .yml") },
                                singleLine = true,
                                textStyle = MonoCodeStyle,
                                modifier = Modifier
                                    .weight(0.6f)
                                    .testTag("workflow_filename_input")
                            )
                        }

                        SwitchOptionRow(
                            title = "Use Gradle Wrapper (./gradlew)",
                            subtitle = "Recommended for reproducible Android builds",
                            checked = state.config.useGradleWrapper,
                            onCheckedChange = viewModel::setUseGradleWrapper,
                            testTag = "switch_gradlew"
                        )

                        SwitchOptionRow(
                            title = "Also trigger on git push",
                            subtitle = "Automatically rebuild whenever commits land on ${state.config.branch}",
                            checked = state.config.triggerOnPush,
                            onCheckedChange = viewModel::setTriggerOnPush,
                            testTag = "switch_trigger_push"
                        )

                        AnimatedVisibility(visible = state.config.buildType == BuildType.RELEASE) {
                            SwitchOptionRow(
                                title = "GitHub Secrets Keystore Signing",
                                subtitle = "Reads KEYSTORE_BASE64, STORE_PASSWORD, KEY_ALIAS & KEY_PASSWORD secrets if present",
                                checked = state.config.includeReleaseSigningSecrets,
                                onCheckedChange = viewModel::setIncludeReleaseSigningSecrets,
                                testTag = "switch_release_signing"
                            )
                        }
                    }
                }

                // 4. Auto-Generated Workflow YAML Preview
                YamlPreviewCard(
                    filePath = state.config.workflowPath,
                    yamlContent = state.generatedYaml,
                    isEditing = state.isEditingYaml,
                    isCustomized = state.isYamlCustomized,
                    onToggleEdit = viewModel::toggleEditYaml,
                    onYamlChanged = viewModel::onCustomYamlChanged,
                    onResetAuto = viewModel::resetToAutoGeneratedYaml,
                    onCopyClick = {
                        clipboard.setText(AnnotatedString(state.generatedYaml))
                        scope.launch {
                            snackbarHostState.showSnackbar("Copied ${state.config.workflowPath} to clipboard")
                        }
                    }
                )

                AnimatedVisibility(visible = state.buildError != null) {
                    state.buildError?.let { ErrorBanner(message = it) }
                }

                Spacer(Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun BuildVariantOptionCard(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    accentColor: androidx.compose.ui.graphics.Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick),
        shape = MaterialTheme.shapes.medium,
        color = if (selected) accentColor.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) accentColor else MaterialTheme.colorScheme.outline
        )
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = if (selected) accentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp)
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = if (selected) accentColor else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun SwitchOptionRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag)
        )
    }
}
