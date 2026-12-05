package com.example.data.remote

import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.MediaType
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.RequestBody
import okio.BufferedSink
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Multipart
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Part
import retrofit2.http.Path
import java.io.File
import java.io.FileInputStream
import java.util.concurrent.TimeUnit

@JsonClass(generateAdapter = true)
data class HealthResponseDto(
    val status: String = "ok",
    val version: String = "1.4.2",
)

@JsonClass(generateAdapter = true)
data class FolderDto(
    val id: String,
    val name: String,
    val serverPath: String = "/UploadedImages/$name",
    val imageCount: Int = 0,
    val totalSizeBytes: Long = 0L,
    val updatedAtMillis: Long = System.currentTimeMillis(),
)

@JsonClass(generateAdapter = true)
data class FolderNameRequestDto(
    val name: String,
)

@JsonClass(generateAdapter = true)
data class ServerImageDto(
    val id: String,
    val folderId: String,
    val fileName: String,
    val thumbnailUrl: String,
    val fullUrl: String,
    val sizeBytes: Long = 0L,
    val widthPx: Int = 0,
    val heightPx: Int = 0,
    val uploadedAtMillis: Long = System.currentTimeMillis(),
    val serverPath: String = "",
    val formatSubfolder: String? = null,
    val sourceFormat: String = "JPG",
)

interface FieldSyncApiService {
    @GET("api/health")
    suspend fun getHealth(): HealthResponseDto

    @GET("api/folders")
    suspend fun getFolders(): List<FolderDto>

    @POST("api/folders")
    suspend fun createFolder(@Body request: FolderNameRequestDto): FolderDto

    @POST("api/folders/{id}/subfolders")
    suspend fun createSubfolder(
        @Path("id") id: String,
        @Body request: FolderNameRequestDto,
    ): FolderDto

    @PATCH("api/folders/{id}")
    suspend fun renameFolder(
        @Path("id") id: String,
        @Body request: FolderNameRequestDto,
    ): FolderDto

    @GET("api/folders/{id}/images")
    suspend fun getFolderImages(@Path("id") id: String): List<ServerImageDto>

    @Multipart
    @POST("api/folders/{id}/images")
    suspend fun uploadImage(
        @Path("id") id: String,
        @Part file: MultipartBody.Part,
    ): ServerImageDto

    @Multipart
    @POST("api/folders/{id}/subfolders/{format}/images")
    suspend fun uploadOriginalToSubfolder(
        @Path("id") id: String,
        @Path("format") format: String,
        @Part file: MultipartBody.Part,
    ): ServerImageDto

    @DELETE("api/folders/{id}/images/{imageId}")
    suspend fun deleteImage(
        @Path("id") folderId: String,
        @Path("imageId") imageId: String,
    )
}

class ProgressRequestBody(
    private val file: File,
    private val mediaType: String = "image/jpeg",
    private val onProgress: (bytesWritten: Long, totalBytes: Long) -> Unit,
) : RequestBody() {
    override fun contentType(): MediaType? = mediaType.toMediaTypeOrNull()

    override fun contentLength(): Long = file.length()

    override fun writeTo(sink: BufferedSink) {
        val total = contentLength().coerceAtLeast(1L)
        val buffer = ByteArray(16 * 1024)
        var uploaded = 0L
        FileInputStream(file).use { input ->
            while (true) {
                val read = input.read(buffer)
                if (read == -1) break
                sink.write(buffer, 0, read)
                uploaded += read
                onProgress(uploaded, total)
            }
        }
    }
}

object FieldSyncApiClientFactory {
    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    fun create(baseUrl: String, accessToken: String): FieldSyncApiService {
        val client = OkHttpClient.Builder()
            .connectTimeout(6, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .writeTimeout(60, TimeUnit.SECONDS)
            .addInterceptor { chain ->
                val builder = chain.request().newBuilder()
                    .header("Accept", "application/json")
                if (accessToken.isNotBlank()) {
                    builder.header("Authorization", "Bearer ${accessToken.trim()}")
                }
                chain.proceed(builder.build())
            }
            .build()

        return Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(client)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(FieldSyncApiService::class.java)
    }
}
