package com.example.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.data.ActiveUploadMetrics
import com.example.data.FieldSyncRepository
import com.example.data.local.SettingsRepository
import com.example.data.media.ImageProcessor
import com.example.data.model.AppSettings
import com.example.data.model.ConnectionStatus
import com.example.data.model.ConnectionTestResult
import com.example.data.model.FolderSortOption
import com.example.data.model.ServerFolder
import com.example.data.model.ServerImage
import com.example.data.model.ThemePreference
import com.example.data.model.UploadQueueItem
import com.example.ui.screens.FolderDetailTab
import com.example.ui.screens.FolderDetailUiState
import com.example.ui.screens.FoldersUiState
import com.example.ui.screens.SettingsUiState
import com.example.ui.screens.WorkspaceAlbumCardModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File

data class NewFolderSheetState(
    val visible: Boolean = false,
    val isCreating: Boolean = false,
    val serverError: String? = null,
)

sealed interface DetailSnackbarEvent {
    data class UploadCompleted(val count: Int) : DetailSnackbarEvent
    data class Message(val text: String) : DetailSnackbarEvent
}

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class FieldSyncViewModel(
    private val repository: FieldSyncRepository,
) : ViewModel() {

    val settings: StateFlow<AppSettings> = repository.settingsRepository.settingsFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = AppSettings(),
        )

    private val _isFoldersLoading = MutableStateFlow(true)
    private val _foldersError = MutableStateFlow<String?>(null)
    private val _remoteFolders = MutableStateFlow<List<ServerFolder>>(emptyList())
    private val _searchQuery = MutableStateFlow("")
    private val _isSearchActive = MutableStateFlow(false)
    private val _sortOption = MutableStateFlow(FolderSortOption.DATE)
    private val _selectedFolderId = MutableStateFlow<String?>(null)

    private val _newFolderSheet = MutableStateFlow(NewFolderSheetState())
    val newFolderSheet: StateFlow<NewFolderSheetState> = _newFolderSheet.asStateFlow()

    private val _selectedTab = MutableStateFlow(FolderDetailTab.UPLOAD)
    private val _activeArchiveSubfolder = MutableStateFlow<String?>(null)
    private val _isServerImagesLoading = MutableStateFlow(false)
    private val _serverImagesError = MutableStateFlow<String?>(null)
    private val _remoteImages = MutableStateFlow<List<ServerImage>>(emptyList())
    private val _uploadBannerError = MutableStateFlow<String?>(null)
    private val _uploadMetrics = MutableStateFlow(ActiveUploadMetrics())
    private val _selectedImageIds = MutableStateFlow<Set<String>>(emptySet())

    private val _isTestingConnection = MutableStateFlow(false)
    private val _connectionTestResult = MutableStateFlow<ConnectionTestResult?>(null)

    private val _foldersSnackbar = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val foldersSnackbar: SharedFlow<String> = _foldersSnackbar.asSharedFlow()

    private val _detailSnackbar = MutableSharedFlow<DetailSnackbarEvent>(extraBufferCapacity = 4)
    val detailSnackbar: SharedFlow<DetailSnackbarEvent> = _detailSnackbar.asSharedFlow()

    private val _settingsSnackbar = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val settingsSnackbar: SharedFlow<String> = _settingsSnackbar.asSharedFlow()

    private val _viewerImages = MutableStateFlow<List<ServerImage>>(emptyList())
    val viewerImages: StateFlow<List<ServerImage>> = _viewerImages.asStateFlow()

    private var uploadJob: Job? = null
    private var settingsSaveDebounceJob: Job? = null
    private var lastDemoMode: Boolean? = null

    private val activeFoldersFlow = combine(
        settings,
        repository.observeDemoFolders(),
        _remoteFolders,
    ) { currentSettings, demoFolders, remoteFolders ->
        if (currentSettings.useDemoMode) demoFolders else remoteFolders
    }

    private val allServerImagesFlow = combine(
        settings,
        repository.observeAllDemoImages(),
        repository.remoteImagesByFolder,
    ) { currentSettings, demoImages, remoteMap ->
        if (currentSettings.useDemoMode) {
            demoImages
        } else {
            remoteMap.values.flatten().sortedByDescending { it.uploadedAtMillis }
        }
    }

    val allJpgImages: StateFlow<List<ServerImage>> = allServerImagesFlow
        .map { list -> list.filter { it.formatSubfolder == null } }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList(),
        )

    val archivedOriginalsCount: StateFlow<Int> = allServerImagesFlow
        .map { list -> list.count { it.formatSubfolder != null } }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = 0,
        )

    val albums: StateFlow<List<WorkspaceAlbumCardModel>> = combine(
        activeFoldersFlow,
        allJpgImages,
    ) { folders, jpgImages ->
        val coversByFolder = jpgImages
            .groupBy { it.folderId }
            .mapValues { (_, imgs) -> imgs.firstOrNull()?.thumbnailUrl }
        folders.map { folder ->
            WorkspaceAlbumCardModel(
                folder = folder,
                coverImageUrl = coversByFolder[folder.id],
            )
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList(),
    )

    val foldersUiState: StateFlow<FoldersUiState> = combine(
        _isFoldersLoading,
        activeFoldersFlow,
        _foldersError,
        _searchQuery,
        _isSearchActive,
        _sortOption,
        settings,
        repository.connectionStatus,
        _selectedFolderId,
    ) { values ->
        val loading = values[0] as Boolean
        @Suppress("UNCHECKED_CAST")
        val folders = values[1] as List<ServerFolder>
        val error = values[2] as String?
        val query = values[3] as String
        val searchActive = values[4] as Boolean
        val sort = values[5] as FolderSortOption
        val appSettings = values[6] as AppSettings
        val conn = values[7] as ConnectionStatus
        val selectedId = values[8] as String?

        val filtered = folders
            .filter { folder ->
                query.isBlank() || folder.name.contains(query.trim(), ignoreCase = true)
            }
            .let { list ->
                when (sort) {
                    FolderSortOption.NAME -> list.sortedBy { it.name.lowercase() }
                    FolderSortOption.DATE -> list.sortedByDescending { it.updatedAtMillis }
                    FolderSortOption.IMAGE_COUNT -> list.sortedByDescending { it.imageCount }
                }
            }

        FoldersUiState(
            isLoading = loading,
            folders = folders,
            filteredFolders = filtered,
            errorMessage = error,
            searchQuery = query,
            isSearchActive = searchActive,
            sortOption = sort,
            serverHost = appSettings.serverHost,
            isDemoMode = appSettings.useDemoMode,
            connectionStatus = conn,
            selectedFolderId = selectedId,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = FoldersUiState(),
    )

    private val activeQueueFlow = _selectedFolderId.flatMapLatest { folderId ->
        if (folderId == null) flowOf(emptyList()) else repository.observeQueue(folderId)
    }

    private val activeServerImagesFlow = combine(
        _selectedFolderId,
        settings,
    ) { folderId, currentSettings ->
        folderId to currentSettings.useDemoMode
    }.flatMapLatest { (folderId, isDemo) ->
        when {
            folderId == null -> flowOf(emptyList())
            isDemo -> repository.observeDemoImages(folderId)
            else -> _remoteImages
        }
    }

    val detailUiState: StateFlow<FolderDetailUiState> = combine(
        _selectedFolderId,
        activeFoldersFlow,
        _selectedTab,
        activeQueueFlow,
        activeServerImagesFlow,
        _activeArchiveSubfolder,
        _isServerImagesLoading,
        _serverImagesError,
        _uploadBannerError,
        _uploadMetrics,
        _selectedImageIds,
    ) { values ->
        val folderId = values[0] as String?
        @Suppress("UNCHECKED_CAST")
        val folders = values[1] as List<ServerFolder>
        val tab = values[2] as FolderDetailTab
        @Suppress("UNCHECKED_CAST")
        val queue = values[3] as List<UploadQueueItem>
        @Suppress("UNCHECKED_CAST")
        val serverImgs = values[4] as List<ServerImage>
        val archiveSubfolder = values[5] as String?
        val serverLoading = values[6] as Boolean
        val serverErr = values[7] as String?
        val uploadErr = values[8] as String?
        val metrics = values[9] as ActiveUploadMetrics
        @Suppress("UNCHECKED_CAST")
        val selectedImgIds = values[10] as Set<String>

        FolderDetailUiState(
            folder = folders.firstOrNull { it.id == folderId },
            selectedTab = tab,
            queueItems = queue,
            serverImages = serverImgs,
            activeArchiveSubfolder = archiveSubfolder,
            isServerLoading = serverLoading,
            serverError = serverErr,
            uploadBannerError = uploadErr,
            uploadMetrics = metrics,
            selectedImageIds = selectedImgIds,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = FolderDetailUiState(),
    )

    val settingsUiState: StateFlow<SettingsUiState> = combine(
        settings,
        _isTestingConnection,
        _connectionTestResult,
        repository.connectionStatus,
    ) { appSettings, testing, testResult, connStatus ->
        val serverVer = when (connStatus) {
            is ConnectionStatus.Connected -> connStatus.serverVersion
            else -> testResult?.serverVersion ?: "—"
        }
        SettingsUiState(
            settings = appSettings,
            isTestingConnection = testing,
            testResult = testResult,
            appVersion = BuildConfig.VERSION_NAME,
            serverVersion = serverVer,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = SettingsUiState(appVersion = BuildConfig.VERSION_NAME),
    )

    init {
        viewModelScope.launch {
            settings.collect { current ->
                if (lastDemoMode == null || lastDemoMode != current.useDemoMode) {
                    lastDemoMode = current.useDemoMode
                    refreshFolders()
                }
            }
        }
    }

    fun refreshFolders() {
        viewModelScope.launch {
            _isFoldersLoading.value = true
            _foldersError.value = null
            val result = repository.loadFolders()
            result.onSuccess { loaded ->
                _remoteFolders.value = loaded
                _foldersError.value = null
                if (_selectedFolderId.value == null && loaded.isNotEmpty()) {
                    _selectedFolderId.value = loaded.first().id
                }
            }.onFailure { err ->
                _remoteFolders.value = emptyList()
                _foldersError.value = err.message
                    ?: "Can't reach the server. Check that the phone and PC are on the same Wi-Fi."
            }
            _isFoldersLoading.value = false
        }
    }

    fun toggleSearch() {
        val next = !_isSearchActive.value
        _isSearchActive.value = next
        if (!next) _searchQuery.value = ""
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun selectSortOption(option: FolderSortOption) {
        _sortOption.value = option
    }

    fun openNewFolderSheet() {
        _newFolderSheet.value = NewFolderSheetState(visible = true)
    }

    fun dismissNewFolderSheet() {
        _newFolderSheet.value = NewFolderSheetState(visible = false)
    }

    fun createFolder(name: String, onCreated: (ServerFolder) -> Unit) {
        viewModelScope.launch {
            _newFolderSheet.update { it.copy(isCreating = true, serverError = null) }
            val result = repository.createFolder(name)
            result.onSuccess { folder ->
                _newFolderSheet.value = NewFolderSheetState(visible = false)
                if (!settings.value.useDemoMode) {
                    _remoteFolders.update { listOf(folder) + it }
                }
                selectFolder(folder.id)
                onCreated(folder)
            }.onFailure { err ->
                _newFolderSheet.update {
                    it.copy(
                        isCreating = false,
                        serverError = err.message
                            ?: "Could not create the folder. Verify the server connection and try again.",
                    )
                }
            }
        }
    }

    fun renameFolder(folder: ServerFolder, newName: String) {
        viewModelScope.launch {
            val result = repository.renameFolder(folder.id, newName)
            result.onSuccess {
                if (!settings.value.useDemoMode) {
                    refreshFolders()
                }
                _foldersSnackbar.tryEmit("Renamed to $newName")
            }.onFailure { err ->
                _foldersSnackbar.tryEmit(
                    err.message ?: "Could not rename the folder. Try again.",
                )
            }
        }
    }

    fun selectFolder(folderId: String) {
        if (_selectedFolderId.value != folderId) {
            _selectedFolderId.value = folderId
            _selectedImageIds.value = emptySet()
            _activeArchiveSubfolder.value = null
            _uploadBannerError.value = null
            _selectedTab.value = FolderDetailTab.UPLOAD
        }
        refreshServerImages(folderId)
    }

    fun selectArchiveSubfolder(formatName: String?) {
        _activeArchiveSubfolder.value = formatName
        _selectedImageIds.value = emptySet()
    }

    fun openViewerImages(images: List<ServerImage>) {
        _viewerImages.value = images
    }

    fun selectDetailTab(tab: FolderDetailTab) {
        _selectedTab.value = tab
        if (tab == FolderDetailTab.ON_SERVER) {
            _selectedFolderId.value?.let { refreshServerImages(it) }
        } else {
            _selectedImageIds.value = emptySet()
            _activeArchiveSubfolder.value = null
        }
    }

    fun refreshServerImages(folderId: String? = _selectedFolderId.value) {
        val targetId = folderId ?: return
        viewModelScope.launch {
            _isServerImagesLoading.value = true
            _serverImagesError.value = null
            val result = repository.loadFolderImages(targetId)
            result.onSuccess { images ->
                _remoteImages.value = images
                _serverImagesError.value = null
            }.onFailure { err ->
                _serverImagesError.value = err.message
                    ?: "Can't reach the server. Check that the phone and PC are on the same Wi-Fi."
            }
            _isServerImagesLoading.value = false
        }
    }

    fun createCameraCaptureUri(): Pair<Uri, File> = repository.imageProcessor.createCameraCaptureUri()

    fun enqueueGalleryUris(uris: List<Uri>) {
        val folderId = _selectedFolderId.value ?: return
        val folderName = detailUiState.value.folder?.name
        viewModelScope.launch {
            repository.enqueueUris(folderId, uris, folderNameHint = folderName)
            _uploadBannerError.value = null
        }
    }

    fun enqueueCapturedFile(file: File) {
        val folderId = _selectedFolderId.value ?: return
        if (!file.exists() || file.length() == 0L) return
        val folderName = detailUiState.value.folder?.name
        viewModelScope.launch {
            repository.enqueueFile(folderId, file, folderNameHint = folderName)
            _uploadBannerError.value = null
        }
    }

    fun showUploadBannerError(message: String) {
        _uploadBannerError.value = message
    }

    fun dismissUploadBannerError() {
        _uploadBannerError.value = null
    }

    fun removeQueueItem(item: UploadQueueItem) {
        viewModelScope.launch {
            repository.removeQueueItem(item.id)
        }
    }

    fun startUpload(targetIds: Set<Long>? = null) {
        val folderId = _selectedFolderId.value ?: return
        if (uploadJob?.isActive == true) return
        _uploadBannerError.value = null

        uploadJob = viewModelScope.launch {
            try {
                val result = repository.uploadItems(
                    folderId = folderId,
                    targetItemIds = targetIds,
                    onMetricsUpdate = { metrics -> _uploadMetrics.value = metrics },
                )
                result.onSuccess { uploadedCount ->
                    if (uploadedCount > 0) {
                        _detailSnackbar.tryEmit(DetailSnackbarEvent.UploadCompleted(uploadedCount))
                        refreshServerImages(folderId)
                        if (!settings.value.useDemoMode) {
                            refreshFolders()
                        }
                    }
                }.onFailure { err ->
                    _uploadBannerError.value = err.message
                        ?: "Upload interrupted. Check your network connection and tap Retry."
                }
            } catch (_: CancellationException) {
                _uploadMetrics.value = ActiveUploadMetrics(isUploading = false)
            }
        }
    }

    fun cancelUpload() {
        uploadJob?.cancel()
        uploadJob = null
        _uploadMetrics.value = ActiveUploadMetrics(isUploading = false)
        val folderId = _selectedFolderId.value ?: return
        viewModelScope.launch {
            repository.resetInFlight(folderId)
        }
    }

    fun startImageSelection(imageId: String) {
        _selectedImageIds.update { it + imageId }
    }

    fun toggleImageSelection(imageId: String) {
        _selectedImageIds.update { current ->
            if (imageId in current) current - imageId else current + imageId
        }
    }

    fun clearImageSelection() {
        _selectedImageIds.value = emptySet()
    }

    fun deleteSelectedImages() {
        val folderId = _selectedFolderId.value ?: return
        val ids = _selectedImageIds.value
        if (ids.isEmpty()) return
        viewModelScope.launch {
            val result = repository.deleteServerImages(folderId, ids)
            result.onSuccess {
                _selectedImageIds.value = emptySet()
                refreshServerImages(folderId)
                _detailSnackbar.tryEmit(
                    DetailSnackbarEvent.Message(
                        if (ids.size == 1) "1 image removed" else "${ids.size} images removed",
                    ),
                )
            }.onFailure { err ->
                _detailSnackbar.tryEmit(
                    DetailSnackbarEvent.Message(err.message ?: "Could not remove selected images."),
                )
            }
        }
    }

    // Settings updates (auto-save + "Saved" snackbar)
    fun updateServerHost(host: String) {
        scheduleDebouncedSettingSave {
            repository.settingsRepository.updateServerHost(host)
        }
    }

    fun updateServerPort(portString: String) {
        val port = portString.toIntOrNull() ?: return
        if (port !in 1..65535) return
        scheduleDebouncedSettingSave {
            repository.settingsRepository.updateServerPort(port)
        }
    }

    fun updateAccessToken(token: String) {
        scheduleDebouncedSettingSave {
            repository.settingsRepository.updateAccessToken(token)
        }
    }

    fun updateDemoMode(enabled: Boolean) {
        viewModelScope.launch {
            repository.settingsRepository.updateUseDemoMode(enabled)
            _connectionTestResult.value = null
            emitSaved()
        }
    }

    fun updateCompressImages(enabled: Boolean) {
        viewModelScope.launch {
            repository.settingsRepository.updateCompressImages(enabled)
            emitSaved()
        }
    }

    fun updateCompressionQuality(quality: Int) {
        scheduleDebouncedSettingSave {
            repository.settingsRepository.updateCompressionQuality(quality)
        }
    }

    fun updateWifiOnly(enabled: Boolean) {
        viewModelScope.launch {
            repository.settingsRepository.updateWifiOnly(enabled)
            emitSaved()
        }
    }

    fun updateParallelUploads(count: Int) {
        viewModelScope.launch {
            repository.settingsRepository.updateParallelUploads(count)
            emitSaved()
        }
    }

    fun updateThemePreference(theme: ThemePreference) {
        viewModelScope.launch {
            repository.settingsRepository.updateThemePreference(theme)
            emitSaved()
        }
    }

    fun testConnection() {
        viewModelScope.launch {
            _isTestingConnection.value = true
            val result = repository.checkConnection(settings.value)
            _connectionTestResult.value = result
            _isTestingConnection.value = false
        }
    }

    fun notifyPathCopied() {
        _foldersSnackbar.tryEmit("Server path copied")
        _detailSnackbar.tryEmit(DetailSnackbarEvent.Message("Server path copied"))
    }

    private fun scheduleDebouncedSettingSave(block: suspend () -> Unit) {
        settingsSaveDebounceJob?.cancel()
        settingsSaveDebounceJob = viewModelScope.launch {
            delay(400L)
            block()
            emitSaved()
        }
    }

    private fun emitSaved() {
        _settingsSnackbar.tryEmit("Saved")
    }

    class Factory(private val application: Application) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            val settingsRepo = SettingsRepository(application)
            val processor = ImageProcessor(application)
            val repository = FieldSyncRepository(application, settingsRepo, processor)
            return FieldSyncViewModel(repository) as T
        }
    }
}
