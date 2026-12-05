package com.example.presentation

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import com.example.domain.model.BuildType
import com.example.domain.model.WorkflowConfig
import com.example.presentation.components.ErrorBanner
import com.example.presentation.components.StatusPill
import com.example.presentation.components.WrapChipRow
import com.example.presentation.components.YamlPreviewCard
import com.example.ui.theme.ForgeApkTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ForgeComponentsRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `wrap chip row and yaml preview card render without runtime errors`() {
        composeRule.setContent {
            ForgeApkTheme {
                WrapChipRow {
                    StatusPill(
                        label = "Scope: repo",
                        containerColor = androidx.compose.material3.MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = androidx.compose.material3.MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    StatusPill(
                        label = "Scope: workflow",
                        containerColor = androidx.compose.material3.MaterialTheme.colorScheme.primaryContainer,
                        contentColor = androidx.compose.material3.MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
                YamlPreviewCard(
                    filePath = ".github/workflows/${WorkflowConfig.defaultFileName(BuildType.DEBUG)}",
                    yamlContent = "name: ForgeAPK Debug\non:\n  workflow_dispatch:",
                    isEditing = false,
                    isCustomized = false,
                    onToggleEdit = {},
                    onYamlChanged = {},
                    onResetAuto = {},
                    onCopyClick = {}
                )
                ErrorBanner(message = "Test banner")
            }
        }

        composeRule.onNodeWithTag("copy_yaml_button").assertIsDisplayed()
        composeRule.onNodeWithTag("toggle_edit_yaml_button").assertIsDisplayed()
    }
}
