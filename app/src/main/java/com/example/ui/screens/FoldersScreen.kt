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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Sort
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CreateNewFolder
import androidx.compose.material.icons.outlined.FileUpload
import androidx.compose.material.icons.outlined.FolderOff
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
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
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.ConnectionStatus
import com.example.data.model.FieldSyncFormatters
import com.example.data.model.FolderSortOption
import com.example.data.model.FolderValidationError
import com.example.data.model.ServerFolder
import com.example.ui.components.CircularIconAction
import com.example.ui.components.EmptyState
import com.example.ui.components.ErrorBanner
import com.example.ui.components.FolderRow
import com.example.ui.components.PillSearchBar
import com.example.ui.components.SkeletonRow
import com.example.ui.theme.FieldSyncTheme

data class FoldersUiState(
    val isLoading: Boolean = true,
    val folders: List<ServerFolder> = emptyList(),
    val filteredFolders: List<ServerFolder> = emptyList(),
    val errorMessage: String? = null,
    val searchQuery: String = "",
    val isSearchActive: Boolean = false,
    val sortOption: FolderSortOption = FolderSortOption.DATE,
    val serverHost: String = "192.168.1.50",
    val isDemoMode: Boolean = true,
    val connectionStatus: ConnectionStatus = ConnectionStatus.Checking,
    val selectedFolderId: String? = null,
) {
    val totalFoldersCount: Int get() = folders.size
    val totalImagesCount: Int get() = folders.sumOf { it.imageCount }
    val totalStorageBytes: Long get() = folders.sumOf { it.totalSizeBytes }
    val lastUploadMillis: Long get() = folders.maxOfOrNull { it.updatedAtMillis } ?: 0L
}

