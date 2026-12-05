package com.example.data.model

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class ServerFolder(
    val id: String,
    val name: String,
    val serverPath: String,
    val imageCount: Int,
    val totalSizeBytes: Long,
    val updatedAtMillis: Long,
)

data class ServerImage(
    val id: String,
    val folderId: String,
    val fileName: String,
    val thumbnailUrl: String,
    val fullUrl: String,
    val sizeBytes: Long,
    val widthPx: Int,
    val heightPx: Int,
    val uploadedAtMillis: Long,
    val serverPath: String,
    val formatSubfolder: String? = null,
    val sourceFormat: String = "JPG",
)

data class FormatSubfolderSummary(
    val formatName: String,
    val folderPath: String,
    val fileCount: Int,
    val totalSizeBytes: Long,
    val files: List<ServerImage>,
)

enum class UploadStatus {
    QUEUED,
    UPLOADING,
    DONE,
    FAILED,
}

data class UploadQueueItem(
    val id: Long = 0L,
    val folderId: String,
    val localUri: String,
    val fileName: String,
    val sizeBytes: Long,
    val widthPx: Int,
    val heightPx: Int,
    val status: UploadStatus = UploadStatus.QUEUED,
    val progress: Float = 0f,
    val errorMessage: String? = null,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val originalFormat: String = "JPG",
    val archivedSubfolderPath: String? = null,
) {
    val requiresConversionToJpg: Boolean
        get() = !originalFormat.equals("JPG", ignoreCase = true)
}

enum class ThemePreference {
    SYSTEM,
    LIGHT,
    DARK,
}

enum class FolderSortOption {
    NAME,
    DATE,
    IMAGE_COUNT,
}

data class AppSettings(
    val serverHost: String = "192.168.1.50",
    val serverPort: Int = 8080,
    val accessToken: String = "",
    val useDemoMode: Boolean = true,
    val compressImages: Boolean = true,
    val compressionQuality: Int = 85,
    val wifiOnly: Boolean = false,
    val parallelUploads: Int = 2,
    val themePreference: ThemePreference = ThemePreference.LIGHT,
) {
    val baseUrl: String
        get() {
            val cleanHost = serverHost.trim().removePrefix("http://").removePrefix("https://").trimEnd('/')
            val effectiveHost = cleanHost.ifEmpty { "192.168.1.50" }
            val effectivePort = serverPort.coerceIn(1, 65535)
            return "http://$effectiveHost:$effectivePort/"
        }
}

sealed interface ConnectionStatus {
    data class Connected(
        val latencyMs: Long,
        val serverVersion: String,
    ) : ConnectionStatus

    data object Checking : ConnectionStatus

    data class Offline(
        val reason: String,
    ) : ConnectionStatus
}

data class ConnectionTestResult(
    val success: Boolean,
    val latencyMs: Long? = null,
    val serverVersion: String? = null,
    val message: String,
)

enum class FolderValidationError {
    EMPTY,
    INVALID_CHARACTERS,
    DUPLICATE,
    TOO_LONG,
}

object FieldSyncFormatters {
    private val INVALID_CHARS_REGEX = Regex("""[/\\:*?"<>|]""")

    fun formatBytes(bytes: Long): String {
        if (bytes < 1024L) return "$bytes B"
        val kb = bytes / 1024.0
        if (kb < 1024.0) return String.format(Locale.US, "%.0f KB", kb)
        val mb = kb / 1024.0
        if (mb < 1024.0) {
            return if (mb >= 100.0) {
                String.format(Locale.US, "%.0f MB", mb)
            } else {
                String.format(Locale.US, "%.1f MB", mb)
            }
        }
        val gb = mb / 1024.0
        return String.format(Locale.US, "%.2f GB", gb)
    }

    fun formatSpeed(bytesPerSecond: Long): String {
        if (bytesPerSecond <= 0L) return "0.0 MB/s"
        val mbPerSec = bytesPerSecond / (1024.0 * 1024.0)
        return if (mbPerSec >= 0.1) {
            String.format(Locale.US, "%.1f MB/s", mbPerSec)
        } else {
            val kbPerSec = bytesPerSecond / 1024.0
            String.format(Locale.US, "%.0f KB/s", kbPerSec)
        }
    }

    fun formatResolution(widthPx: Int, heightPx: Int): String {
        return if (widthPx > 0 && heightPx > 0) {
            "${widthPx}×${heightPx}"
        } else {
            "Original"
        }
    }

    fun formatUpdatedTimestamp(millis: Long): String {
        if (millis <= 0L) return "Never"
        val formatter = SimpleDateFormat("dd MMM, HH:mm", Locale.US)
        return formatter.format(Date(millis))
    }

    fun formatCompactTime(millis: Long): String {
        if (millis <= 0L) return "—"
        val formatter = SimpleDateFormat("HH:mm", Locale.US)
        return formatter.format(Date(millis))
    }

    fun todayDateChip(nowMillis: Long = System.currentTimeMillis()): String {
        val formatter = SimpleDateFormat("dd-MM-yyyy", Locale.US)
        return formatter.format(Date(nowMillis))
    }

    fun validateFolderName(
        rawName: String,
        existingNames: Collection<String>,
        ignoreCurrentName: String? = null,
    ): FolderValidationError? {
        val trimmed = rawName.trim()
        if (trimmed.isEmpty()) return FolderValidationError.EMPTY
        if (trimmed.length > 50) return FolderValidationError.TOO_LONG
        if (INVALID_CHARS_REGEX.containsMatchIn(trimmed)) {
            return FolderValidationError.INVALID_CHARACTERS
        }
        val duplicate = existingNames.any { existing ->
            existing.equals(trimmed, ignoreCase = true) &&
                (ignoreCurrentName == null || !existing.equals(ignoreCurrentName, ignoreCase = true))
        }
        if (duplicate) return FolderValidationError.DUPLICATE
        return null
    }
}
