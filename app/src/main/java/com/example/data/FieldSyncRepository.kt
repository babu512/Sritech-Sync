package com.example.data

import android.content.Context
import android.graphics.Color
import android.net.Uri
import android.os.SystemClock
import com.example.data.local.DemoFolderEntity
import com.example.data.local.DemoImageEntity
import com.example.data.local.FieldSyncDatabase
import com.example.data.local.SettingsRepository
import com.example.data.local.UploadQueueEntity
import com.example.data.media.ImageProcessor
import com.example.data.model.AppSettings
import com.example.data.model.ConnectionStatus
import com.example.data.model.ConnectionTestResult
import com.example.data.model.ServerFolder
import com.example.data.model.ServerImage
import com.example.data.model.UploadQueueItem
import com.example.data.model.UploadStatus
import com.example.data.remote.FieldSyncApiClientFactory
import com.example.data.remote.FolderNameRequestDto
import com.example.data.remote.ProgressRequestBody
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import okhttp3.MultipartBody
import java.io.File
import java.util.Locale
import java.util.UUID
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong

data class ActiveUploadMetrics(
    val isUploading: Boolean = false,
    val completedCount: Int = 0,
    val totalCount: Int = 0,
    val overallProgress: Float = 0f,
    val bytesPerSecond: Long = 0L,
)

