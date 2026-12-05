package com.example.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.data.model.ServerFolder
import com.example.data.model.ServerImage
import com.example.data.model.UploadQueueItem
import com.example.data.model.UploadStatus
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "upload_queue")
data class UploadQueueEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val folderId: String,
    val localUri: String,
    val fileName: String,
    val sizeBytes: Long,
    val widthPx: Int,
    val heightPx: Int,
    val status: String,
    val progress: Float,
    val errorMessage: String?,
    val createdAtMillis: Long,
    val originalFormat: String = "JPG",
    val archivedSubfolderPath: String? = null,
) {
    fun toDomain(): UploadQueueItem = UploadQueueItem(
        id = id,
        folderId = folderId,
        localUri = localUri,
        fileName = fileName,
        sizeBytes = sizeBytes,
        widthPx = widthPx,
        heightPx = heightPx,
        status = runCatching { UploadStatus.valueOf(status) }.getOrDefault(UploadStatus.QUEUED),
        progress = progress,
        errorMessage = errorMessage,
        createdAtMillis = createdAtMillis,
        originalFormat = originalFormat,
        archivedSubfolderPath = archivedSubfolderPath,
    )
}

@Entity(tableName = "demo_folders")
data class DemoFolderEntity(
    @PrimaryKey val id: String,
    val name: String,
    val serverPath: String,
    val imageCount: Int,
    val totalSizeBytes: Long,
    val updatedAtMillis: Long,
) {
    fun toDomain(): ServerFolder = ServerFolder(
        id = id,
        name = name,
        serverPath = serverPath,
        imageCount = imageCount,
        totalSizeBytes = totalSizeBytes,
        updatedAtMillis = updatedAtMillis,
    )
}

@Entity(tableName = "demo_images")
data class DemoImageEntity(
    @PrimaryKey val id: String,
    val folderId: String,
    val fileName: String,
    val localFilePath: String,
    val sizeBytes: Long,
    val widthPx: Int,
    val heightPx: Int,
    val uploadedAtMillis: Long,
    val serverPath: String,
    val formatSubfolder: String? = null,
    val sourceFormat: String = "JPG",
) {
    fun toDomain(): ServerImage = ServerImage(
        id = id,
        folderId = folderId,
        fileName = fileName,
        thumbnailUrl = localFilePath,
        fullUrl = localFilePath,
        sizeBytes = sizeBytes,
        widthPx = widthPx,
        heightPx = heightPx,
        uploadedAtMillis = uploadedAtMillis,
        serverPath = serverPath,
        formatSubfolder = formatSubfolder,
        sourceFormat = sourceFormat,
    )
}

@Dao
interface UploadQueueDao {
    @Query("SELECT * FROM upload_queue WHERE folderId = :folderId ORDER BY createdAtMillis ASC")
    fun observeForFolder(folderId: String): Flow<List<UploadQueueEntity>>

    @Query("SELECT * FROM upload_queue WHERE folderId = :folderId ORDER BY createdAtMillis ASC")
    suspend fun getForFolder(folderId: String): List<UploadQueueEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: UploadQueueEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<UploadQueueEntity>)

    @Query("UPDATE upload_queue SET status = :status, progress = :progress, errorMessage = :errorMessage WHERE id = :id")
    suspend fun updateStatus(id: Long, status: String, progress: Float, errorMessage: String?)

    @Query("UPDATE upload_queue SET fileName = :fileName, archivedSubfolderPath = :archivedPath WHERE id = :id")
    suspend fun updateFileNameAndArchive(id: Long, fileName: String, archivedPath: String?)

    @Query("UPDATE upload_queue SET status = 'QUEUED', progress = 0.0, errorMessage = NULL WHERE folderId = :folderId AND status = 'UPLOADING'")
    suspend fun resetInFlightToQueued(folderId: String)

    @Query("DELETE FROM upload_queue WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM upload_queue WHERE folderId = :folderId AND status = 'DONE'")
    suspend fun clearCompletedForFolder(folderId: String)
}

@Dao
interface DemoServerDao {
    @Query("SELECT * FROM demo_folders ORDER BY updatedAtMillis DESC")
    fun observeFolders(): Flow<List<DemoFolderEntity>>

    @Query("SELECT * FROM demo_folders")
    suspend fun getAllFolders(): List<DemoFolderEntity>

    @Query("SELECT * FROM demo_folders WHERE id = :id LIMIT 1")
    suspend fun getFolderById(id: String): DemoFolderEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFolder(folder: DemoFolderEntity)

    @Query("UPDATE demo_folders SET name = :newName, serverPath = :newPath, updatedAtMillis = :updatedAt WHERE id = :id")
    suspend fun renameFolder(id: String, newName: String, newPath: String, updatedAt: Long)

    @Query("SELECT * FROM demo_images ORDER BY uploadedAtMillis DESC")
    fun observeAllImages(): Flow<List<DemoImageEntity>>

    @Query("SELECT * FROM demo_images WHERE folderId = :folderId ORDER BY uploadedAtMillis DESC")
    fun observeImagesForFolder(folderId: String): Flow<List<DemoImageEntity>>

    @Query("SELECT * FROM demo_images WHERE folderId = :folderId ORDER BY uploadedAtMillis DESC")
    suspend fun getImagesForFolder(folderId: String): List<DemoImageEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertImage(image: DemoImageEntity)

    @Query("DELETE FROM demo_images WHERE id IN (:ids)")
    suspend fun deleteImagesByIds(ids: List<String>)

    @Query("UPDATE demo_images SET serverPath = CASE WHEN formatSubfolder IS NULL THEN :prefix || fileName ELSE :prefix || formatSubfolder || '/' || fileName END WHERE folderId = :folderId")
    suspend fun updateImagePathsForFolder(folderId: String, prefix: String)

    @Query("DELETE FROM demo_folders WHERE id IN ('fld-bridge-north', 'fld-substation-04', 'fld-roof-audit', 'fld-hvac-plant')")
    suspend fun deleteLegacyMockFolders()

    @Query("DELETE FROM demo_images WHERE id LIKE 'img-demo-%'")
    suspend fun deleteLegacyMockImages()
}

@Database(
    entities = [
        UploadQueueEntity::class,
        DemoFolderEntity::class,
        DemoImageEntity::class,
    ],
    version = 2,
    exportSchema = false,
)
abstract class FieldSyncDatabase : RoomDatabase() {
    abstract fun uploadQueueDao(): UploadQueueDao
    abstract fun demoServerDao(): DemoServerDao

    companion object {
        @Volatile
        private var INSTANCE: FieldSyncDatabase? = null

        fun getInstance(context: Context): FieldSyncDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    FieldSyncDatabase::class.java,
                    "fieldsync_local.db",
                )
                    .fallbackToDestructiveMigration()
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
