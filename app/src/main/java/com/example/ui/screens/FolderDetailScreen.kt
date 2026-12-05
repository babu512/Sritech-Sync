package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.AutoAwesomeMotion
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.FolderSpecial
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import coil.compose.SubcomposeAsyncImage
import com.example.R
import com.example.data.ActiveUploadMetrics
import com.example.data.model.FieldSyncFormatters
import com.example.data.model.FormatSubfolderSummary
import com.example.data.model.ServerFolder
import com.example.data.model.ServerImage
import com.example.data.model.UploadQueueItem
import com.example.data.model.UploadStatus
import com.example.ui.components.AppTopBar
import com.example.ui.components.EmptyState
import com.example.ui.components.ErrorBanner
import com.example.ui.components.QueueItemRow
import com.example.ui.components.StatTile
import com.example.ui.components.UploadBottomPanel
import com.example.ui.theme.FieldSyncTheme
import com.example.ui.theme.MonospaceLabelStyle
import com.example.ui.theme.tabularNumbers

enum class FolderDetailTab {
    UPLOAD,
    ON_SERVER,
}

data class FolderDetailUiState(
    val folder: ServerFolder? = null,
    val selectedTab: FolderDetailTab = FolderDetailTab.UPLOAD,
    val queueItems: List<UploadQueueItem> = emptyList(),
    val serverImages: List<ServerImage> = emptyList(),
    val activeArchiveSubfolder: String? = null,
    val isServerLoading: Boolean = false,
    val serverError: String? = null,
    val uploadBannerError: String? = null,
    val uploadMetrics: ActiveUploadMetrics = ActiveUploadMetrics(),
    val selectedImageIds: Set<String> = emptySet(),
) {
    val pendingQueueItems: List<UploadQueueItem>
        get() = queueItems.filter { it.status == UploadStatus.QUEUED || it.status == UploadStatus.FAILED }

    val pendingBytes: Long
        get() = pendingQueueItems.sumOf { it.sizeBytes }

    val mainJpgImages: List<ServerImage>
        get() = serverImages.filter { it.formatSubfolder == null }

    val archivedOriginalImages: List<ServerImage>
        get() = serverImages.filter { it.formatSubfolder != null }

    val formatSubfolders: List<FormatSubfolderSummary>
        get() {
            val basePath = folder?.serverPath ?: "/UploadedImages"
            return archivedOriginalImages
                .groupBy { it.formatSubfolder!! }
                .entries
                .sortedBy { it.key }
                .map { (formatName, files) ->
                    FormatSubfolderSummary(
                        formatName = formatName,
                        folderPath = "$basePath/$formatName",
                        fileCount = files.size,
                        totalSizeBytes = files.sumOf { it.sizeBytes },
                        files = files,
                    )
                }
        }

    val displayedServerImages: List<ServerImage>
        get() = if (activeArchiveSubfolder == null) {
            mainJpgImages
        } else {
            serverImages.filter { it.formatSubfolder == activeArchiveSubfolder }
        }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun FolderDetailScreen(
    uiState: FolderDetailUiState,
    snackbarHostState: SnackbarHostState,
    showBackButton: Boolean,
    onNavigateBack: () -> Unit,
    onSelectTab: (FolderDetailTab) -> Unit,
    onCameraClick: () -> Unit,
    onGalleryClick: () -> Unit,
    onStartUpload: () -> Unit,
    onCancelUpload: () -> Unit,
    onRetryQueueItem: (UploadQueueItem) -> Unit,
    onRemoveQueueItem: (UploadQueueItem) -> Unit,
    onImageTap: (Int) -> Unit,
    onImageLongPress: (String) -> Unit,
    onToggleImageSelection: (String) -> Unit,
    onClearSelection: () -> Unit,
    onDeleteSelectedImages: () -> Unit,
    onRefreshServerImages: () -> Unit,
    onCopyFolderPath: () -> Unit,
    onDismissUploadBanner: () -> Unit,
    onSelectArchiveSubfolder: (String?) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val spacing = FieldSyncTheme.spacing
    val extColors = FieldSyncTheme.colors
    var menuExpanded by remember { mutableStateOf(false) }

    val folder = uiState.folder
    val subtitle = folder?.let {
        val countWord = if (it.imageCount == 1) "1 JPG image" else "${it.imageCount} JPG images"
        "$countWord • ${FieldSyncFormatters.formatBytes(it.totalSizeBytes)}"
    }
    val inSelectionMode = uiState.selectedImageIds.isNotEmpty() && uiState.selectedTab == FolderDetailTab.ON_SERVER

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            if (inSelectionMode) {
                AppTopBar(
                    title = "${uiState.selectedImageIds.size} selected",
                    onNavigateBack = onClearSelection,
                    actions = {
                        IconButton(
                            onClick = onDeleteSelectedImages,
                            modifier = Modifier
                                .size(spacing.minTouchTarget)
                                .testTag("delete_selected_images_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteOutline,
                                contentDescription = stringResource(R.string.cd_delete_selected),
                                tint = extColors.error,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    },
                )
            } else {
                AppTopBar(
                    title = folder?.name ?: "",
                    subtitle = subtitle,
                    onNavigateBack = if (showBackButton) onNavigateBack else null,
                    actions = {
                        Box {
                            IconButton(
                                onClick = { menuExpanded = true },
                                modifier = Modifier
                                    .size(spacing.minTouchTarget)
                                    .testTag("detail_overflow_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.MoreVert,
                                    contentDescription = stringResource(R.string.cd_more_options),
                                    tint = extColors.textPrimary,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                            DropdownMenu(
                                expanded = menuExpanded,
                                onDismissRequest = { menuExpanded = false },
                                containerColor = MaterialTheme.colorScheme.surface,
                            ) {
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.action_refresh)) },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Outlined.Refresh,
                                            contentDescription = null,
                                            modifier = Modifier.size(20.dp),
                                        )
                                    },
                                    onClick = {
                                        menuExpanded = false
                                        onRefreshServerImages()
                                    },
                                )
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.action_copy_path)) },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Outlined.ContentCopy,
                                            contentDescription = null,
                                            modifier = Modifier.size(20.dp),
                                        )
                                    },
                                    onClick = {
                                        menuExpanded = false
                                        onCopyFolderPath()
                                    },
                                )
                            }
                        }
                    },
                )
            }
        },
        bottomBar = {
            if (uiState.selectedTab == FolderDetailTab.UPLOAD) {
                UploadBottomPanel(
                    pendingCount = uiState.pendingQueueItems.size,
                    pendingBytes = uiState.pendingBytes,
                    metrics = uiState.uploadMetrics,
                    onUpload = onStartUpload,
                    onCancel = onCancelUpload,
                )
            }
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            // Segmented control: Upload | On Server
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(horizontal = spacing.screenPadding, vertical = spacing.md),
            ) {
                SingleChoiceSegmentedButtonRow(
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    val tabs = listOf(
                        FolderDetailTab.UPLOAD to stringResource(R.string.detail_tab_upload),
                        FolderDetailTab.ON_SERVER to stringResource(R.string.detail_tab_on_server),
                    )
                    tabs.forEachIndexed { index, (tab, label) ->
                        SegmentedButton(
                            selected = uiState.selectedTab == tab,
                            onClick = { onSelectTab(tab) },
                            shape = SegmentedButtonDefaults.itemShape(
                                index = index,
                                count = tabs.size,
                                baseShape = FieldSyncTheme.shapes.button,
                            ),
                            border = SegmentedButtonDefaults.borderStroke(
                                color = extColors.border,
                                width = spacing.borderWidth,
                            ),
                            colors = SegmentedButtonDefaults.colors(
                                activeContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                activeContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                inactiveContainerColor = MaterialTheme.colorScheme.surface,
                                inactiveContentColor = extColors.textSecondary,
                            ),
                            modifier = Modifier
                                .defaultMinSize(minHeight = spacing.minTouchTarget)
                                .testTag("detail_tab_${tab.name.lowercase()}"),
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge,
                            )
                        }
                    }
                }
            }

            HorizontalDivider(thickness = spacing.borderWidth, color = extColors.border)

            when (uiState.selectedTab) {
                FolderDetailTab.UPLOAD -> {
                    UploadTabContent(
                        uiState = uiState,
                        onCameraClick = onCameraClick,
                        onGalleryClick = onGalleryClick,
                        onRetryQueueItem = onRetryQueueItem,
                        onRemoveQueueItem = onRemoveQueueItem,
                        onDismissBanner = onDismissUploadBanner,
                    )
                }

                FolderDetailTab.ON_SERVER -> {
                    OnServerTabContent(
                        uiState = uiState,
                        onImageTap = onImageTap,
                        onImageLongPress = onImageLongPress,
                        onToggleSelection = onToggleImageSelection,
                        onSelectArchiveSubfolder = onSelectArchiveSubfolder,
                        onRetry = onRefreshServerImages,
                    )
                }
            }
        }
    }
}

