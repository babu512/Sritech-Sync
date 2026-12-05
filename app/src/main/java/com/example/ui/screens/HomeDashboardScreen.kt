package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.FolderCopy
import androidx.compose.material.icons.outlined.FolderOff
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.ConnectionStatus
import com.example.data.model.FieldSyncFormatters
import com.example.data.model.FolderValidationError
import com.example.data.model.ServerFolder
import com.example.ui.components.CircularIconAction
import com.example.ui.components.EmptyState
import com.example.ui.components.ErrorBanner
import com.example.ui.components.FolderRow
import com.example.ui.components.PillSearchBar
import com.example.ui.components.SkeletonRow
import com.example.ui.components.StatusDot
import com.example.ui.theme.FieldSyncTheme
import com.example.ui.theme.tabularNumbers

@Composable
fun HomeDashboardScreen(
    uiState: FoldersUiState,
    archivedOriginalsCount: Int,
    onSearchQueryChange: (String) -> Unit,
    onRefresh: () -> Unit,
    onOpenWorkspacesTab: () -> Unit,
    onNewFolderClick: () -> Unit,
    onOpenFolder: (ServerFolder) -> Unit,
    onRenameFolder: (ServerFolder, String) -> Unit,
    onCopyFolderPath: (ServerFolder) -> Unit,
    showSelectionHighlight: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val spacing = FieldSyncTheme.spacing
    val extColors = FieldSyncTheme.colors
    var renameTarget by remember { mutableStateOf<ServerFolder?>(null) }

    val statusWord = when (uiState.connectionStatus) {
        is ConnectionStatus.Connected -> if (uiState.isDemoMode) "Ready" else "Connected"
        is ConnectionStatus.Checking -> "Connecting"
        is ConnectionStatus.Offline -> "Offline"
    }
    val statusLine = if (uiState.isDemoMode) {
        "Local storage • $statusWord"
    } else {
        "Server: ${uiState.serverHost} • $statusWord"
    }
    val recentFolders = uiState.filteredFolders.take(4)

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding(),
        contentPadding = PaddingValues(
            start = spacing.screenPadding,
            end = spacing.screenPadding,
            top = spacing.md,
            bottom = 112.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(spacing.lg),
    ) {
        // Top Brand & Connection Greeting Row (matching top-left reference layout)
        item(key = "home_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f),
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(extColors.kpiSkyContainer),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CloudUpload,
                            contentDescription = stringResource(R.string.cd_app_logo),
                            tint = extColors.kpiSky,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                    Spacer(modifier = Modifier.width(spacing.md))
                    Column {
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.titleMedium,
                            color = extColors.textPrimary,
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            StatusDot(status = uiState.connectionStatus)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = statusLine,
                                style = MaterialTheme.typography.labelMedium.tabularNumbers(),
                                color = extColors.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }

                CircularIconAction(
                    icon = Icons.Outlined.Refresh,
                    contentDescription = stringResource(R.string.action_refresh),
                    onClick = onRefresh,
                    modifier = Modifier.testTag("home_refresh_button"),
                )
            }
        }

        // Bold Hero Headline
        item(key = "home_headline") {
            Text(
                text = "Sync With ${stringResource(R.string.app_name)}",
                style = MaterialTheme.typography.displaySmall.copy(fontSize = 26.sp, lineHeight = 34.sp),
                color = extColors.textPrimary,
            )
        }

        // Pill Search Bar
        item(key = "home_search") {
            PillSearchBar(
                query = uiState.searchQuery,
                onQueryChange = onSearchQueryChange,
                placeholder = stringResource(R.string.folders_search_hint),
                onFilterClick = onOpenWorkspacesTab,
            )
        }

        // Soft Sky Pastel Hero KPI Card with 4 Circular White Icon Badges
        item(key = "home_kpi_hero") {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                color = extColors.pastelHeroSky,
                border = BorderStroke(1.dp, extColors.kpiSky.copy(alpha = 0.22f)),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(spacing.lg),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Photo Sync Overview",
                            style = MaterialTheme.typography.titleMedium,
                            color = extColors.textPrimary,
                        )
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surface,
                        ) {
                            Text(
                                text = "JPG ONLY",
                                style = MaterialTheme.typography.labelSmall,
                                color = extColors.kpiSky,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(spacing.lg))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        HeroKpiCircleItem(
                            icon = Icons.Outlined.FolderCopy,
                            accent = extColors.kpiSky,
                            label = "Workspaces",
                            value = uiState.totalFoldersCount.toString(),
                            modifier = Modifier.weight(1f),
                        )
                        HeroKpiCircleItem(
                            icon = Icons.Outlined.PhotoLibrary,
                            accent = extColors.kpiIndigo,
                            label = "JPG Photos",
                            value = uiState.totalImagesCount.toString(),
                            modifier = Modifier.weight(1f),
                        )
                        HeroKpiCircleItem(
                            icon = Icons.Outlined.Archive,
                            accent = extColors.kpiTeal,
                            label = "Originals",
                            value = archivedOriginalsCount.toString(),
                            modifier = Modifier.weight(1f),
                        )
                        HeroKpiCircleItem(
                            icon = Icons.Outlined.CloudDone,
                            accent = extColors.kpiAmber,
                            label = "Storage",
                            value = FieldSyncFormatters.formatBytes(uiState.totalStorageBytes),
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }

        // Centered Pill Summary Chip (matching reference "420 Files • 6 Folder")
        item(key = "home_summary_pill") {
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, extColors.border),
                ) {
                    Text(
                        text = "${uiState.totalImagesCount} JPG Images • ${uiState.totalFoldersCount} Workspaces",
                        style = MaterialTheme.typography.labelMedium.tabularNumbers(),
                        color = extColors.textSecondary,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 7.dp),
                    )
                }
            }
        }

        if (uiState.errorMessage != null) {
            item(key = "home_error") {
                ErrorBanner(
                    message = uiState.errorMessage,
                    onRetry = onRefresh,
                )
            }
        }

        if (uiState.isLoading) {
            items(3, key = { "home_skel_$it" }) {
                SkeletonRow(showDivider = false)
            }
        } else if (uiState.folders.isEmpty() && uiState.errorMessage == null) {
            item(key = "home_empty") {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, extColors.border),
                ) {
                    EmptyState(
                        icon = Icons.Outlined.FolderOff,
                        title = stringResource(R.string.folders_empty_title),
                        hint = stringResource(R.string.folders_empty_hint),
                        actionLabel = stringResource(R.string.folders_new_button),
                        onAction = onNewFolderClick,
                    )
                }
            }
        } else if (recentFolders.isNotEmpty()) {
            item(key = "home_recent_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Recent Workspaces",
                        style = MaterialTheme.typography.titleMedium,
                        color = extColors.textPrimary,
                    )
                    Text(
                        text = "See all",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onOpenWorkspacesTab)
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }
            itemsIndexed(
                items = recentFolders,
                key = { _, folder -> "home_${folder.id}" },
            ) { idx, folder ->
                FolderRow(
                    folder = folder,
                    isSelected = showSelectionHighlight && folder.id == uiState.selectedFolderId,
                    colorIndex = idx,
                    horizontalPadding = 0.dp,
                    onOpen = { onOpenFolder(folder) },
                    onRename = { renameTarget = folder },
                    onCopyPath = { onCopyFolderPath(folder) },
                )
            }
        }
    }

    renameTarget?.let { target ->
        HomeRenameWorkspaceDialog(
            folder = target,
            existingNames = uiState.folders.filter { it.id != target.id }.map { it.name },
            onDismiss = { renameTarget = null },
            onConfirm = { newName ->
                renameTarget = null
                onRenameFolder(target, newName)
            },
        )
    }
}

