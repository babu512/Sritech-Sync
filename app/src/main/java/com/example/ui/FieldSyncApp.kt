package com.example.ui

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.BuildConfig
import com.example.R
import com.example.data.model.ThemePreference
import com.example.ui.components.EmptyState
import com.example.ui.components.FloatingPillBottomDock
import com.example.ui.components.MainDockTab
import com.example.ui.screens.FolderDetailScreen
import com.example.ui.screens.FolderDetailTab
import com.example.ui.screens.FoldersScreen
import com.example.ui.screens.HomeDashboardScreen
import com.example.ui.screens.ImageViewerScreen
import com.example.ui.screens.NewFolderBottomSheet
import com.example.ui.screens.PhotosScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.theme.FieldSyncTheme
import java.io.File

object FieldSyncRoutes {
    const val SPLASH = "splash"
    const val HOME = "home"
    const val DETAIL = "detail"
    const val VIEWER = "viewer/{index}"
    const val SETTINGS = "settings"

    fun viewer(index: Int): String = "viewer/$index"
}

@Composable
fun FieldSyncApp(
    viewModel: FieldSyncViewModel,
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val foldersUiState by viewModel.foldersUiState.collectAsStateWithLifecycle()
    val detailUiState by viewModel.detailUiState.collectAsStateWithLifecycle()
    val settingsUiState by viewModel.settingsUiState.collectAsStateWithLifecycle()
    val newFolderSheetState by viewModel.newFolderSheet.collectAsStateWithLifecycle()
    val albums by viewModel.albums.collectAsStateWithLifecycle()
    val allJpgImages by viewModel.allJpgImages.collectAsStateWithLifecycle()
    val archivedOriginalsCount by viewModel.archivedOriginalsCount.collectAsStateWithLifecycle()
    val viewerImages by viewModel.viewerImages.collectAsStateWithLifecycle()

    val darkTheme = when (settings.themePreference) {
        ThemePreference.SYSTEM -> isSystemInDarkTheme()
        ThemePreference.LIGHT -> false
        ThemePreference.DARK -> true
    }

    FieldSyncTheme(darkTheme = darkTheme) {
        val navController = rememberNavController()
        val context = LocalContext.current
        val clipboardManager = LocalClipboardManager.current

        val foldersSnackbarHost = remember { SnackbarHostState() }
        val detailSnackbarHost = remember { SnackbarHostState() }
        val settingsSnackbarHost = remember { SnackbarHostState() }

        val cameraPermissionDeniedMessage = stringResource(R.string.detail_camera_permission_denied)
        var pendingCameraFile by remember { mutableStateOf<File?>(null) }

        val takePictureLauncher = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.TakePicture(),
        ) { success ->
            val file = pendingCameraFile
            pendingCameraFile = null
            if (success && file != null) {
                viewModel.enqueueCapturedFile(file)
            }
        }

        val cameraPermissionLauncher = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.RequestPermission(),
        ) { granted ->
            if (granted) {
                val (uri, file) = viewModel.createCameraCaptureUri()
                pendingCameraFile = file
                takePictureLauncher.launch(uri)
            } else {
                viewModel.showUploadBannerError(cameraPermissionDeniedMessage)
            }
        }

        val galleryPickerLauncher = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.PickMultipleVisualMedia(),
        ) { uris ->
            if (uris.isNotEmpty()) {
                viewModel.enqueueGalleryUris(uris)
            }
        }

        val launchCamera: () -> Unit = {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.CAMERA,
            ) == PackageManager.PERMISSION_GRANTED
            if (granted) {
                val (uri, file) = viewModel.createCameraCaptureUri()
                pendingCameraFile = file
                takePictureLauncher.launch(uri)
            } else {
                cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
            }
        }

        val launchGallery: () -> Unit = {
            galleryPickerLauncher.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
            )
        }

        val copyPathToClipboard: (String) -> Unit = { path ->
            clipboardManager.setText(AnnotatedString(path))
            viewModel.notifyPathCopied()
        }

        LaunchedEffect(Unit) {
            viewModel.foldersSnackbar.collect { message ->
                foldersSnackbarHost.showSnackbar(
                    message = message,
                    duration = SnackbarDuration.Short,
                )
            }
        }

        LaunchedEffect(Unit) {
            viewModel.detailSnackbar.collect { event ->
                when (event) {
                    is DetailSnackbarEvent.UploadCompleted -> {
                        val fileWord = if (event.count == 1) "file" else "files"
                        val result = detailSnackbarHost.showSnackbar(
                            message = "${event.count} $fileWord uploaded",
                            actionLabel = "View",
                            duration = SnackbarDuration.Short,
                        )
                        if (result == SnackbarResult.ActionPerformed) {
                            viewModel.selectDetailTab(FolderDetailTab.ON_SERVER)
                        }
                    }

                    is DetailSnackbarEvent.Message -> {
                        detailSnackbarHost.showSnackbar(
                            message = event.text,
                            duration = SnackbarDuration.Short,
                        )
                    }
                }
            }
        }

        LaunchedEffect(Unit) {
            viewModel.settingsSnackbar.collect { message ->
                settingsSnackbarHost.showSnackbar(
                    message = message,
                    duration = SnackbarDuration.Short,
                )
            }
        }

        NavHost(
            navController = navController,
            startDestination = FieldSyncRoutes.SPLASH,
        ) {
            composable(FieldSyncRoutes.SPLASH) {
                SplashScreen(
                    versionName = BuildConfig.VERSION_NAME,
                    onFinished = {
                        navController.navigate(FieldSyncRoutes.HOME) {
                            popUpTo(FieldSyncRoutes.SPLASH) { inclusive = true }
                        }
                    },
                )
            }

            composable(FieldSyncRoutes.HOME) {
                var selectedDockTab by rememberSaveable { mutableStateOf(MainDockTab.HOME) }

                BackHandler(enabled = selectedDockTab != MainDockTab.HOME) {
                    selectedDockTab = MainDockTab.HOME
                }

                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val isTabletTwoPane = maxWidth >= 840.dp

                    val openActiveWorkspaceForUpload: (launchAction: (() -> Unit)?) -> Unit = { action ->
                        val targetFolder = detailUiState.folder ?: foldersUiState.folders.firstOrNull()
                        if (targetFolder != null) {
                            viewModel.selectFolder(targetFolder.id)
                            viewModel.selectDetailTab(FolderDetailTab.UPLOAD)
                            if (!isTabletTwoPane) {
                                navController.navigate(FieldSyncRoutes.DETAIL)
                            }
                            action?.invoke()
                        } else {
                            viewModel.openNewFolderSheet()
                        }
                    }

                    val openWorkspaceDetail: (folderId: String, initialTab: FolderDetailTab) -> Unit = { folderId, initialTab ->
                        viewModel.selectFolder(folderId)
                        viewModel.selectDetailTab(initialTab)
                        if (!isTabletTwoPane) {
                            navController.navigate(FieldSyncRoutes.DETAIL)
                        }
                    }

                    Box(modifier = Modifier.fillMaxSize()) {
                        if (isTabletTwoPane && (selectedDockTab == MainDockTab.HOME || selectedDockTab == MainDockTab.WORKSPACES)) {
                            Row(modifier = Modifier.fillMaxSize()) {
                                Box(
                                    modifier = Modifier
                                        .width(400.dp)
                                        .fillMaxHeight(),
                                ) {
                                    when (selectedDockTab) {
                                        MainDockTab.HOME -> {
                                            HomeDashboardScreen(
                                                uiState = foldersUiState,
                                                archivedOriginalsCount = archivedOriginalsCount,
                                                onSearchQueryChange = viewModel::updateSearchQuery,
                                                onRefresh = viewModel::refreshFolders,
                                                onOpenWorkspacesTab = { selectedDockTab = MainDockTab.WORKSPACES },
                                                onNewFolderClick = viewModel::openNewFolderSheet,
                                                onOpenFolder = { folder ->
                                                    openWorkspaceDetail(folder.id, FolderDetailTab.UPLOAD)
                                                },
                                                onRenameFolder = viewModel::renameFolder,
                                                onCopyFolderPath = { copyPathToClipboard(it.serverPath) },
                                                showSelectionHighlight = true,
                                            )
                                        }

                                        else -> {
                                            FoldersScreen(
                                                uiState = foldersUiState,
                                                snackbarHostState = foldersSnackbarHost,
                                                onToggleSearch = viewModel::toggleSearch,
                                                onSearchQueryChange = viewModel::updateSearchQuery,
                                                onSortOptionSelect = viewModel::selectSortOption,
                                                onOpenSettings = { selectedDockTab = MainDockTab.SETTINGS },
                                                onOpenFolder = { folder ->
                                                    openWorkspaceDetail(folder.id, FolderDetailTab.UPLOAD)
                                                },
                                                onNewFolderClick = viewModel::openNewFolderSheet,
                                                onRenameFolder = viewModel::renameFolder,
                                                onCopyFolderPath = { copyPathToClipboard(it.serverPath) },
                                                onRetry = viewModel::refreshFolders,
                                                onQuickGalleryUpload = { openActiveWorkspaceForUpload(launchGallery) },
                                                onQuickCameraCapture = { openActiveWorkspaceForUpload(launchCamera) },
                                                showSelectionHighlight = true,
                                            )
                                        }
                                    }

                                    FloatingPillBottomDock(
                                        selectedTab = selectedDockTab,
                                        onSelectTab = { selectedDockTab = it },
                                        onCenterAddClick = viewModel::openNewFolderSheet,
                                        modifier = Modifier.align(Alignment.BottomCenter),
                                    )
                                }

                                VerticalDivider(
                                    thickness = FieldSyncTheme.spacing.borderWidth,
                                    color = FieldSyncTheme.colors.border,
                                )

                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                        .background(MaterialTheme.colorScheme.background),
                                ) {
                                    if (detailUiState.folder != null) {
                                        FolderDetailScreen(
                                            uiState = detailUiState,
                                            snackbarHostState = detailSnackbarHost,
                                            showBackButton = false,
                                            onNavigateBack = {},
                                            onSelectTab = viewModel::selectDetailTab,
                                            onCameraClick = launchCamera,
                                            onGalleryClick = launchGallery,
                                            onStartUpload = { viewModel.startUpload() },
                                            onCancelUpload = viewModel::cancelUpload,
                                            onRetryQueueItem = { item -> viewModel.startUpload(setOf(item.id)) },
                                            onRemoveQueueItem = viewModel::removeQueueItem,
                                            onImageTap = { index ->
                                                viewModel.openViewerImages(detailUiState.displayedServerImages)
                                                navController.navigate(FieldSyncRoutes.viewer(index))
                                            },
                                            onImageLongPress = viewModel::startImageSelection,
                                            onToggleImageSelection = viewModel::toggleImageSelection,
                                            onClearSelection = viewModel::clearImageSelection,
                                            onDeleteSelectedImages = viewModel::deleteSelectedImages,
                                            onRefreshServerImages = { viewModel.refreshServerImages() },
                                            onCopyFolderPath = {
                                                detailUiState.folder?.serverPath?.let(copyPathToClipboard)
                                            },
                                            onDismissUploadBanner = viewModel::dismissUploadBannerError,
                                            onSelectArchiveSubfolder = viewModel::selectArchiveSubfolder,
                                        )
                                    } else {
                                        Box(
                                            modifier = Modifier.fillMaxSize(),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            EmptyState(
                                                icon = Icons.Outlined.FolderOpen,
                                                title = stringResource(R.string.folders_select_prompt_title),
                                                hint = stringResource(R.string.folders_select_prompt_hint),
                                            )
                                        }
                                    }
                                }
                            }
                        } else {
                            when (selectedDockTab) {
                                MainDockTab.HOME -> {
                                    Box(modifier = Modifier.fillMaxSize()) {
                                        HomeDashboardScreen(
                                            uiState = foldersUiState,
                                            archivedOriginalsCount = archivedOriginalsCount,
                                            onSearchQueryChange = viewModel::updateSearchQuery,
                                            onRefresh = viewModel::refreshFolders,
                                            onOpenWorkspacesTab = { selectedDockTab = MainDockTab.WORKSPACES },
                                            onNewFolderClick = viewModel::openNewFolderSheet,
                                            onOpenFolder = { folder ->
                                                openWorkspaceDetail(folder.id, FolderDetailTab.UPLOAD)
                                            },
                                            onRenameFolder = viewModel::renameFolder,
                                            onCopyFolderPath = { copyPathToClipboard(it.serverPath) },
                                            showSelectionHighlight = false,
                                        )
                                        SnackbarHost(
                                            hostState = foldersSnackbarHost,
                                            modifier = Modifier
                                                .align(Alignment.BottomCenter)
                                                .padding(bottom = 84.dp),
                                        )
                                    }
                                }

                                MainDockTab.WORKSPACES -> {
                                    FoldersScreen(
                                        uiState = foldersUiState,
                                        snackbarHostState = foldersSnackbarHost,
                                        onToggleSearch = viewModel::toggleSearch,
                                        onSearchQueryChange = viewModel::updateSearchQuery,
                                        onSortOptionSelect = viewModel::selectSortOption,
                                        onOpenSettings = { selectedDockTab = MainDockTab.SETTINGS },
                                        onOpenFolder = { folder ->
                                            openWorkspaceDetail(folder.id, FolderDetailTab.UPLOAD)
                                        },
                                        onNewFolderClick = viewModel::openNewFolderSheet,
                                        onRenameFolder = viewModel::renameFolder,
                                        onCopyFolderPath = { copyPathToClipboard(it.serverPath) },
                                        onRetry = viewModel::refreshFolders,
                                        onQuickGalleryUpload = { openActiveWorkspaceForUpload(launchGallery) },
                                        onQuickCameraCapture = { openActiveWorkspaceForUpload(launchCamera) },
                                        showSelectionHighlight = false,
                                    )
                                }

                                MainDockTab.PHOTOS -> {
                                    PhotosScreen(
                                        albums = albums,
                                        allJpgImages = allJpgImages,
                                        onOpenAlbum = { folder ->
                                            openWorkspaceDetail(folder.id, FolderDetailTab.ON_SERVER)
                                        },
                                        onOpenImageViewer = { images, index ->
                                            viewModel.openViewerImages(images)
                                            navController.navigate(FieldSyncRoutes.viewer(index))
                                        },
                                    )
                                }

                                MainDockTab.SETTINGS -> {
                                    SettingsScreen(
                                        uiState = settingsUiState,
                                        snackbarHostState = settingsSnackbarHost,
                                        showBackButton = false,
                                        onNavigateBack = { selectedDockTab = MainDockTab.HOME },
                                        onServerHostChange = viewModel::updateServerHost,
                                        onServerPortChange = viewModel::updateServerPort,
                                        onAccessTokenChange = viewModel::updateAccessToken,
                                        onDemoModeChange = viewModel::updateDemoMode,
                                        onTestConnection = viewModel::testConnection,
                                        onCompressImagesChange = viewModel::updateCompressImages,
                                        onCompressionQualityChange = viewModel::updateCompressionQuality,
                                        onWifiOnlyChange = viewModel::updateWifiOnly,
                                        onParallelUploadsChange = viewModel::updateParallelUploads,
                                        onThemePreferenceChange = viewModel::updateThemePreference,
                                    )
                                }
                            }

                            FloatingPillBottomDock(
                                selectedTab = selectedDockTab,
                                onSelectTab = { selectedDockTab = it },
                                onCenterAddClick = viewModel::openNewFolderSheet,
                                modifier = Modifier.align(Alignment.BottomCenter),
                            )
                        }
                    }

                    if (newFolderSheetState.visible) {
                        NewFolderBottomSheet(
                            existingFolderNames = foldersUiState.folders.map { it.name },
                            isCreating = newFolderSheetState.isCreating,
                            serverError = newFolderSheetState.serverError,
                            onDismiss = viewModel::dismissNewFolderSheet,
                            onCreate = { name ->
                                viewModel.createFolder(name) {
                                    if (!isTabletTwoPane) {
                                        navController.navigate(FieldSyncRoutes.DETAIL)
                                    } else {
                                        selectedDockTab = MainDockTab.WORKSPACES
                                    }
                                }
                            },
                        )
                    }
                }
            }

            composable(FieldSyncRoutes.DETAIL) {
                FolderDetailScreen(
                    uiState = detailUiState,
                    snackbarHostState = detailSnackbarHost,
                    showBackButton = true,
                    onNavigateBack = { navController.popBackStack() },
                    onSelectTab = viewModel::selectDetailTab,
                    onCameraClick = launchCamera,
                    onGalleryClick = launchGallery,
                    onStartUpload = { viewModel.startUpload() },
                    onCancelUpload = viewModel::cancelUpload,
                    onRetryQueueItem = { item -> viewModel.startUpload(setOf(item.id)) },
                    onRemoveQueueItem = viewModel::removeQueueItem,
                    onImageTap = { index ->
                        viewModel.openViewerImages(detailUiState.displayedServerImages)
                        navController.navigate(FieldSyncRoutes.viewer(index))
                    },
                    onImageLongPress = viewModel::startImageSelection,
                    onToggleImageSelection = viewModel::toggleImageSelection,
                    onClearSelection = viewModel::clearImageSelection,
                    onDeleteSelectedImages = viewModel::deleteSelectedImages,
                    onRefreshServerImages = { viewModel.refreshServerImages() },
                    onCopyFolderPath = {
                        detailUiState.folder?.serverPath?.let(copyPathToClipboard)
                    },
                    onDismissUploadBanner = viewModel::dismissUploadBannerError,
                    onSelectArchiveSubfolder = viewModel::selectArchiveSubfolder,
                )
            }

            composable(
                route = FieldSyncRoutes.VIEWER,
                arguments = listOf(navArgument("index") { type = NavType.IntType }),
            ) { backStackEntry ->
                val index = backStackEntry.arguments?.getInt("index") ?: 0
                val activeImages = viewerImages.ifEmpty { detailUiState.displayedServerImages }
                ImageViewerScreen(
                    images = activeImages,
                    initialIndex = index,
                    onNavigateBack = { navController.popBackStack() },
                    onCopyServerPath = copyPathToClipboard,
                )
            }

            composable(FieldSyncRoutes.SETTINGS) {
                SettingsScreen(
                    uiState = settingsUiState,
                    snackbarHostState = settingsSnackbarHost,
                    showBackButton = true,
                    onNavigateBack = { navController.popBackStack() },
                    onServerHostChange = viewModel::updateServerHost,
                    onServerPortChange = viewModel::updateServerPort,
                    onAccessTokenChange = viewModel::updateAccessToken,
                    onDemoModeChange = viewModel::updateDemoMode,
                    onTestConnection = viewModel::testConnection,
                    onCompressImagesChange = viewModel::updateCompressImages,
                    onCompressionQualityChange = viewModel::updateCompressionQuality,
                    onWifiOnlyChange = viewModel::updateWifiOnly,
                    onParallelUploadsChange = viewModel::updateParallelUploads,
                    onThemePreferenceChange = viewModel::updateThemePreference,
                )
            }
        }
    }
}