@Composable
private fun UploadTabContent(
    uiState: FolderDetailUiState,
    onCameraClick: () -> Unit,
    onGalleryClick: () -> Unit,
    onRetryQueueItem: (UploadQueueItem) -> Unit,
    onRemoveQueueItem: (UploadQueueItem) -> Unit,
    onDismissBanner: () -> Unit,
) {
    val spacing = FieldSyncTheme.spacing
    val extColors = FieldSyncTheme.colors

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = spacing.xl),
    ) {
        // Mandatory JPG conversion & archive policy banner
        item(key = "jpg_policy_banner") {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        start = spacing.screenPadding,
                        end = spacing.screenPadding,
                        top = spacing.lg,
                    ),
                shape = FieldSyncTheme.shapes.card,
                color = extColors.kpiSkyContainer.copy(alpha = 0.65f),
                border = BorderStroke(spacing.borderWidth, extColors.kpiSky.copy(alpha = 0.30f)),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(spacing.md),
                    verticalAlignment = Alignment.Top,
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(FieldSyncTheme.shapes.chip)
                            .background(MaterialTheme.colorScheme.surface),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AutoAwesomeMotion,
                            contentDescription = null,
                            tint = extColors.kpiSky,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                    Spacer(modifier = Modifier.width(spacing.md))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Mandatory JPG Format",
                            style = MaterialTheme.typography.titleMedium,
                            color = extColors.textPrimary,
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "All images upload as JPG named after this workspace. Non-JPG files (PNG, WEBP, HEIC) are archived safely inside /<FORMAT>/ subfolders before conversion.",
                            style = MaterialTheme.typography.bodySmall,
                            color = extColors.textSecondary,
                        )
                    }
                }
            }
        }

        // Colorful Capture Action Cards (Camera & Gallery)
        item(key = "capture_actions") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = spacing.screenPadding, vertical = spacing.md),
                horizontalArrangement = Arrangement.spacedBy(spacing.md),
            ) {
                CaptureActionCard(
                    title = stringResource(R.string.detail_camera),
                    subtitle = "Capture as JPG",
                    icon = Icons.Outlined.PhotoCamera,
                    contentDesc = stringResource(R.string.cd_camera),
                    accentColor = extColors.kpiSky,
                    containerColor = extColors.kpiSkyContainer,
                    onClick = onCameraClick,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("detail_camera_button"),
                )

                CaptureActionCard(
                    title = stringResource(R.string.detail_gallery),
                    subtitle = "Auto-convert to JPG",
                    icon = Icons.Outlined.PhotoLibrary,
                    contentDesc = stringResource(R.string.cd_gallery),
                    accentColor = extColors.kpiIndigo,
                    containerColor = extColors.kpiIndigoContainer,
                    onClick = onGalleryClick,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("detail_gallery_button"),
                )
            }
        }

        if (uiState.uploadBannerError != null) {
            item(key = "upload_error") {
                ErrorBanner(
                    message = uiState.uploadBannerError,
                    retryLabel = stringResource(R.string.action_close),
                    onRetry = onDismissBanner,
                    modifier = Modifier.padding(
                        start = spacing.screenPadding,
                        end = spacing.screenPadding,
                        bottom = spacing.md,
                    ),
                )
            }
        }

        if (uiState.queueItems.isEmpty()) {
            item(key = "queue_empty") {
                EmptyState(
                    icon = Icons.Outlined.CloudUpload,
                    title = stringResource(R.string.detail_queue_empty_title),
                    hint = stringResource(R.string.detail_queue_empty_hint),
                )
            }
        } else {
            item(key = "queue_top_border") {
                HorizontalDivider(thickness = spacing.borderWidth, color = extColors.border)
            }
            items(
                items = uiState.queueItems,
                key = { it.id },
            ) { item ->
                QueueItemRow(
                    item = item,
                    onRetry = { onRetryQueueItem(item) },
                    onRemove = { onRemoveQueueItem(item) },
                )
            }
        }
    }
}

