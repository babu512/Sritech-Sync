package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.SuggestionChipDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.FieldSyncFormatters
import com.example.data.model.FolderValidationError
import com.example.ui.theme.FieldSyncTheme
import com.example.ui.theme.MonospaceLabelStyle
import com.example.ui.theme.tabularNumbers

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NewFolderBottomSheet(
    existingFolderNames: List<String>,
    isCreating: Boolean,
    serverError: String?,
    onDismiss: () -> Unit,
    onCreate: (String) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = { if (!isCreating) onDismiss() },
        sheetState = sheetState,
        shape = FieldSyncTheme.shapes.sheet,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        NewFolderSheetContent(
            existingFolderNames = existingFolderNames,
            isCreating = isCreating,
            serverError = serverError,
            onDismiss = onDismiss,
            onCreate = onCreate,
        )
    }
}

@Composable
fun NewFolderSheetContent(
    existingFolderNames: List<String>,
    isCreating: Boolean,
    serverError: String?,
    onDismiss: () -> Unit,
    onCreate: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = FieldSyncTheme.spacing
    val extColors = FieldSyncTheme.colors
    var folderName by remember { mutableStateOf("") }
    var hasInteracted by remember { mutableStateOf(false) }

    val validationError = FieldSyncFormatters.validateFolderName(folderName, existingFolderNames)
    val visibleError: String? = when {
        serverError != null -> serverError
        !hasInteracted -> null
        validationError == FolderValidationError.EMPTY -> stringResource(R.string.new_folder_error_empty)
        validationError == FolderValidationError.INVALID_CHARACTERS -> stringResource(R.string.new_folder_error_chars)
        validationError == FolderValidationError.DUPLICATE -> stringResource(R.string.new_folder_error_duplicate)
        validationError == FolderValidationError.TOO_LONG -> "Maximum 50 characters"
        else -> null
    }
    val isValid = validationError == null && !isCreating

    val todayChip = remember { FieldSyncFormatters.todayDateChip() }
    val suggestions = remember(todayChip) {
        listOf(todayChip, "Inspection_", "Batch_")
    }

    val previewName = folderName.trim().ifEmpty { "<name>" }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(
                start = spacing.screenPadding,
                end = spacing.screenPadding,
                bottom = spacing.xl,
            ),
    ) {
        Text(
            text = stringResource(R.string.new_folder_title),
            style = MaterialTheme.typography.titleLarge,
            color = extColors.textPrimary,
        )
        Spacer(modifier = Modifier.height(spacing.xs))
        Text(
            text = stringResource(R.string.new_folder_helper),
            style = MaterialTheme.typography.bodyMedium,
            color = extColors.textSecondary,
        )

        Spacer(modifier = Modifier.height(spacing.lg))

        OutlinedTextField(
            value = folderName,
            onValueChange = { input ->
                if (input.length <= 50) {
                    hasInteracted = true
                    folderName = input
                }
            },
            label = { Text(stringResource(R.string.new_folder_label)) },
            placeholder = { Text(stringResource(R.string.new_folder_placeholder)) },
            singleLine = true,
            enabled = !isCreating,
            isError = visibleError != null,
            shape = FieldSyncTheme.shapes.input,
            supportingText = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = visibleError ?: " ",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (visibleError != null) extColors.error else extColors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(modifier = Modifier.width(spacing.sm))
                    Text(
                        text = "${folderName.length}/50",
                        style = MaterialTheme.typography.labelMedium.tabularNumbers(),
                        color = extColors.textSecondary,
                    )
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("new_folder_name_input"),
        )

        Spacer(modifier = Modifier.height(spacing.sm))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(spacing.sm),
        ) {
            suggestions.forEach { chipValue ->
                SuggestionChip(
                    onClick = {
                        hasInteracted = true
                        val updated = if (chipValue.endsWith("_")) {
                            if (folderName.startsWith(chipValue)) folderName else "$chipValue$folderName"
                        } else {
                            if (folderName.isBlank()) chipValue else "${folderName}_$chipValue"
                        }
                        folderName = updated.take(50)
                    },
                    label = {
                        Text(
                            text = chipValue,
                            style = MaterialTheme.typography.labelMedium.tabularNumbers(),
                            color = extColors.textPrimary,
                        )
                    },
                    shape = FieldSyncTheme.shapes.chip,
                    border = BorderStroke(spacing.borderWidth, extColors.border),
                    colors = SuggestionChipDefaults.suggestionChipColors(
                        containerColor = MaterialTheme.colorScheme.background,
                    ),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 40.dp)
                        .testTag("suggestion_chip_$chipValue"),
                )
            }
        }

        Spacer(modifier = Modifier.height(spacing.md))

        Text(
            text = stringResource(R.string.new_folder_server_path_prefix) + previewName,
            style = MonospaceLabelStyle,
            color = extColors.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.testTag("new_folder_path_preview"),
        )

        Spacer(modifier = Modifier.height(spacing.xl))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextButton(
                onClick = onDismiss,
                enabled = !isCreating,
                modifier = Modifier
                    .defaultMinSize(minWidth = spacing.minTouchTarget, minHeight = spacing.minTouchTarget)
                    .testTag("new_folder_cancel_button"),
            ) {
                Text(
                    text = stringResource(R.string.action_cancel),
                    style = MaterialTheme.typography.labelLarge,
                )
            }

            Spacer(modifier = Modifier.width(spacing.sm))

            Button(
                onClick = { onCreate(folderName.trim()) },
                enabled = isValid,
                shape = FieldSyncTheme.shapes.button,
                modifier = Modifier
                    .defaultMinSize(minWidth = 104.dp, minHeight = spacing.minTouchTarget)
                    .testTag("new_folder_create_button"),
            ) {
                if (isCreating) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                } else {
                    Text(
                        text = stringResource(R.string.action_create),
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true, name = "New Folder Light")
@Composable
private fun NewFolderSheetLightPreview() {
    FieldSyncTheme(darkTheme = false) {
        Surface(color = MaterialTheme.colorScheme.surface) {
            NewFolderSheetContent(
                existingFolderNames = listOf("Inspection_North_Pier"),
                isCreating = false,
                serverError = null,
                onDismiss = {},
                onCreate = {},
            )
        }
    }
}

@Preview(showBackground = true, name = "New Folder Dark")
@Composable
private fun NewFolderSheetDarkPreview() {
    FieldSyncTheme(darkTheme = true) {
        Surface(color = MaterialTheme.colorScheme.surface) {
            NewFolderSheetContent(
                existingFolderNames = listOf("Inspection_North_Pier"),
                isCreating = false,
                serverError = null,
                onDismiss = {},
                onCreate = {},
            )
        }
    }
}
