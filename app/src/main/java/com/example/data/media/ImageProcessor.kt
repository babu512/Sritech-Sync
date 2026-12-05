package com.example.data.media

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.provider.OpenableColumns
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.max

data class MediaMetadata(
    val fileName: String,
    val sizeBytes: Long,
    val widthPx: Int,
    val heightPx: Int,
    val detectedFormat: String,
)

class ImageProcessor(private val context: Context) {

    fun createCameraCaptureUri(): Pair<Uri, File> {
        val dir = File(context.cacheDir, "captures").apply { mkdirs() }
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val file = File(dir, "IMG_${stamp}.jpg")
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file,
        )
        return uri to file
    }

    fun isConnectedToWifi(): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return false
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)
    }

    suspend fun inspectUri(uri: Uri): MediaMetadata = withContext(Dispatchers.IO) {
        var displayName = "IMG_${System.currentTimeMillis()}.jpg"
        var sizeBytes = 0L

        if (uri.scheme == "file") {
            val file = File(uri.path ?: "")
            if (file.exists()) {
                displayName = file.name
                sizeBytes = file.length()
            }
        } else {
            context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (nameIdx >= 0) {
                        cursor.getString(nameIdx)?.takeIf { it.isNotBlank() }?.let { displayName = it }
                    }
                    if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) {
                        sizeBytes = cursor.getLong(sizeIdx)
                    }
                }
            }
        }

        val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        runCatching {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, options)
            }
        }

        if (sizeBytes <= 0L) {
            runCatching {
                context.contentResolver.openAssetFileDescriptor(uri, "r")?.use { afd ->
                    if (afd.length > 0L) sizeBytes = afd.length
                }
            }
        }

        val resolvedMime = options.outMimeType
            ?: runCatching { context.contentResolver.getType(uri) }.getOrNull()
        val format = normalizeImageFormat(resolvedMime, displayName)

        MediaMetadata(
            fileName = displayName,
            sizeBytes = sizeBytes.coerceAtLeast(1024L),
            widthPx = options.outWidth.coerceAtLeast(0),
            heightPx = options.outHeight.coerceAtLeast(0),
            detectedFormat = format,
        )
    }

    fun normalizeImageFormat(mimeType: String?, fileName: String): String {
        val mime = mimeType?.lowercase(Locale.US).orEmpty()
        when {
            mime.contains("jpeg") || mime.contains("jpg") -> return "JPG"
            mime.contains("png") -> return "PNG"
            mime.contains("webp") -> return "WEBP"
            mime.contains("heic") || mime.contains("heif") -> return "HEIC"
            mime.contains("bmp") -> return "BMP"
            mime.contains("gif") -> return "GIF"
            mime.contains("tiff") -> return "TIFF"
        }

        val ext = fileName.substringAfterLast('.', "").uppercase(Locale.US)
        return when (ext) {
            "JPG", "JPEG" -> "JPG"
            "PNG" -> "PNG"
            "WEBP" -> "WEBP"
            "HEIC", "HEIF" -> "HEIC"
            "BMP" -> "BMP"
            "GIF" -> "GIF"
            "TIFF", "TIF" -> "TIFF"
            "" -> "JPG"
            else -> ext.take(8)
        }
    }

    suspend fun stageOriginalFile(
        uriString: String,
        targetName: String,
    ): File = withContext(Dispatchers.IO) {
        val dir = File(context.cacheDir, "original_staging").apply { mkdirs() }
        val safeName = targetName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
        val destFile = File(dir, "${System.currentTimeMillis()}_$safeName")
        openStreamForUriOrPath(uriString)?.use { input ->
            FileOutputStream(destFile).use { output ->
                input.copyTo(output)
            }
        }
        destFile
    }

    /**
     * Mandatory JPG output converter:
     * - If the source is already JPG and compression is off, copies the JPG cleanly.
     * - For ANY non-JPG format (PNG, WEBP, HEIC, BMP, GIF, etc.) or when compression is enabled,
     *   decodes the image, composites alpha transparency over solid white, and encodes strictly as JPEG.
     */
    suspend fun prepareMandatoryJpgFile(
        uriString: String,
        targetJpgName: String,
        originalFormat: String,
        compress: Boolean,
        quality: Int,
    ): File = withContext(Dispatchers.IO) {
        val uploadDir = File(context.cacheDir, "upload_staging").apply { mkdirs() }
        val safeName = targetJpgName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
        val destFile = File(uploadDir, "${System.currentTimeMillis()}_$safeName")
        val isAlreadyJpg = originalFormat.equals("JPG", ignoreCase = true)

        if (isAlreadyJpg && !compress) {
            openStreamForUriOrPath(uriString)?.use { input ->
                FileOutputStream(destFile).use { output ->
                    input.copyTo(output)
                }
            }
            if (destFile.exists() && destFile.length() > 0L) {
                return@withContext destFile
            }
        }

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        openStreamForUriOrPath(uriString)?.use { BitmapFactory.decodeStream(it, null, bounds) }

        val maxDim = max(bounds.outWidth, bounds.outHeight)
        var sampleSize = 1
        while (compress && maxDim / sampleSize > 2400) {
            sampleSize *= 2
        }

        val decodeOptions = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val decoded = openStreamForUriOrPath(uriString)?.use {
            BitmapFactory.decodeStream(it, null, decodeOptions)
        }

        val effectiveQuality = if (compress) quality.coerceIn(40, 100) else 95

        if (decoded != null) {
            val flattened = if (decoded.hasAlpha()) {
                val opaque = Bitmap.createBitmap(decoded.width, decoded.height, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(opaque)
                canvas.drawColor(Color.WHITE)
                canvas.drawBitmap(decoded, 0f, 0f, null)
                decoded.recycle()
                opaque
            } else {
                decoded
            }

            FileOutputStream(destFile).use { out ->
                flattened.compress(Bitmap.CompressFormat.JPEG, effectiveQuality, out)
            }
            flattened.recycle()
        } else {
            openStreamForUriOrPath(uriString)?.use { input ->
                FileOutputStream(destFile).use { output -> input.copyTo(output) }
            }
        }
        destFile
    }

    suspend fun persistDemoUploadedFile(
        sourceFile: File,
        folderId: String,
        targetName: String,
        formatSubfolder: String? = null,
    ): File = withContext(Dispatchers.IO) {
        val baseDir = File(context.filesDir, "demo_media/$folderId")
        val targetDir = if (formatSubfolder.isNullOrBlank()) {
            baseDir
        } else {
            File(baseDir, formatSubfolder)
        }.apply { mkdirs() }
        val dest = File(targetDir, targetName)
        sourceFile.copyTo(dest, overwrite = true)
        dest
    }

    suspend fun generateTechnicalPlateImage(
        folderId: String,
        fileName: String,
        siteCode: String,
        sectorLabel: String,
        accentHex: Int,
        timestampLabel: String,
        formatSubfolder: String? = null,
        asPng: Boolean = false,
    ): File = withContext(Dispatchers.IO) {
        val baseDir = File(context.filesDir, "demo_media/$folderId")
        val targetDir = if (formatSubfolder.isNullOrBlank()) {
            baseDir
        } else {
            File(baseDir, formatSubfolder)
        }.apply { mkdirs() }
        val target = File(targetDir, fileName)
        if (target.exists() && target.length() > 1024L) {
            return@withContext target
        }

        val width = 1200
        val height = 900
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // Crisp sky-slate technical canvas
        canvas.drawColor(Color.parseColor("#0F1D2E"))

        val gridPaint = Paint().apply {
            color = Color.parseColor("#1E334B")
            strokeWidth = 2f
            style = Paint.Style.STROKE
        }
        for (x in 0..width step 80) {
            canvas.drawLine(x.toFloat(), 0f, x.toFloat(), height.toFloat(), gridPaint)
        }
        for (y in 0..height step 80) {
            canvas.drawLine(0f, y.toFloat(), width.toFloat(), y.toFloat(), gridPaint)
        }

        val framePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentHex
            strokeWidth = 4f
            style = Paint.Style.STROKE
        }
        canvas.drawRect(88f, 88f, width - 88f, height - 150f, framePaint)

        val panelFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#162940")
            style = Paint.Style.FILL
        }
        canvas.drawRect(140f, 160f, 540f, 520f, panelFill)
        canvas.drawRect(140f, 160f, 540f, 520f, framePaint)
        canvas.drawLine(140f, 160f, 540f, 520f, gridPaint)
        canvas.drawLine(540f, 160f, 140f, 520f, gridPaint)

        canvas.drawRect(600f, 160f, 1060f, 340f, panelFill)
        canvas.drawRect(600f, 160f, 1060f, 340f, framePaint)
        canvas.drawRect(600f, 380f, 1060f, 520f, panelFill)
        canvas.drawRect(600f, 380f, 1060f, 520f, framePaint)

        val reticlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#E0F2FE")
            strokeWidth = 3f
            style = Paint.Style.STROKE
        }
        canvas.drawCircle(340f, 340f, 54f, reticlePaint)
        canvas.drawLine(340f, 266f, 340f, 414f, reticlePaint)
        canvas.drawLine(266f, 340f, 414f, 340f, reticlePaint)

        val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentHex
            style = Paint.Style.FILL
        }
        canvas.drawRect(140f, 580f, 1060f, 594f, barPaint)

        val footerPaint = Paint().apply {
            color = Color.parseColor("#0A1421")
            style = Paint.Style.FILL
        }
        canvas.drawRect(0f, height - 110f, width.toFloat(), height.toFloat(), footerPaint)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#F8FAFC")
            textSize = 40f
            isFakeBoldText = true
        }
        val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#93C5FD")
            textSize = 27f
        }
        canvas.drawText(siteCode, 140f, 660f, titlePaint)
        canvas.drawText(sectorLabel, 140f, 704f, subtitlePaint)
        canvas.drawText("FIELDSYNC  •  $fileName", 48f, height - 45f, subtitlePaint)
        canvas.drawText(timestampLabel, width - 310f, height - 45f, subtitlePaint)

        FileOutputStream(target).use { out ->
            if (asPng) {
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            } else {
                bitmap.compress(Bitmap.CompressFormat.JPEG, 92, out)
            }
        }
        bitmap.recycle()
        target
    }

    private fun openStreamForUriOrPath(uriString: String) = runCatching {
        val file = File(uriString)
        if (file.exists()) {
            file.inputStream()
        } else {
            context.contentResolver.openInputStream(Uri.parse(uriString))
        }
    }.getOrNull()
}