@Composable
private fun CaptureActionCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    contentDesc: String,
    accentColor: Color,
    containerColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = FieldSyncTheme.spacing
    val extColors = FieldSyncTheme.colors

    Surface(
        modifier = modifier,
        shape = FieldSyncTheme.shapes.card,
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 1.dp,
        border = BorderStroke(spacing.borderWidth, accentColor.copy(alpha = 0.28f)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 64.dp)
                .clickable(onClick = onClick)
                .padding(spacing.md),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(FieldSyncTheme.shapes.chip)
                    .background(containerColor),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = contentDesc,
                    tint = accentColor,
                    modifier = Modifier.size(20.dp),
                )
            }
            Spacer(modifier = Modifier.width(spacing.sm))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = extColors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = accentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun OnServerTabContent(
    uiState: FolderDetailUiState,
    onImageTap: (Int) -> Unit,
    onImageLongPress: (String) -> Unit,
    onToggleSelection: (String) -> Unit,
    onSelectArchiveSubfolder: (String?) -> Unit,
    onRetry: () -> Unit,
) {
    val spacing = FieldSyncTheme.spacing
    val extColors = FieldSyncTheme.colors
    val inSelectionMode = uiState.selectedImageIds.isNotEmpty()
    val displayedImages = uiState.displayedServerImages

    when {
        uiState.isServerLoading -> {
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                horizontalArrangement = Arrangement.spacedBy(spacing.gridGap),
                verticalArrangement = Arrangement.spacedBy(spacing.gridGap),
                contentPadding = PaddingValues(spacing.gridGap),
                modifier = Modifier.fillMaxSize(),
            ) {
                items(12) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(1f)
                            .background(extColors.skeleton),
                    )
                }
            }
        }

        uiState.serverError != null -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(spacing.screenPadding),
            ) {
                ErrorBanner(
                    message = uiState.serverError,
                    onRetry = onRetry,
                )
            }
        }

        uiState.mainJpgImages.isEmpty() && uiState.formatSubfolders.isEmpty() -> {
            EmptyState(
                icon = Icons.Outlined.Image,
                title = stringResource(R.string.detail_server_empty_title),
                hint = stringResource(R.string.detail_server_empty_hint),
            )
        }

        else -> {
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                horizontalArrangement = Arrangement.spacedBy(spacing.gridGap),
                verticalArrangement = Arrangement.spacedBy(spacing.gridGap),
                contentPadding = PaddingValues(bottom = spacing.xxl),
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("server_images_grid"),
            ) {
                // Workspace KPI strip (JPG files + Archived original format count)
                item(span = { GridItemSpan(maxLineSpan) }, key = "server_kpi_strip") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(
                                horizontal = spacing.screenPadding,
                                vertical = spacing.md,
                            ),
                        horizontalArrangement = Arrangement.spacedBy(spacing.md),
                    ) {
                        StatTile(
                            label = "Mandatory JPG",
                            value = uiState.mainJpgImages.size.toString(),
                            caption = "Main workspace",
                            icon = Icons.Outlined.PhotoLibrary,
                            accentColor = extColors.kpiSky,
                            containerColor = extColors.kpiSkyContainer,
                            modifier = Modifier.weight(1f),
                        )
                        StatTile(
                            label = "Originals kept",
                            value = uiState.archivedOriginalImages.size.toString(),
                            caption = if (uiState.formatSubfolders.isEmpty()) {
                                "No non-JPG uploads"
                            } else {
                                "${uiState.formatSubfolders.size} format subfolder(s)"
                            },
                            icon = Icons.Outlined.Archive,
                            accentColor = extColors.kpiTeal,
                            containerColor = extColors.kpiTealContainer,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                // Active archive subfolder breadcrumb OR auto-created format subfolders list
                if (uiState.activeArchiveSubfolder != null) {
                    item(span = { GridItemSpan(maxLineSpan) }, key = "archive_breadcrumb") {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(
                                    start = spacing.screenPadding,
                                    end = spacing.screenPadding,
                                    bottom = spacing.md,
                                ),
                            shape = FieldSyncTheme.shapes.card,
                            color = extColors.kpiTealContainer,
                            border = BorderStroke(spacing.borderWidth, extColors.kpiTeal.copy(alpha = 0.35f)),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = spacing.md, vertical = spacing.xs),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Original ${uiState.activeArchiveSubfolder} Archive",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = extColors.textPrimary,
                                    )
                                    Text(
                                        text = "${uiState.folder?.serverPath}/${uiState.activeArchiveSubfolder}",
                                        style = MonospaceLabelStyle,
                                        color = extColors.kpiTeal,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                TextButton(
                                    onClick = { onSelectArchiveSubfolder(null) },
                                    modifier = Modifier
                                        .defaultMinSize(minHeight = spacing.minTouchTarget)
                                        .testTag("archive_back_to_jpg"),
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                                        contentDescription = null,
                                        tint = extColors.kpiTeal,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(modifier = Modifier.width(spacing.xs))
                                    Text(
                                        text = "JPG Folder",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = extColors.kpiTeal,
                                    )
                                }
                            }
                        }
                    }
                } else if (uiState.formatSubfolders.isNotEmpty()) {
                    item(span = { GridItemSpan(maxLineSpan) }, key = "format_subfolders_section") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(
                                    start = spacing.screenPadding,
                                    end = spacing.screenPadding,
                                    bottom = spacing.md,
                                ),
                            verticalArrangement = Arrangement.spacedBy(spacing.sm),
                        ) {
                            Text(
                                text = "ORIGINAL FORMAT SUBFOLDERS",
                                style = MaterialTheme.typography.labelMedium,
                                color = extColors.textSecondary,
                            )
                            uiState.formatSubfolders.forEach { subfolder ->
                                FormatSubfolderCard(
                                    subfolder = subfolder,
                                    onClick = { onSelectArchiveSubfolder(subfolder.formatName) },
                                )
                            }
                            Spacer(modifier = Modifier.height(spacing.xs))
                            Text(
                                text = "CONVERTED & UPLOADED JPG FILES",
                                style = MaterialTheme.typography.labelMedium,
                                color = extColors.textSecondary,
                            )
                        }
                    }
                }

                itemsIndexed(
                    items = displayedImages,
                    key = { _, img -> img.id },
                ) { index, image ->
                    val selected = image.id in uiState.selectedImageIds
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(1f)
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .combinedClickable(
                                onClick = {
                                    if (inSelectionMode) {
                                        onToggleSelection(image.id)
                                    } else {
                                        onImageTap(index)
                                    }
                                },
                                onLongClick = { onImageLongPress(image.id) },
                            )
                            .then(
                                if (selected) {
                                    Modifier.border(2.dp, MaterialTheme.colorScheme.primary)
                                } else {
                                    Modifier
                                },
                            )
                            .testTag("server_image_${image.id}"),
                    ) {
                        SubcomposeAsyncImage(
                            model = image.thumbnailUrl,
                            contentDescription = image.fileName,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                            error = {
                                Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Image,
                                        contentDescription = null,
                                        tint = extColors.textSecondary,
                                        modifier = Modifier.size(24.dp),
                                    )
                                }
                            },
                        )

                        // Format pill badge on thumbnail bottom-start
                        val badgeLabel = image.formatSubfolder ?: "JPG"
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(spacing.xs)
                                .background(
                                    color = extColors.viewerOverlayScrim,
                                    shape = FieldSyncTheme.shapes.chip,
                                )
                                .padding(horizontal = 6.dp, vertical = 2.dp),
                        ) {
                            Text(
                                text = badgeLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = extColors.viewerContent,
                            )
                        }

                        if (inSelectionMode) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(spacing.xs)
                                    .background(
                                        color = extColors.viewerOverlayScrim,
                                        shape = FieldSyncTheme.shapes.chip,
                                    )
                                    .padding(2.dp),
                            ) {
                                Icon(
                                    imageVector = if (selected) {
                                        Icons.Outlined.CheckCircle
                                    } else {
                                        Icons.Outlined.RadioButtonUnchecked
                                    },
                                    contentDescription = null,
                                    tint = if (selected) MaterialTheme.colorScheme.primary else extColors.viewerContent,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FormatSubfolderCard(
    subfolder: FormatSubfolderSummary,
    onClick: () -> Unit,
) {
    val spacing = FieldSyncTheme.spacing
    val extColors = FieldSyncTheme.colors
    val fileLabel = if (subfolder.fileCount == 1) "1 original file" else "${subfolder.fileCount} original files"

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("format_subfolder_${subfolder.formatName}"),
        shape = FieldSyncTheme.shapes.card,
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 1.dp,
        border = BorderStroke(spacing.borderWidth, extColors.kpiTeal.copy(alpha = 0.30f)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(spacing.md),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(FieldSyncTheme.shapes.chip)
                    .background(extColors.kpiTealContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Outlined.FolderSpecial,
                    contentDescription = null,
                    tint = extColors.kpiTeal,
                    modifier = Modifier.size(20.dp),
                )
            }
            Spacer(modifier = Modifier.width(spacing.md))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                ) {
                    Text(
                        text = "${subfolder.formatName} Originals",
                        style = MaterialTheme.typography.titleMedium,
                        color = extColors.textPrimary,
                    )
                    Surface(
                        shape = FieldSyncTheme.shapes.chip,
                        color = extColors.kpiTealContainer,
                    ) {
                        Text(
                            text = "/${subfolder.formatName}/",
                            style = MaterialTheme.typography.labelSmall,
                            color = extColors.kpiTeal,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "$fileLabel • ${FieldSyncFormatters.formatBytes(subfolder.totalSizeBytes)}",
                    style = MaterialTheme.typography.labelMedium.tabularNumbers(),
                    color = extColors.textSecondary,
                )
            }
            Icon(
                imageVector = Icons.Outlined.ChevronRight,
                contentDescription = null,
                tint = extColors.textSecondary,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

private val PreviewDetailFolder = ServerFolder(
    id = "fld-1",
    name = "Inspection_North_Pier",
    serverPath = "/UploadedImages/Inspection_North_Pier",
    imageCount = 128,
    totalSizeBytes = 358_612_992L,
    updatedAtMillis = 1_764_945_120_000L,
)

private val PreviewQueueItems = listOf(
    UploadQueueItem(1, "fld-1", "", "Inspection_North_Pier_001.jpg", 2_516_582L, 4000, 3000, UploadStatus.UPLOADING, 0.64f, originalFormat = "PNG"),
    UploadQueueItem(2, "fld-1", "", "Inspection_North_Pier_002.jpg", 2_890_112L, 4000, 3000, UploadStatus.QUEUED, 0f, originalFormat = "JPG"),
    UploadQueueItem(3, "fld-1", "", "Inspection_North_Pier_003.jpg", 2_120_000L, 4000, 3000, UploadStatus.DONE, 1f, originalFormat = "WEBP"),
)

@Preview(showBackground = true, name = "Workspace Detail Light")
@Composable
private fun FolderDetailLightPreview() {
    FieldSyncTheme(darkTheme = false) {
        FolderDetailScreen(
            uiState = FolderDetailUiState(
                folder = PreviewDetailFolder,
                selectedTab = FolderDetailTab.UPLOAD,
                queueItems = PreviewQueueItems,
                uploadMetrics = ActiveUploadMetrics(
                    isUploading = true,
                    completedCount = 3,
                    totalCount = 5,
                    overallProgress = 0.62f,
                    bytesPerSecond = 1_258_291L,
                ),
            ),
            snackbarHostState = remember { SnackbarHostState() },
            showBackButton = true,
            onNavigateBack = {},
            onSelectTab = {},
            onCameraClick = {},
            onGalleryClick = {},
            onStartUpload = {},
            onCancelUpload = {},
            onRetryQueueItem = {},
            onRemoveQueueItem = {},
            onImageTap = {},
            onImageLongPress = {},
            onToggleImageSelection = {},
            onClearSelection = {},
            onDeleteSelectedImages = {},
            onRefreshServerImages = {},
            onCopyFolderPath = {},
            onDismissUploadBanner = {},
        )
    }
}

@Preview(showBackground = true, name = "Workspace Detail Dark")
@Composable
private fun FolderDetailDarkPreview() {
    FieldSyncTheme(darkTheme = true) {
        FolderDetailScreen(
            uiState = FolderDetailUiState(
                folder = PreviewDetailFolder,
                selectedTab = FolderDetailTab.UPLOAD,
                queueItems = PreviewQueueItems,
            ),
            snackbarHostState = remember { SnackbarHostState() },
            showBackButton = true,
            onNavigateBack = {},
            onSelectTab = {},
            onCameraClick = {},
            onGalleryClick = {},
            onStartUpload = {},
            onCancelUpload = {},
            onRetryQueueItem = {},
            onRemoveQueueItem = {},
            onImageTap = {},
            onImageLongPress = {},
            onToggleImageSelection = {},
            onClearSelection = {},
            onDeleteSelectedImages = {},
            onRefreshServerImages = {},
            onCopyFolderPath = {},
            onDismissUploadBanner = {},
        )
    }
}
