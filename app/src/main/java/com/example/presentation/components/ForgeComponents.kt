package com.example.presentation.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Placeable
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.MonoCodeStyle

@Composable
fun WrapChipRow(
    modifier: Modifier = Modifier,
    horizontalSpacing: Dp = 8.dp,
    verticalSpacing: Dp = 8.dp,
    content: @Composable () -> Unit
) {
    Layout(
        content = content,
        modifier = modifier
    ) { measurables, constraints ->
        val hSpacePx = horizontalSpacing.roundToPx()
        val vSpacePx = verticalSpacing.roundToPx()
        val maxWidth = constraints.maxWidth
        val childConstraints = constraints.copy(minWidth = 0, minHeight = 0)

        val rows = mutableListOf<List<Placeable>>()
        val rowHeights = mutableListOf<Int>()
        var currentRow = mutableListOf<Placeable>()
        var currentRowWidth = 0
        var currentRowHeight = 0

        for (measurable in measurables) {
            val placeable = measurable.measure(childConstraints)
            val neededWidth = if (currentRow.isEmpty()) placeable.width else currentRowWidth + hSpacePx + placeable.width
            if (currentRow.isNotEmpty() && maxWidth != Int.MAX_VALUE && neededWidth > maxWidth) {
                rows.add(currentRow)
                rowHeights.add(currentRowHeight)
                currentRow = mutableListOf(placeable)
                currentRowWidth = placeable.width
                currentRowHeight = placeable.height
            } else {
                currentRow.add(placeable)
                currentRowWidth = neededWidth
                currentRowHeight = maxOf(currentRowHeight, placeable.height)
            }
        }
        if (currentRow.isNotEmpty()) {
            rows.add(currentRow)
            rowHeights.add(currentRowHeight)
        }

        val totalHeight = rowHeights.sum() + (rows.size - 1).coerceAtLeast(0) * vSpacePx
        val layoutWidth = if (constraints.hasBoundedWidth) {
            constraints.maxWidth
        } else {
            rows.maxOfOrNull { row ->
                row.sumOf { it.width } + (row.size - 1).coerceAtLeast(0) * hSpacePx
            } ?: 0
        }

        layout(layoutWidth.coerceIn(constraints.minWidth, constraints.maxWidth), totalHeight.coerceIn(constraints.minHeight, constraints.maxHeight)) {
            var y = 0
            rows.forEachIndexed { rowIndex, row ->
                var x = 0
                for (placeable in row) {
                    placeable.placeRelative(x, y)
                    x += placeable.width + hSpacePx
                }
                y += rowHeights[rowIndex] + vSpacePx
            }
        }
    }
}

@Composable
fun StatusPill(
    label: String,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        color = containerColor
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun RunStatusBadge(
    status: String,
    conclusion: String?,
    modifier: Modifier = Modifier
) {
    val isRunning = status == "queued" || status == "in_progress" || status == "waiting" || status == "requested"
    val isSuccess = status == "completed" && conclusion == "success"
    val isCancelled = status == "completed" && conclusion == "cancelled"

    val targetContainer = when {
        isSuccess -> MaterialTheme.colorScheme.primaryContainer
        isRunning -> MaterialTheme.colorScheme.tertiaryContainer
        isCancelled -> MaterialTheme.colorScheme.surfaceVariant
        else -> MaterialTheme.colorScheme.errorContainer
    }
    val targetContent = when {
        isSuccess -> MaterialTheme.colorScheme.onPrimaryContainer
        isRunning -> MaterialTheme.colorScheme.onTertiaryContainer
        isCancelled -> MaterialTheme.colorScheme.onSurfaceVariant
        else -> MaterialTheme.colorScheme.onErrorContainer
    }
    val containerColor by animateColorAsState(targetContainer, label = "statusBg")
    val contentColor by animateColorAsState(targetContent, label = "statusFg")

    val text = when {
        status == "queued" || status == "waiting" || status == "requested" -> "Queued"
        status == "in_progress" -> "Building..."
        isSuccess -> "APK Ready"
        conclusion == "cancelled" -> "Cancelled"
        conclusion == "failure" -> "Failed"
        else -> conclusion ?: status
    }

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        color = containerColor
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (isRunning) {
                CircularProgressIndicator(
                    modifier = Modifier.size(12.dp),
                    strokeWidth = 2.dp,
                    color = contentColor
                )
            } else {
                Icon(
                    imageVector = when {
                        isSuccess -> Icons.Default.CheckCircle
                        isCancelled -> Icons.Default.Schedule
                        else -> Icons.Default.Error
                    },
                    contentDescription = text,
                    tint = contentColor,
                    modifier = Modifier.size(14.dp)
                )
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = contentColor
            )
        }
    }
}