@Composable
private fun HomeRenameWorkspaceDialog(
    folder: ServerFolder,
    existingNames: List<String>,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    val extColors = FieldSyncTheme.colors
    var name by remember(folder.id) { mutableStateOf(folder.name) }
    val validationError = FieldSyncFormatters.validateFolderName(name, existingNames)
    val errorText = when (validationError) {
        FolderValidationError.EMPTY -> stringResource(R.string.new_folder_error_empty)
        FolderValidationError.TOO_LONG -> "Maximum 50 characters"
        FolderValidationError.INVALID_CHARACTERS -> stringResource(R.string.new_folder_error_chars)
        FolderValidationError.DUPLICATE -> stringResource(R.string.new_folder_error_duplicate)
        null -> null
    }
    val canConfirm = validationError == null && name.trim() != folder.name

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = FieldSyncTheme.shapes.card,
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Text(
                text = stringResource(R.string.folders_rename_title),
                style = MaterialTheme.typography.titleLarge,
            )
        },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { if (it.length <= 50) name = it },
                singleLine = true,
                isError = errorText != null && name.isNotEmpty(),
                label = { Text(stringResource(R.string.new_folder_label)) },
                supportingText = if (errorText != null && name.isNotEmpty()) {
                    { Text(errorText, color = extColors.error) }
                } else {
                    null
                },
                shape = FieldSyncTheme.shapes.input,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("home_rename_folder_input"),
            )
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.defaultMinSize(minHeight = 48.dp),
            ) {
                Text(stringResource(R.string.action_cancel))
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(name.trim()) },
                enabled = canConfirm,
                shape = FieldSyncTheme.shapes.button,
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("home_rename_folder_confirm"),
            ) {
                Text(stringResource(R.string.action_rename))
            }
        },
    )
}