class FieldSyncRepository(
    context: Context,
    val settingsRepository: SettingsRepository,
    val imageProcessor: ImageProcessor,
) {
    private val db = FieldSyncDatabase.getInstance(context)
    private val queueDao = db.uploadQueueDao()
    private val demoDao = db.demoServerDao()

    private val _connectionStatus = MutableStateFlow<ConnectionStatus>(ConnectionStatus.Checking)
    val connectionStatus: StateFlow<ConnectionStatus> = _connectionStatus.asStateFlow()

    private val _remoteFolders = MutableStateFlow<List<ServerFolder>>(emptyList())
    private val _remoteImagesByFolder = MutableStateFlow<Map<String, List<ServerImage>>>(emptyMap())
    val remoteImagesByFolder: StateFlow<Map<String, List<ServerImage>>> = _remoteImagesByFolder.asStateFlow()

    suspend fun ensureDemoSeeded() = withContext(Dispatchers.IO) {
        demoDao.deleteLegacyMockImages()
        demoDao.deleteLegacyMockFolders()
    }

    fun observeQueue(folderId: String): Flow<List<UploadQueueItem>> =
        queueDao.observeForFolder(folderId).map { list -> list.map { it.toDomain() } }

    fun observeDemoFolders(): Flow<List<ServerFolder>> =
        demoDao.observeFolders().map { list -> list.map { it.toDomain() } }

    fun observeDemoImages(folderId: String): Flow<List<ServerImage>> =
        demoDao.observeImagesForFolder(folderId).map { list -> list.map { it.toDomain() } }

    fun observeAllDemoImages(): Flow<List<ServerImage>> =
        demoDao.observeAllImages().map { list -> list.map { it.toDomain() } }

    suspend fun currentSettings(): AppSettings = settingsRepository.settingsFlow.first()

    suspend fun checkConnection(settings: AppSettings? = null): ConnectionTestResult =
        withContext(Dispatchers.IO) {
            val activeSettings = settings ?: currentSettings()
            _connectionStatus.value = ConnectionStatus.Checking

            if (activeSettings.useDemoMode) {
                val start = SystemClock.elapsedRealtime()
                delay(120)
                val latency = (SystemClock.elapsedRealtime() - start).coerceAtLeast(8L)
                _connectionStatus.value = ConnectionStatus.Connected(
                    latencyMs = latency,
                    serverVersion = "Local Storage",
                )
                return@withContext ConnectionTestResult(
                    success = true,
                    latencyMs = latency,
                    serverVersion = "Local Storage",
                    message = "Local device storage ready (${latency} ms)",
                )
            }

            val start = SystemClock.elapsedRealtime()
            return@withContext try {
                val api = FieldSyncApiClientFactory.create(
                    baseUrl = activeSettings.baseUrl,
                    accessToken = activeSettings.accessToken,
                )
                val health = api.getHealth()
                val latency = (SystemClock.elapsedRealtime() - start).coerceAtLeast(1L)
                _connectionStatus.value = ConnectionStatus.Connected(
                    latencyMs = latency,
                    serverVersion = health.version,
                )
                ConnectionTestResult(
                    success = true,
                    latencyMs = latency,
                    serverVersion = health.version,
                    message = "Connected • ${latency} ms (v${health.version})",
                )
            } catch (_: Throwable) {
                val msg = "Can't reach the server. Check that the phone and PC are on the same Wi-Fi."
                _connectionStatus.value = ConnectionStatus.Offline(msg)
                ConnectionTestResult(
                    success = false,
                    message = msg,
                )
            }
        }

    suspend fun loadFolders(): Result<List<ServerFolder>> = withContext(Dispatchers.IO) {
        val settings = currentSettings()
        if (settings.useDemoMode) {
            ensureDemoSeeded()
            checkConnection(settings)
            return@withContext Result.success(
                demoDao.getAllFolders().map { it.toDomain() },
            )
        }

        try {
            val start = SystemClock.elapsedRealtime()
            val api = FieldSyncApiClientFactory.create(settings.baseUrl, settings.accessToken)
            val folders = api.getFolders().map {
                ServerFolder(
                    id = it.id,
                    name = it.name,
                    serverPath = it.serverPath.ifBlank { "/UploadedImages/${it.name}" },
                    imageCount = it.imageCount,
                    totalSizeBytes = it.totalSizeBytes,
                    updatedAtMillis = it.updatedAtMillis,
                )
            }
            val latency = (SystemClock.elapsedRealtime() - start).coerceAtLeast(1L)
            _remoteFolders.value = folders
            _connectionStatus.value = ConnectionStatus.Connected(
                latencyMs = latency,
                serverVersion = (_connectionStatus.value as? ConnectionStatus.Connected)?.serverVersion ?: "Remote",
            )
            Result.success(folders)
        } catch (_: Throwable) {
            val message = "Can't reach the server. Check that the phone and PC are on the same Wi-Fi."
            _connectionStatus.value = ConnectionStatus.Offline(message)
            Result.failure(IllegalStateException(message))
        }
    }

    suspend fun createFolder(name: String): Result<ServerFolder> = withContext(Dispatchers.IO) {
        val cleanName = name.trim()
        val settings = currentSettings()
        if (settings.useDemoMode) {
            delay(220)
            val entity = DemoFolderEntity(
                id = "fld-${UUID.randomUUID().toString().take(8)}",
                name = cleanName,
                serverPath = "/UploadedImages/$cleanName",
                imageCount = 0,
                totalSizeBytes = 0L,
                updatedAtMillis = System.currentTimeMillis(),
            )
            demoDao.upsertFolder(entity)
            return@withContext Result.success(entity.toDomain())
        }

        try {
            val api = FieldSyncApiClientFactory.create(settings.baseUrl, settings.accessToken)
            val dto = api.createFolder(FolderNameRequestDto(cleanName))
            val folder = ServerFolder(
                id = dto.id,
                name = dto.name,
                serverPath = dto.serverPath.ifBlank { "/UploadedImages/${dto.name}" },
                imageCount = dto.imageCount,
                totalSizeBytes = dto.totalSizeBytes,
                updatedAtMillis = dto.updatedAtMillis,
            )
            _remoteFolders.value = listOf(folder) + _remoteFolders.value
            Result.success(folder)
        } catch (_: Throwable) {
            Result.failure(
                IllegalStateException(
                    "Could not create the workspace. Check that the phone and PC are on the same Wi-Fi.",
                ),
            )
        }
    }

    suspend fun renameFolder(folderId: String, newName: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            val cleanName = newName.trim()
            val settings = currentSettings()
            if (settings.useDemoMode) {
                val newPath = "/UploadedImages/$cleanName"
                demoDao.renameFolder(
                    id = folderId,
                    newName = cleanName,
                    newPath = newPath,
                    updatedAt = System.currentTimeMillis(),
                )
                demoDao.updateImagePathsForFolder(folderId, "$newPath/")
                renamePendingQueueItemsForFolder(folderId, cleanName)
                return@withContext Result.success(Unit)
            }

            try {
                val api = FieldSyncApiClientFactory.create(settings.baseUrl, settings.accessToken)
                val updated = api.renameFolder(folderId, FolderNameRequestDto(cleanName))
                _remoteFolders.value = _remoteFolders.value.map {
                    if (it.id == folderId) {
                        it.copy(
                            name = updated.name,
                            serverPath = updated.serverPath.ifBlank { "/UploadedImages/${updated.name}" },
                            updatedAtMillis = updated.updatedAtMillis,
                        )
                    } else {
                        it
                    }
                }
                renamePendingQueueItemsForFolder(folderId, updated.name)
                Result.success(Unit)
            } catch (_: Throwable) {
                Result.failure(
                    IllegalStateException(
                        "Could not rename the workspace. Check your server connection and try again.",
                    ),
                )
            }
        }

    suspend fun loadFolderImages(folderId: String): Result<List<ServerImage>> =
        withContext(Dispatchers.IO) {
            val settings = currentSettings()
            if (settings.useDemoMode) {
                ensureDemoSeeded()
                return@withContext Result.success(
                    demoDao.getImagesForFolder(folderId).map { it.toDomain() },
                )
            }

            try {
                val api = FieldSyncApiClientFactory.create(settings.baseUrl, settings.accessToken)
                val images = api.getFolderImages(folderId).map { dto ->
                    ServerImage(
                        id = dto.id,
                        folderId = dto.folderId,
                        fileName = dto.fileName,
                        thumbnailUrl = resolveUrl(settings.baseUrl, dto.thumbnailUrl),
                        fullUrl = resolveUrl(settings.baseUrl, dto.fullUrl),
                        sizeBytes = dto.sizeBytes,
                        widthPx = dto.widthPx,
                        heightPx = dto.heightPx,
                        uploadedAtMillis = dto.uploadedAtMillis,
                        serverPath = dto.serverPath,
                        formatSubfolder = dto.formatSubfolder,
                        sourceFormat = dto.sourceFormat,
                    )
                }
                _remoteImagesByFolder.value = _remoteImagesByFolder.value + (folderId to images)
                Result.success(images)
            } catch (_: Throwable) {
                Result.failure(
                    IllegalStateException(
                        "Can't reach the server. Check that the phone and PC are on the same Wi-Fi.",
                    ),
                )
            }
        }

    suspend fun deleteServerImages(folderId: String, imageIds: Set<String>): Result<Unit> =
        withContext(Dispatchers.IO) {
            if (imageIds.isEmpty()) return@withContext Result.success(Unit)
            val settings = currentSettings()
            if (settings.useDemoMode) {
                demoDao.deleteImagesByIds(imageIds.toList())
                recalculateDemoFolderStats(folderId)
                return@withContext Result.success(Unit)
            }

            try {
                val api = FieldSyncApiClientFactory.create(settings.baseUrl, settings.accessToken)
                imageIds.forEach { id -> api.deleteImage(folderId, id) }
                Result.success(Unit)
            } catch (_: Throwable) {
                Result.failure(
                    IllegalStateException(
                        "Could not remove selected images. Check your connection and try again.",
                    ),
                )
            }
        }

    /**
     * Enqueues images using the destination workspace name and ALWAYS enforces .jpg output.
     * Non-JPG files (e.g., PNG, WEBP, HEIC) record their original format and target format subfolder
     * so the original is safely preserved in /UploadedImages/<Workspace>/<FORMAT>/ before JPG conversion.
     */
    suspend fun enqueueUris(
        folderId: String,
        uris: List<Uri>,
        folderNameHint: String? = null,
    ) = withContext(Dispatchers.IO) {
        if (uris.isEmpty()) return@withContext
        val settings = currentSettings()
        val folderName = folderNameHint?.takeIf { it.isNotBlank() } ?: resolveFolderName(folderId)
        val safeFolderName = sanitizeFilePrefix(folderName)
        val usedNames = collectExistingNames(folderId, settings.useDemoMode)
        var nextIndex = computeStartingSequenceIndex(safeFolderName, usedNames)

        val now = System.currentTimeMillis()
        val entities = uris.mapIndexed { idx, uri ->
            val meta = imageProcessor.inspectUri(uri)
            val detectedFormat = meta.detectedFormat.uppercase(Locale.US)
            var candidateJpg = formatMandatoryJpgName(safeFolderName, nextIndex)
            while (candidateJpg.lowercase(Locale.US) in usedNames) {
                nextIndex++
                candidateJpg = formatMandatoryJpgName(safeFolderName, nextIndex)
            }
            usedNames.add(candidateJpg.lowercase(Locale.US))
            nextIndex++

            val archiveSubfolder = if (!detectedFormat.equals("JPG", ignoreCase = true)) {
                "/UploadedImages/$safeFolderName/$detectedFormat"
            } else {
                null
            }

            UploadQueueEntity(
                folderId = folderId,
                localUri = uri.toString(),
                fileName = candidateJpg,
                sizeBytes = meta.sizeBytes,
                widthPx = meta.widthPx,
                heightPx = meta.heightPx,
                status = UploadStatus.QUEUED.name,
                progress = 0f,
                errorMessage = null,
                createdAtMillis = now + idx,
                originalFormat = detectedFormat,
                archivedSubfolderPath = archiveSubfolder,
            )
        }
        queueDao.insertAll(entities)
    }

    suspend fun enqueueFile(
        folderId: String,
        file: File,
        folderNameHint: String? = null,
    ) = withContext(Dispatchers.IO) {
        val uri = Uri.fromFile(file)
        enqueueUris(folderId, listOf(uri), folderNameHint)
    }

    private suspend fun renamePendingQueueItemsForFolder(folderId: String, newFolderName: String) {
        val settings = currentSettings()
        val safeFolderName = sanitizeFilePrefix(newFolderName)
        val allQueue = queueDao.getForFolder(folderId)
        val pending = allQueue.filter {
            it.status == UploadStatus.QUEUED.name || it.status == UploadStatus.FAILED.name
        }
        if (pending.isEmpty()) return

        val existingFixedNames = mutableSetOf<String>()
        if (settings.useDemoMode) {
            demoDao.getImagesForFolder(folderId)
                .filter { it.formatSubfolder == null }
                .forEach { existingFixedNames.add(it.fileName.lowercase(Locale.US)) }
        } else {
            _remoteImagesByFolder.value[folderId].orEmpty()
                .filter { it.formatSubfolder == null }
                .forEach { existingFixedNames.add(it.fileName.lowercase(Locale.US)) }
        }
        allQueue
            .filter { it.status == UploadStatus.DONE.name || it.status == UploadStatus.UPLOADING.name }
            .forEach { existingFixedNames.add(it.fileName.lowercase(Locale.US)) }

        var nextIndex = computeStartingSequenceIndex(safeFolderName, existingFixedNames)
        pending.forEach { item ->
            var candidateJpg = formatMandatoryJpgName(safeFolderName, nextIndex)
            while (candidateJpg.lowercase(Locale.US) in existingFixedNames) {
                nextIndex++
                candidateJpg = formatMandatoryJpgName(safeFolderName, nextIndex)
            }
            existingFixedNames.add(candidateJpg.lowercase(Locale.US))
            nextIndex++
            val updatedArchive = if (!item.originalFormat.equals("JPG", ignoreCase = true)) {
                "/UploadedImages/$safeFolderName/${item.originalFormat.uppercase(Locale.US)}"
            } else {
                null
            }
            queueDao.updateFileNameAndArchive(item.id, candidateJpg, updatedArchive)
        }
    }

    private suspend fun resolveFolderName(folderId: String): String {
        val demoFolder = demoDao.getFolderById(folderId)
        if (demoFolder != null) return demoFolder.name
        val remoteFolder = _remoteFolders.value.firstOrNull { it.id == folderId }
        if (remoteFolder != null) return remoteFolder.name
        return "Image"
    }

    private suspend fun collectExistingNames(folderId: String, isDemoMode: Boolean): MutableSet<String> {
        val names = mutableSetOf<String>()
        queueDao.getForFolder(folderId).forEach { names.add(it.fileName.lowercase(Locale.US)) }
        if (isDemoMode) {
            demoDao.getImagesForFolder(folderId)
                .filter { it.formatSubfolder == null }
                .forEach { names.add(it.fileName.lowercase(Locale.US)) }
        } else {
            _remoteImagesByFolder.value[folderId].orEmpty()
                .filter { it.formatSubfolder == null }
                .forEach { names.add(it.fileName.lowercase(Locale.US)) }
        }
        return names
    }

    private fun computeStartingSequenceIndex(safeFolderName: String, existingLowerNames: Set<String>): Int {
        val pattern = Regex("^${Regex.escape(safeFolderName.lowercase(Locale.US))}_(\\d+)\\.[^.]+$")
        var maxIdx = 0
        existingLowerNames.forEach { name ->
            val match = pattern.matchEntire(name)
            val parsed = match?.groupValues?.getOrNull(1)?.toIntOrNull()
            if (parsed != null && parsed > maxIdx) {
                maxIdx = parsed
            }
        }
        return maxIdx + 1
    }

    private fun sanitizeFilePrefix(folderName: String): String {
        return folderName.trim()
            .replace(Regex("""[/\\:*?"<>|]"""), "_")
            .ifBlank { "Image" }
    }

    private fun formatMandatoryJpgName(prefix: String, index: Int): String {
        return "${prefix}_${index.toString().padStart(3, '0')}.jpg"
    }

    private fun originalExtensionForFormat(format: String): String {
        return when (format.uppercase(Locale.US)) {
            "JPG", "JPEG" -> "jpg"
            "PNG" -> "png"
            "WEBP" -> "webp"
            "HEIC", "HEIF" -> "heic"
            "BMP" -> "bmp"
            "GIF" -> "gif"
            "TIFF" -> "tiff"
            else -> format.lowercase(Locale.US).ifBlank { "bin" }
        }
    }

    suspend fun removeQueueItem(id: Long) = withContext(Dispatchers.IO) {
        queueDao.deleteById(id)
    }

    suspend fun resetInFlight(folderId: String) = withContext(Dispatchers.IO) {
        queueDao.resetInFlightToQueued(folderId)
    }

    suspend fun uploadItems(
        folderId: String,
        targetItemIds: Set<Long>? = null,
        onMetricsUpdate: (ActiveUploadMetrics) -> Unit,
    ): Result<Int> = withContext(Dispatchers.IO) {
        val settings = currentSettings()
        if (settings.wifiOnly && !settings.useDemoMode && !imageProcessor.isConnectedToWifi()) {
            return@withContext Result.failure(
                IllegalStateException(
                    "Wi-Fi only mode is enabled. Connect to Wi-Fi or turn off Wi-Fi only in Settings.",
                ),
            )
        }

        val allItems = queueDao.getForFolder(folderId).map { it.toDomain() }
        val candidates = allItems.filter { item ->
            val matchesTarget = targetItemIds == null || item.id in targetItemIds
            matchesTarget && (item.status == UploadStatus.QUEUED || item.status == UploadStatus.FAILED)
        }
        if (candidates.isEmpty()) {
            return@withContext Result.success(0)
        }

        val totalCount = candidates.size
        val completedCount = AtomicInteger(0)
        val succeededCount = AtomicInteger(0)
        val totalBytesExpected = candidates.sumOf { it.sizeBytes.coerceAtLeast(1L) }.coerceAtLeast(1L)
        val transferredBytesMap = java.util.concurrent.ConcurrentHashMap<Long, Long>()
        val startedAtMs = SystemClock.elapsedRealtime()
        val lastSpeedBytes = AtomicLong(0L)

        fun emitMetrics() {
            val totalTransferred = transferredBytesMap.values.sum()
            val elapsedSec = ((SystemClock.elapsedRealtime() - startedAtMs) / 1000.0).coerceAtLeast(0.2)
            val speed = (totalTransferred / elapsedSec).toLong().coerceAtLeast(lastSpeedBytes.get() / 2)
            lastSpeedBytes.set(speed)
            val overall = (totalTransferred.toFloat() / totalBytesExpected.toFloat()).coerceIn(0f, 1f)
            onMetricsUpdate(
                ActiveUploadMetrics(
                    isUploading = true,
                    completedCount = completedCount.get(),
                    totalCount = totalCount,
                    overallProgress = overall,
                    bytesPerSecond = speed,
                ),
            )
        }

        emitMetrics()
        val semaphore = Semaphore(settings.parallelUploads.coerceIn(1, 4))

        try {
            coroutineScope {
                candidates.forEach { item ->
                    launch {
                        semaphore.withPermit {
                            val uploaded = uploadSingleItem(
                                folderId = folderId,
                                item = item,
                                settings = settings,
                                onProgress = { progress, bytesSent ->
                                    transferredBytesMap[item.id] = bytesSent
                                    emitMetrics()
                                    launch {
                                        queueDao.updateStatus(
                                            id = item.id,
                                            status = UploadStatus.UPLOADING.name,
                                            progress = progress,
                                            errorMessage = null,
                                        )
                                    }
                                },
                            )
                            completedCount.incrementAndGet()
                            if (uploaded) {
                                succeededCount.incrementAndGet()
                                transferredBytesMap[item.id] = item.sizeBytes
                            }
                            emitMetrics()
                        }
                    }
                }
            }
        } catch (cancel: CancellationException) {
            queueDao.resetInFlightToQueued(folderId)
            onMetricsUpdate(ActiveUploadMetrics(isUploading = false))
            throw cancel
        }

        onMetricsUpdate(ActiveUploadMetrics(isUploading = false))
        Result.success(succeededCount.get())
    }

    private suspend fun uploadSingleItem(
        folderId: String,
        item: UploadQueueItem,
        settings: AppSettings,
        onProgress: (Float, Long) -> Unit,
    ): Boolean {
        queueDao.updateStatus(item.id, UploadStatus.UPLOADING.name, 0.02f, null)

        val folderName = resolveFolderName(folderId)
        val safeFolderName = sanitizeFilePrefix(folderName)
        val isNonJpg = item.requiresConversionToJpg
        val originalFormatUpper = item.originalFormat.uppercase(Locale.US)
        val baseStem = item.fileName.substringBeforeLast('.')
        val originalArchiveFileName = "${baseStem}.${originalExtensionForFormat(originalFormatUpper)}"
        val mandatoryJpgFileName = "${baseStem}.jpg"

        var stagedOriginalFile: File? = null
        var preparedJpgFile: File? = null

        return try {
            // Step 1: If input format is NOT JPG, safely preserve the untouched original in <MainFolder>/<FORMAT>/
            if (isNonJpg) {
                stagedOriginalFile = imageProcessor.stageOriginalFile(
                    uriString = item.localUri,
                    targetName = originalArchiveFileName,
                )
            }

            // Step 2: Mandatory JPG conversion for main workspace directory
            preparedJpgFile = imageProcessor.prepareMandatoryJpgFile(
                uriString = item.localUri,
                targetJpgName = mandatoryJpgFileName,
                originalFormat = originalFormatUpper,
                compress = settings.compressImages,
                quality = settings.compressionQuality,
            )

            if (settings.useDemoMode) {
                val steps = 10
                val fileSize = preparedJpgFile.length().coerceAtLeast(item.sizeBytes)
                for (step in 1..steps) {
                    delay(110)
                    val fraction = step / steps.toFloat()
                    onProgress(fraction, (fileSize * fraction).toLong())
                }

                // Auto-create <FORMAT> subfolder and safely archive original file if non-JPG
                if (isNonJpg && stagedOriginalFile != null && stagedOriginalFile.exists()) {
                    val savedOriginal = imageProcessor.persistDemoUploadedFile(
                        sourceFile = stagedOriginalFile,
                        folderId = folderId,
                        targetName = originalArchiveFileName,
                        formatSubfolder = originalFormatUpper,
                    )
                    demoDao.insertImage(
                        DemoImageEntity(
                            id = "img-orig-${UUID.randomUUID().toString().take(8)}",
                            folderId = folderId,
                            fileName = originalArchiveFileName,
                            localFilePath = savedOriginal.absolutePath,
                            sizeBytes = savedOriginal.length().coerceAtLeast(1024L),
                            widthPx = item.widthPx.takeIf { it > 0 } ?: 4000,
                            heightPx = item.heightPx.takeIf { it > 0 } ?: 3000,
                            uploadedAtMillis = System.currentTimeMillis(),
                            serverPath = "/UploadedImages/$safeFolderName/$originalFormatUpper/$originalArchiveFileName",
                            formatSubfolder = originalFormatUpper,
                            sourceFormat = originalFormatUpper,
                        ),
                    )
                }

                // Save mandatory converted JPG into main workspace folder
                val savedJpg = imageProcessor.persistDemoUploadedFile(
                    sourceFile = preparedJpgFile,
                    folderId = folderId,
                    targetName = mandatoryJpgFileName,
                    formatSubfolder = null,
                )
                demoDao.insertImage(
                    DemoImageEntity(
                        id = "img-${UUID.randomUUID().toString().take(8)}",
                        folderId = folderId,
                        fileName = mandatoryJpgFileName,
                        localFilePath = savedJpg.absolutePath,
                        sizeBytes = savedJpg.length().coerceAtLeast(1024L),
                        widthPx = item.widthPx.takeIf { it > 0 } ?: 4000,
                        heightPx = item.heightPx.takeIf { it > 0 } ?: 3000,
                        uploadedAtMillis = System.currentTimeMillis(),
                        serverPath = "/UploadedImages/$safeFolderName/$mandatoryJpgFileName",
                        formatSubfolder = null,
                        sourceFormat = originalFormatUpper,
                    ),
                )
                recalculateDemoFolderStats(folderId)
            } else {
                val api = FieldSyncApiClientFactory.create(settings.baseUrl, settings.accessToken)

                // Archive untouched original to auto-created format subfolder on server (with safe local backup)
                if (isNonJpg && stagedOriginalFile != null && stagedOriginalFile.exists()) {
                    // Always keep a safe local failsafe copy inside app storage under <folderId>/<FORMAT>/
                    runCatching {
                        imageProcessor.persistDemoUploadedFile(
                            sourceFile = stagedOriginalFile,
                            folderId = folderId,
                            targetName = originalArchiveFileName,
                            formatSubfolder = originalFormatUpper,
                        )
                    }
                    // Create subfolder on server (ignore if already exists) and upload original safely
                    runCatching {
                        api.createSubfolder(folderId, FolderNameRequestDto(originalFormatUpper))
                    }
                    runCatching {
                        val origBody = ProgressRequestBody(
                            file = stagedOriginalFile,
                            mediaType = "image/${originalExtensionForFormat(originalFormatUpper)}",
                            onProgress = { _, _ -> },
                        )
                        val origPart = MultipartBody.Part.createFormData(
                            "file",
                            originalArchiveFileName,
                            origBody,
                        )
                        api.uploadOriginalToSubfolder(folderId, originalFormatUpper, origPart)
                    }
                }

                // Upload mandatory JPG to main workspace folder
                val jpgBody = ProgressRequestBody(
                    file = preparedJpgFile,
                    mediaType = "image/jpeg",
                ) { written, total ->
                    val fraction = (written.toFloat() / total.toFloat()).coerceIn(0f, 1f)
                    onProgress(fraction, written)
                }
                val jpgPart = MultipartBody.Part.createFormData("file", mandatoryJpgFileName, jpgBody)
                api.uploadImage(folderId, jpgPart)
            }

            queueDao.updateStatus(item.id, UploadStatus.DONE.name, 1f, null)
            true
        } catch (cancel: CancellationException) {
            throw cancel
        } catch (_: Throwable) {
            queueDao.updateStatus(
                id = item.id,
                status = UploadStatus.FAILED.name,
                progress = 0f,
                errorMessage = "Upload interrupted. Check your connection and tap Retry.",
            )
            false
        } finally {
            stagedOriginalFile?.delete()
            preparedJpgFile?.delete()
        }
    }

    private suspend fun recalculateDemoFolderStats(folderId: String) {
        val folder = demoDao.getFolderById(folderId) ?: return
        val mainJpgImages = demoDao.getImagesForFolder(folderId).filter { it.formatSubfolder == null }
        demoDao.upsertFolder(
            folder.copy(
                imageCount = mainJpgImages.size,
                totalSizeBytes = mainJpgImages.sumOf { it.sizeBytes },
                updatedAtMillis = System.currentTimeMillis(),
            ),
        )
    }

    private fun resolveUrl(baseUrl: String, pathOrUrl: String): String {
        if (pathOrUrl.startsWith("http://") || pathOrUrl.startsWith("https://")) {
            return pathOrUrl
        }
        return baseUrl.trimEnd('/') + "/" + pathOrUrl.trimStart('/')
    }
}