@Composable
fun YamlPreviewCard(
    filePath: String,
    yamlContent: String,
    isEditing: Boolean,
    isCustomized: Boolean,
    onToggleEdit: () -> Unit,
    onYamlChanged: (String) -> Unit,
    onResetAuto: () -> Unit,
    onCopyClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 8.dp, top = 10.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = filePath,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (isCustomized) "Custom workflow YAML" else "Auto-generated GitHub Actions workflow",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (isCustomized) {
                    IconButton(
                        onClick = onResetAuto,
                        modifier = Modifier.testTag("reset_yaml_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Reset to auto-generated YAML",
                            tint = MaterialTheme.colorScheme.tertiary
                        )
                    }
                }
                IconButton(
                    onClick = onToggleEdit,
                    modifier = Modifier.testTag("toggle_edit_yaml_button")
                ) {
                    Icon(
                        imageVector = if (isEditing) Icons.Default.Close else Icons.Default.Edit,
                        contentDescription = if (isEditing) "Done editing YAML" else "Edit YAML",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = onCopyClick,
                    modifier = Modifier.testTag("copy_yaml_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.ContentCopy,
                        contentDescription = "Copy YAML workflow",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.background,
                shape = RoundedCornerShape(bottomStart = 18.dp, bottomEnd = 18.dp)
            ) {
                if (isEditing) {
                    OutlinedTextField(
                        value = yamlContent,
                        onValueChange = onYamlChanged,
                        textStyle = MonoCodeStyle.copy(color = MaterialTheme.colorScheme.onBackground),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp)
                            .testTag("yaml_editor_input"),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.secondary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline
                        )
                    )
                } else {
                    val keyColor = MaterialTheme.colorScheme.secondary
                    val stringColor = MaterialTheme.colorScheme.primary
                    val commentColor = MaterialTheme.colorScheme.onSurfaceVariant
                    val plainColor = MaterialTheme.colorScheme.onBackground

                    val annotatedYaml = buildAnnotatedString {
                        val lines = yamlContent.lines()
                        lines.forEachIndexed { index, line ->
                            val trimmed = line.trimStart()
                            when {
                                trimmed.startsWith("#") -> {
                                    withStyle(SpanStyle(color = commentColor)) { append(line) }
                                }
                                trimmed.contains(":") -> {
                                    val colonIdx = line.indexOf(':')
                                    val prefix = line.substring(0, colonIdx + 1)
                                    val rest = line.substring(colonIdx + 1)
                                    withStyle(SpanStyle(color = keyColor, fontWeight = FontWeight.Medium)) {
                                        append(prefix)
                                    }
                                    if (rest.contains("uses:") || rest.trim().startsWith("\"") || rest.contains("actions/")) {
                                        withStyle(SpanStyle(color = stringColor)) { append(rest) }
                                    } else {
                                        withStyle(SpanStyle(color = plainColor)) { append(rest) }
                                    }
                                }
                                else -> {
                                    withStyle(SpanStyle(color = plainColor)) { append(line) }
                                }
                            }
                            if (index < lines.lastIndex) append('\n')
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(16.dp)
                    ) {
                        Text(
                            text = annotatedYaml,
                            style = MonoCodeStyle
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun StepIcon(status: String, conclusion: String?, modifier: Modifier = Modifier) {
    when {
        status == "completed" && conclusion == "success" -> Icon(
            imageVector = Icons.Default.CheckCircle,
            contentDescription = "Step succeeded",
            tint = MaterialTheme.colorScheme.primary,
            modifier = modifier.size(18.dp)
        )
        status == "in_progress" -> CircularProgressIndicator(
            modifier = modifier.size(16.dp),
            strokeWidth = 2.dp,
            color = MaterialTheme.colorScheme.tertiary
        )
        status == "queued" -> Icon(
            imageVector = Icons.Default.HourglassTop,
            contentDescription = "Step queued",
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = modifier.size(18.dp)
        )
        else -> Icon(
            imageVector = Icons.Default.Error,
            contentDescription = "Step failed",
            tint = MaterialTheme.colorScheme.error,
            modifier = modifier.size(18.dp)
        )
    }
}

@Composable
fun ErrorBanner(
    message: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.errorContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f))
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.Error,
                contentDescription = "Error",
                tint = MaterialTheme.colorScheme.onErrorContainer,
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(10.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onErrorContainer
            )
        }
    }
}