@Composable
private fun HeroKpiCircleItem(
    icon: ImageVector,
    accent: Color,
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    val extColors = FieldSyncTheme.colors
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Surface(
            modifier = Modifier.size(48.dp),
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 2.dp,
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = accent,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = extColors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium.tabularNumbers(),
            color = extColors.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
    }
}

@Preview(showBackground = true, name = "Home Dashboard Light")
@Composable
private fun HomeDashboardLightPreview() {
    FieldSyncTheme(darkTheme = false) {
        HomeDashboardScreen(
            uiState = FoldersUiState(
                isLoading = false,
                folders = listOf(
                    ServerFolder("1", "Inspection_North_Pier", "/UploadedImages/Inspection_North_Pier", 6, 15_420_000L, 1_764_945_120_000L),
                    ServerFolder("2", "Batch_Substation_04", "/UploadedImages/Batch_Substation_04", 4, 9_840_000L, 1_764_932_000_000L),
                ),
                filteredFolders = listOf(
                    ServerFolder("1", "Inspection_North_Pier", "/UploadedImages/Inspection_North_Pier", 6, 15_420_000L, 1_764_945_120_000L),
                    ServerFolder("2", "Batch_Substation_04", "/UploadedImages/Batch_Substation_04", 4, 9_840_000L, 1_764_932_000_000L),
                ),
                connectionStatus = ConnectionStatus.Connected(14, "2.1.0"),
            ),
            archivedOriginalsCount = 1,
            onSearchQueryChange = {},
            onRefresh = {},
            onOpenWorkspacesTab = {},
            onNewFolderClick = {},
            onOpenFolder = {},
            onRenameFolder = { _, _ -> },
            onCopyFolderPath = {},
        )
    }
}

@Preview(showBackground = true, name = "Home Dashboard Dark")
@Composable
private fun HomeDashboardDarkPreview() {
    FieldSyncTheme(darkTheme = true) {
        HomeDashboardScreen(
            uiState = FoldersUiState(
                isLoading = false,
                folders = emptyList(),
                filteredFolders = emptyList(),
                connectionStatus = ConnectionStatus.Connected(14, "Local Storage"),
            ),
            archivedOriginalsCount = 0,
            onSearchQueryChange = {},
            onRefresh = {},
            onOpenWorkspacesTab = {},
            onNewFolderClick = {},
            onOpenFolder = {},
            onRenameFolder = { _, _ -> },
            onCopyFolderPath = {},
        )
    }
}