@Composable
fun FoldersScreen(
    uiState: FoldersUiState,
    snackbarHostState: SnackbarHostState,
    onToggleSearch: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onSortOptionSelect: (FolderSortOption) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenFolder: (ServerFolder) -> Unit,
    onNewFolderClick: () -> Unit,
    onRenameFolder: (ServerFolder, String) -> Unit,
    onCopyFolderPath: (ServerFolder) -> Unit,
    onRetry: () -> Unit,
    onQuickGalleryUpload: () -> Unit = {},
    onQuickCameraCapture: () -> Unit = {},
    showSelectionHighlight: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val spacing = FieldSyncTheme.spacing
    val extColors = FieldSyncTheme.colors
    var sortMenuExpanded by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<ServerFolder?>(null) }

    val sortLabel = when (uiState.sortOption) {
        FolderSortOption.NAME -> "Name"
        FolderSortOption.DATE -> "Recent"
        FolderSortOption.IMAGE_COUNT -> "Images"
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .statusBarsPadding(),
            contentPadding = PaddingValues(
                start = spacing.screenPadding,
                end = spacing.screenPadding,
                top = spacing.md,
                bottom = 112.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(spacing.md),
        ) {
            // Reference center-bottom header: Title on left + two circular icon buttons on right
            item(key = "workspaces_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = stringResource(R.string.folders_title),
                        style = MaterialTheme.typography.displaySmall,
                        color = extColors.textPrimary,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        CircularIconAction(
                            icon = Icons.Outlined.FileUpload,
                            contentDescription = "Quick Upload",
                            onClick = onQuickGalleryUpload,
                            modifier = Modifier.testTag("workspaces_quick_upload_button"),
                        )
                        Box {
                            CircularIconAction(
                                icon = Icons.AutoMirrored.Outlined.Sort,
                                contentDescription = stringResource(R.string.cd_sort),
                                onClick = { sortMenuExpanded = true },
                                modifier = Modifier.testTag("folders_sort_button"),
                            )
                            DropdownMenu(
                                expanded = sortMenuExpanded,
                                onDismissRequest = { sortMenuExpanded = false },
                                containerColor = MaterialTheme.colorScheme.surface,
                            ) {
                                SortMenuOption(
                                    label = stringResource(R.string.folders_sort_name),
                                    selected = uiState.sortOption == FolderSortOption.NAME,
                                    onClick = {
                                        sortMenuExpanded = false
                                        onSortOptionSelect(FolderSortOption.NAME)
                                    },
                                )
                                SortMenuOption(
                                    label = stringResource(R.string.folders_sort_date),
                                    selected = uiState.sortOption == FolderSortOption.DATE,
                                    onClick = {
                                        sortMenuExpanded = false
                                        onSortOptionSelect(FolderSortOption.DATE)
                                    },
                                )
                                SortMenuOption(
                                    label = stringResource(R.string.folders_sort_count),
                                    selected = uiState.sortOption == FolderSortOption.IMAGE_COUNT,
                                    onClick = {
                                        sortMenuExpanded = false
                                        onSortOptionSelect(FolderSortOption.IMAGE_COUNT)
                                    },
                                )
                            }
                        }
                    }
                }
            }

            // Pill Search Bar
            item(key = "workspaces_search") {
                PillSearchBar(
                    query = uiState.searchQuery,
                    onQueryChange = onSearchQueryChange,
                    placeholder = stringResource(R.string.folders_search_hint),
                    onFilterClick = { sortMenuExpanded = true },
                )
            }

            // 3 Pastel Quick-Action Pills (Upload / Workspace / Camera) — signature reference pattern!
            item(key = "workspaces_quick_pills") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    QuickActionPastelPill(
                        label = "Upload",
                        icon = Icons.Outlined.PhotoLibrary,
                        containerColor = extColors.kpiTealContainer,
                        contentColor = extColors.kpiTeal,
                        onClick = onQuickGalleryUpload,
                        testTagName = "pill_action_upload",
                        modifier = Modifier.weight(1f),
                    )
                    QuickActionPastelPill(
                        label = "New",
                        icon = Icons.Outlined.CreateNewFolder,
                        containerColor = extColors.pastelRoseSurface,
                        contentColor = extColors.pastelRoseAccent,
                        onClick = onNewFolderClick,
                        testTagName = "new_folder_fab",
                        modifier = Modifier.weight(1f),
                    )
                    QuickActionPastelPill(
                        label = "Camera",
                        icon = Icons.Outlined.PhotoCamera,
                        containerColor = extColors.kpiSkyContainer,
                        contentColor = extColors.kpiSky,
                        onClick = onQuickCameraCapture,
                        testTagName = "pill_action_camera",
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            if (uiState.errorMessage != null) {
                item(key = "error_banner") {
                    ErrorBanner(
                        message = uiState.errorMessage,
                        onRetry = onRetry,
                    )
                }
            }

            // Pastel Mint-Sky Outer Container Card holding white rounded Workspace cards
            item(key = "workspaces_pastel_container") {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(28.dp),
                    color = extColors.pastelMintSurface,
                    border = BorderStroke(1.dp, extColors.border),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(spacing.md),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { sortMenuExpanded = true }
                                    .padding(horizontal = 6.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = sortLabel,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = extColors.textPrimary,
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Icon(
                                    imageVector = Icons.Outlined.ArrowUpward,
                                    contentDescription = null,
                                    tint = extColors.textPrimary,
                                    modifier = Modifier.size(16.dp),
                                )
                            }

                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surface,
                            ) {
                                Text(
                                    text = "${uiState.filteredFolders.size} workspaces",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = extColors.textSecondary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                )
                            }
                        }

                        when {
                            uiState.isLoading -> {
                                repeat(4) {
                                    SkeletonRow(showDivider = false)
                                }
                            }

                            uiState.folders.isEmpty() && uiState.errorMessage == null -> {
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(18.dp),
                                    color = MaterialTheme.colorScheme.surface,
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

                            uiState.filteredFolders.isEmpty() -> {
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(18.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                ) {
                                    EmptyState(
                                        icon = Icons.Outlined.Search,
                                        title = stringResource(R.string.folders_empty_search_title),
                                        hint = stringResource(R.string.folders_empty_search_hint),
                                    )
                                }
                            }

                            else -> {
                                uiState.filteredFolders.forEachIndexed { index, folder ->
                                    FolderRow(
                                        folder = folder,
                                        isSelected = showSelectionHighlight && folder.id == uiState.selectedFolderId,
                                        colorIndex = index,
                                        horizontalPadding = 0.dp,
                                        onOpen = { onOpenFolder(folder) },
                                        onRename = { renameTarget = folder },
                                        onCopyPath = { onCopyFolderPath(folder) },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    renameTarget?.let { folder ->
        RenameFolderDialog(
            folder = folder,
            existingNames = uiState.folders.map { it.name },
            onDismiss = { renameTarget = null },
            onConfirm = { updatedName ->
                renameTarget = null
                onRenameFolder(folder, updatedName)
            },
        )
    }
}

@Composable
private fun QuickActionPastelPill(
    label: String,
    icon: ImageVector,
    containerColor: Color,
    contentColor: Color,
    onClick: () -> Unit,
    testTagName: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .defaultMinSize(minHeight = 46.dp)
            .clip(RoundedCornerShape(24.dp))
            .clickable(onClick = onClick)
            .testTag(testTagName),
        shape = RoundedCornerShape(24.dp),
        color = containerColor,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = contentColor,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = FieldSyncTheme.colors.textPrimary,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun SortMenuOption(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    DropdownMenuItem(
        text = {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
            )
        },
        trailingIcon = if (selected) {
            {
                Icon(
                    imageVector = Icons.Outlined.Check,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                )
            }
        } else {
            null
        },
        onClick = onClick,
    )
}

@Composable
private fun RenameFolderDialog(
    folder: ServerFolder,
    existingNames: List<String>,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    var name by remember(folder.id) { mutableStateOf(folder.name) }
    val error = FieldSyncFormatters.validateFolderName(
        rawName = name,
        existingNames = existingNames,
        ignoreCurrentName = folder.name,
    )
    val errorText = when (error) {
        FolderValidationError.EMPTY -> stringResource(R.string.new_folder_error_empty)
        FolderValidationError.INVALID_CHARACTERS -> stringResource(R.string.new_folder_error_chars)
        FolderValidationError.DUPLICATE -> stringResource(R.string.new_folder_error_duplicate)
        FolderValidationError.TOO_LONG -> "Maximum 50 characters"
        null -> null
    }
    val canSave = error == null && !name.trim().equals(folder.name, ignoreCase = false)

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
            Column {
                OutlinedTextField(
                    value = name,
                    onValueChange = { if (it.length <= 50) name = it },
                    label = { Text(stringResource(R.string.new_folder_label)) },
                    singleLine = true,
                    isError = errorText != null,
                    shape = FieldSyncTheme.shapes.input,
                    supportingText = {
                        Text(text = errorText ?: " ")
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("rename_folder_input"),
                )
            }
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
                enabled = canSave,
                shape = FieldSyncTheme.shapes.button,
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("rename_folder_confirm"),
            ) {
                Text(stringResource(R.string.action_rename))
            }
        },
    )
}

private val PreviewSampleFolders = listOf(
    ServerFolder("1", "Inspection_North_Pier", "/UploadedImages/Inspection_North_Pier", 128, 358_612_992L, 1_764_945_120_000L),
    ServerFolder("2", "Batch_Substation_04", "/UploadedImages/Batch_Substation_04", 64, 149_200_000L, 1_764_932_000_000L),
    ServerFolder("3", "05-12-2026_RoofAudit", "/UploadedImages/05-12-2026_RoofAudit", 19, 44_900_000L, 1_764_880_000_000L),
)

@Preview(showBackground = true, name = "Workspaces Light")
@Composable
private fun FoldersScreenLightPreview() {
    FieldSyncTheme(darkTheme = false) {
        FoldersScreen(
            uiState = FoldersUiState(
                isLoading = false,
                folders = PreviewSampleFolders,
                filteredFolders = PreviewSampleFolders,
                connectionStatus = ConnectionStatus.Connected(14, "2.1.0"),
            ),
            snackbarHostState = remember { SnackbarHostState() },
            onToggleSearch = {},
            onSearchQueryChange = {},
            onSortOptionSelect = {},
            onOpenSettings = {},
            onOpenFolder = {},
            onNewFolderClick = {},
            onRenameFolder = { _, _ -> },
            onCopyFolderPath = {},
            onRetry = {},
        )
    }
}

@Preview(showBackground = true, name = "Workspaces Dark")
@Composable
private fun FoldersScreenDarkPreview() {
    FieldSyncTheme(darkTheme = true) {
        FoldersScreen(
            uiState = FoldersUiState(
                isLoading = false,
                folders = PreviewSampleFolders,
                filteredFolders = PreviewSampleFolders,
                connectionStatus = ConnectionStatus.Connected(14, "2.1.0"),
            ),
            snackbarHostState = remember { SnackbarHostState() },
            onToggleSearch = {},
            onSearchQueryChange = {},
            onSortOptionSelect = {},
            onOpenSettings = {},
            onOpenFolder = {},
            onNewFolderClick = {},
            onRenameFolder = { _, _ -> },
            onCopyFolderPath = {},
            onRetry = {},
        )
    }
}
