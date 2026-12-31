package com.notayan.wallwidgy.community

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import com.notayan.wallwidgy.auth.AppAuthManager
import com.notayan.wallwidgy.network.NetworkModule
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.net.URLEncoder
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

data class PreparedCommunityUpload(
    val fullBytes: ByteArray,
    val fullMimeType: String,
    val thumbBytes: ByteArray,
    val thumbMimeType: String,
    val width: Int,
    val height: Int,
    val orientation: String,
    val resolutionLabel: String,
    val primaryColors: List<String>,
    val colorPalette: String,
    val suggestedTitle: String,
    val fileSize: Long
)

class CommunityApiClient internal constructor(
    private val authManager: AppAuthManager
) {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = false
        explicitNulls = false
    }
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    @Volatile
    private var cachedMediaToken: String? = null

    val baseUrl: String
        get() = authManager.apiBaseUrl

    suspend fun getMediaAccessToken(): String? =
        authManager.getAccessTokenForMedia()?.also { cachedMediaToken = it }

    fun cachedMediaAccessToken(): String? = cachedMediaToken

    suspend fun getCommunityConfig(): Result<CommunityConfig> = withContext(Dispatchers.IO) {
        runCatching {
            val req = Request.Builder()
                .url("$baseUrl/api/v1/app/community/config")
                .get()
                .build()
            NetworkModule.okHttpClient.newCall(req).execute().use { res ->
                if (!res.isSuccessful) throw IOException("Failed to load community rules (${res.code})")
                val body = res.body?.string() ?: throw IOException("Empty community config response")
                json.decodeFromString(CommunityConfig.serializer(), body)
            }
        }
    }

    suspend fun listCommunity(
        category: String? = null,
        orientation: String? = null,
        sort: String = "newest",
        query: String? = null,
        limit: Int = 60,
        offset: Int = 0
    ): Result<CommunityListResponse> = withContext(Dispatchers.IO) {
        runCatching {
            val params = buildList {
                if (!category.isNullOrBlank() && category != "All") {
                    add("category=${URLEncoder.encode(category, "UTF-8")}")
                }
                if (!orientation.isNullOrBlank() && orientation != "All") {
                    add("orientation=${URLEncoder.encode(orientation, "UTF-8")}")
                }
                add("sort=${URLEncoder.encode(sort, "UTF-8")}")
                if (!query.isNullOrBlank()) {
                    add("q=${URLEncoder.encode(query.trim(), "UTF-8")}")
                }
                add("limit=$limit")
                add("offset=$offset")
            }.joinToString("&")

            val req = Request.Builder()
                .url("$baseUrl/api/v1/app/community?$params")
                .get()
                .build()
            authManager.executeAuthorizedCall(req) { res ->
                val body = res.body?.string() ?: throw IOException("Empty community response")
                json.decodeFromString(CommunityListResponse.serializer(), body)
            }
        }
    }

    suspend fun listMySubmissions(): Result<CommunityMineResponse> = withContext(Dispatchers.IO) {
        runCatching {
            val req = Request.Builder()
                .url("$baseUrl/api/v1/app/community/mine")
                .get()
                .build()
            authManager.executeAuthorizedCall(req) { res ->
                val body = res.body?.string() ?: throw IOException("Empty submissions response")
                json.decodeFromString(CommunityMineResponse.serializer(), body)
            }
        }
    }

    suspend fun uploadSubmission(
        prepared: PreparedCommunityUpload,
        title: String,
        category: String,
        series: String?,
        characterNames: List<String>,
        tags: List<String>,
        artStyle: String?,
        mood: String?,
        description: String?,
        sourceUrl: String?
    ): Result<CommunitySubmission> = withContext(Dispatchers.IO) {
        runCatching {
            val fullExt = when (prepared.fullMimeType) {
                "image/png" -> "png"
                "image/webp" -> "webp"
                else -> "jpg"
            }
            val thumbExt = if (prepared.thumbMimeType == "image/webp") "webp" else "jpg"

            val multipart = MultipartBody.Builder()
                .setType(MultipartBody.FORM)
                .addFormDataPart(
                    "image",
                    "wallpaper.$fullExt",
                    prepared.fullBytes.toRequestBody(prepared.fullMimeType.toMediaType())
                )
                .addFormDataPart(
                    "thumbnail",
                    "thumb.$thumbExt",
                    prepared.thumbBytes.toRequestBody(prepared.thumbMimeType.toMediaType())
                )
                .addFormDataPart("title", title.trim())
                .addFormDataPart("category", category)
                .addFormDataPart("orientation", prepared.orientation)
                .addFormDataPart("width", prepared.width.toString())
                .addFormDataPart("height", prepared.height.toString())
                .addFormDataPart("primaryColors", json.encodeToString(prepared.primaryColors))
                .addFormDataPart("colorPalette", prepared.colorPalette)
                .apply {
                    if (!series.isNullOrBlank()) addFormDataPart("series", series.trim())
                    if (characterNames.isNotEmpty()) {
                        addFormDataPart("characterNames", json.encodeToString(characterNames))
                    }
                    if (tags.isNotEmpty()) {
                        addFormDataPart("tags", json.encodeToString(tags))
                    }
                    if (!artStyle.isNullOrBlank()) addFormDataPart("artStyle", artStyle)
                    if (!mood.isNullOrBlank()) addFormDataPart("mood", mood)
                    if (!description.isNullOrBlank()) addFormDataPart("description", description.trim())
                    if (!sourceUrl.isNullOrBlank()) addFormDataPart("sourceUrl", sourceUrl.trim())
                }
                .build()

            val req = Request.Builder()
                .url("$baseUrl/api/v1/app/community")
                .post(multipart)
                .build()
            authManager.executeAuthorizedCall(req) { res ->
                val body = res.body?.string() ?: throw IOException("Empty upload response")
                json.decodeFromString(CommunityUploadResponse.serializer(), body).submission
            }
        }
    }

    suspend fun toggleLike(id: String): Result<CommunityLikeResponse> = withContext(Dispatchers.IO) {
        runCatching {
            val req = Request.Builder()
                .url("$baseUrl/api/v1/app/community/${URLEncoder.encode(id, "UTF-8")}/like")
                .post("{}".toRequestBody(jsonMediaType))
                .build()
            authManager.executeAuthorizedCall(req) { res ->
                val body = res.body?.string() ?: throw IOException("Empty like response")
                json.decodeFromString(CommunityLikeResponse.serializer(), body)
            }
        }
    }

    suspend fun reportSubmission(
        id: String,
        reason: String,
        details: String?
    ): Result<CommunityReportResponse> = withContext(Dispatchers.IO) {
        runCatching {
            val payload = json.encodeToString(
                CommunityReportRequest.serializer(),
                CommunityReportRequest(reason = reason, details = details?.takeIf { it.isNotBlank() })
            )
            val req = Request.Builder()
                .url("$baseUrl/api/v1/app/community/${URLEncoder.encode(id, "UTF-8")}/report")
                .post(payload.toRequestBody(jsonMediaType))
                .build()
            authManager.executeAuthorizedCall(req) { res ->
                val body = res.body?.string() ?: throw IOException("Empty report response")
                json.decodeFromString(CommunityReportResponse.serializer(), body)
            }
        }
    }

    suspend fun deleteSubmission(id: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val req = Request.Builder()
                .url("$baseUrl/api/v1/app/community/${URLEncoder.encode(id, "UTF-8")}")
                .delete()
                .build()
            authManager.executeAuthorizedCall(req) { }
        }
    }

    suspend fun recordDownload(id: String) = withContext(Dispatchers.IO) {
        runCatching {
            val req = Request.Builder()
                .url("$baseUrl/api/v1/app/community/${URLEncoder.encode(id, "UTF-8")}/download")
                .post("{}".toRequestBody(jsonMediaType))
                .build()
            authManager.executeAuthorizedCall(req) { }
        }
    }

    suspend fun listAdminQueue(status: String = "pending"): Result<CommunityAdminQueueResponse> =
        withContext(Dispatchers.IO) {
            runCatching {
                val req = Request.Builder()
                    .url("$baseUrl/api/v1/app/admin/community?status=${URLEncoder.encode(status, "UTF-8")}&limit=60")
                    .get()
                    .build()
                authManager.executeAuthorizedCall(req) { res ->
                    val body = res.body?.string() ?: throw IOException("Empty moderation queue")
                    json.decodeFromString(CommunityAdminQueueResponse.serializer(), body)
                }
            }
        }

    suspend fun reviewSubmission(
        requestPayload: CommunityReviewRequest
    ): Result<CommunitySubmission> = withContext(Dispatchers.IO) {
        runCatching {
            val payload = json.encodeToString(CommunityReviewRequest.serializer(), requestPayload)
            val req = Request.Builder()
                .url("$baseUrl/api/v1/app/admin/community")
                .post(payload.toRequestBody(jsonMediaType))
                .build()
            authManager.executeAuthorizedCall(req) { res ->
                val body = res.body?.string() ?: throw IOException("Empty review response")
                json.decodeFromString(CommunityReviewResponse.serializer(), body).item
            }
        }
    }

    suspend fun listBans(): Result<List<CommunityBan>> = withContext(Dispatchers.IO) {
        runCatching {
            val req = Request.Builder()
                .url("$baseUrl/api/v1/app/admin/community/bans")
                .get()
                .build()
            authManager.executeAuthorizedCall(req) { res ->
                val body = res.body?.string() ?: throw IOException("Empty bans response")
                json.decodeFromString(CommunityBansResponse.serializer(), body).items
            }
        }
    }

    suspend fun banUser(requestPayload: CommunityBanRequest): Result<CommunityBan> =
        withContext(Dispatchers.IO) {
            runCatching {
                val payload = json.encodeToString(CommunityBanRequest.serializer(), requestPayload)
                val req = Request.Builder()
                    .url("$baseUrl/api/v1/app/admin/community/bans")
                    .post(payload.toRequestBody(jsonMediaType))
                    .build()
                authManager.executeAuthorizedCall(req) { res ->
                    val body = res.body?.string() ?: throw IOException("Empty ban response")
                    val root = json.parseToJsonElement(body) as kotlinx.serialization.json.JsonObject
                    json.decodeFromJsonElement(CommunityBan.serializer(), root["item"]!!)
                }
            }
        }

    suspend fun unbanUser(userId: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val req = Request.Builder()
                .url("$baseUrl/api/v1/app/admin/community/bans?userId=${URLEncoder.encode(userId, "UTF-8")}")
                .delete()
                .build()
            authManager.executeAuthorizedCall(req) { }
        }
    }

    suspend fun prepareImageUpload(context: Context, uri: Uri): Result<PreparedCommunityUpload> =
        withContext(Dispatchers.IO) {
            runCatching {
                val resolver = context.contentResolver
                val mimeType = (resolver.getType(uri) ?: "image/jpeg").lowercase()
                val normalizedMime = when (mimeType) {
                    "image/png" -> "image/png"
                    "image/webp" -> "image/webp"
                    else -> "image/jpeg"
                }

                var displayName: String? = null
                resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                    if (c.moveToFirst()) displayName = c.getString(0)
                }

                val fullBytes = resolver.openInputStream(uri)?.use { it.readBytes() }
                    ?: throw IOException("Could not read selected image")
                if (fullBytes.size > 15 * 1024 * 1024) {
                    throw IOException("Image must be 15 MB or smaller")
                }

                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeByteArray(fullBytes, 0, fullBytes.size, bounds)
                val exifDegrees = runCatching {
                    val exif = ExifInterface(ByteArrayInputStream(fullBytes))
                    when (exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                        ExifInterface.ORIENTATION_ROTATE_90 -> 90
                        ExifInterface.ORIENTATION_ROTATE_180 -> 180
                        ExifInterface.ORIENTATION_ROTATE_270 -> 270
                        else -> 0
                    }
                }.getOrDefault(0)
                val width = if (exifDegrees == 90 || exifDegrees == 270) bounds.outHeight else bounds.outWidth
                val height = if (exifDegrees == 90 || exifDegrees == 270) bounds.outWidth else bounds.outHeight
                if (width < 400 || height < 400) {
                    throw IOException("Image is too small. Minimum size is 400×400 px.")
                }

                val sample = calculateInSampleSize(bounds.outWidth, bounds.outHeight, 720)
                val decodeOpts = BitmapFactory.Options().apply {
                    inSampleSize = sample
                    inPreferredConfig = Bitmap.Config.ARGB_8888
                }
                val rawDecoded = BitmapFactory.decodeByteArray(fullBytes, 0, fullBytes.size, decodeOpts)
                    ?: throw IOException("Could not decode image")
                val decoded = if (exifDegrees != 0) {
                    val matrix = Matrix().apply { postRotate(exifDegrees.toFloat()) }
                    Bitmap.createBitmap(rawDecoded, 0, 0, rawDecoded.width, rawDecoded.height, matrix, true).also {
                        if (it != rawDecoded) rawDecoded.recycle()
                    }
                } else {
                    rawDecoded
                }

                val scale = min(1f, 720f / max(decoded.width, decoded.height).toFloat())
                val thumbW = max(1, (decoded.width * scale).roundToInt())
                val thumbH = max(1, (decoded.height * scale).roundToInt())
                val thumbBitmap = if (thumbW != decoded.width || thumbH != decoded.height) {
                    Bitmap.createScaledBitmap(decoded, thumbW, thumbH, true).also {
                        if (it != decoded) decoded.recycle()
                    }
                } else decoded

                val colorSample = Bitmap.createScaledBitmap(
                    thumbBitmap,
                    64,
                    max(1, (64f * height / max(1, width)).roundToInt()),
                    true
                )
                val pixels = IntArray(colorSample.width * colorSample.height)
                colorSample.getPixels(pixels, 0, colorSample.width, 0, 0, colorSample.width, colorSample.height)
                val (hexColors, paletteName) = extractDominantHexColorsFromPixels(pixels, 5)
                if (colorSample != thumbBitmap) colorSample.recycle()

                val out = ByteArrayOutputStream()
                val compressFormat = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    Bitmap.CompressFormat.WEBP_LOSSY
                } else {
                    @Suppress("DEPRECATION")
                    Bitmap.CompressFormat.WEBP
                }
                val encodedOk = thumbBitmap.compress(compressFormat, 82, out)
                val finalThumbMime = if (encodedOk) "image/webp" else {
                    out.reset()
                    thumbBitmap.compress(Bitmap.CompressFormat.JPEG, 84, out)
                    "image/jpeg"
                }
                thumbBitmap.recycle()

                PreparedCommunityUpload(
                    fullBytes = fullBytes,
                    fullMimeType = normalizedMime,
                    thumbBytes = out.toByteArray(),
                    thumbMimeType = finalThumbMime,
                    width = width,
                    height = height,
                    orientation = if (width > height) "Desktop" else "Mobile",
                    resolutionLabel = deriveResolutionLabel(width, height),
                    primaryColors = hexColors,
                    colorPalette = paletteName,
                    suggestedTitle = cleanTitleFromFilename(displayName),
                    fileSize = fullBytes.size.toLong()
                )
            }
        }

    private fun calculateInSampleSize(width: Int, height: Int, maxEdge: Int): Int {
        var inSampleSize = 1
        while (max(width / inSampleSize, height / inSampleSize) > maxEdge * 2) {
            inSampleSize *= 2
        }
        return inSampleSize
    }
}
