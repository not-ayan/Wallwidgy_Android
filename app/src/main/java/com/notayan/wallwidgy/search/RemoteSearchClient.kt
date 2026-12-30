package com.notayan.wallwidgy.search

import android.util.Base64
import com.notayan.wallwidgy.network.NetworkModule
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.add
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

@Serializable
data class RemoteSearchHit(
    val id: String,
    val score: Double = 0.0
)

@Serializable
data class RemoteImageSearchResponse(
    val query: String = "",
    val model: String = "",
    val mode: String = "",
    val results: List<RemoteSearchHit> = emptyList()
)

@Serializable
private data class RemoteSearchResponse(
    val results: List<RemoteSearchHit> = emptyList()
)

object RemoteSearchClient {
    private const val SEARCH_BASE_URL = "https://search.wallwidgy.app"
    private const val IMAGE_SEARCH_URL = "https://wallwidgy.app/api/wallpapers/search-by-image"
    private const val GEMINI_VISION_PROMPT =
        "List ONLY comma-separated search keywords for this wallpaper (10 to 16 short terms, max 30 words total, no sentences, no numbering, no intro). Include: dominant background color, accent color names, art style or medium (anime, digital painting, 3D render, photo, minimalist vector, pixel art), lighting, mood, main subject, setting, and composition."
    private val json = Json { ignoreUnknownKeys = true }
    private val client by lazy {
        NetworkModule.okHttpClient.newBuilder()
            .connectTimeout(3, TimeUnit.SECONDS)
            .readTimeout(7, TimeUnit.SECONDS)
            .build()
    }
    private val visionClient by lazy {
        NetworkModule.okHttpClient.newBuilder()
            .connectTimeout(4, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .build()
    }

    suspend fun searchIds(query: String, limit: Int = 120): List<RemoteSearchHit>? =
        withContext(Dispatchers.IO) {
            val clean = query.trim()
            if (clean.isEmpty()) return@withContext null
            runCatching {
                val enc = URLEncoder.encode(clean, "UTF-8")
                val req = Request.Builder()
                    .url("$SEARCH_BASE_URL/search?q=$enc&limit=$limit&min_score=0.45")
                    .get()
                    .build()
                client.newCall(req).execute().use { res ->
                    if (!res.isSuccessful) return@use null
                    val body = res.body?.string() ?: return@use null
                    json.decodeFromString(RemoteSearchResponse.serializer(), body).results
                }
            }.getOrNull()
        }

    suspend fun similarIds(fileName: String, limit: Int = 24): List<RemoteSearchHit>? =
        withContext(Dispatchers.IO) {
            val clean = fileName.trim()
            if (clean.isEmpty()) return@withContext null
            runCatching {
                val enc = URLEncoder.encode(clean, "UTF-8")
                val req = Request.Builder()
                    .url("$SEARCH_BASE_URL/similar?id=$enc&limit=$limit")
                    .get()
                    .build()
                client.newCall(req).execute().use { res ->
                    if (!res.isSuccessful) return@use null
                    val body = res.body?.string() ?: return@use null
                    json.decodeFromString(RemoteSearchResponse.serializer(), body).results
                }
            }.getOrNull()
        }

    suspend fun searchByImage(jpegBytes: ByteArray, limit: Int = 48): RemoteImageSearchResponse? =
        withContext(Dispatchers.IO) {
            if (jpegBytes.size < 256) return@withContext null
            runCatching {
                val reqBody = jpegBytes.toRequestBody("image/jpeg".toMediaType())
                val req = Request.Builder()
                    .url("$IMAGE_SEARCH_URL?limit=$limit")
                    .post(reqBody)
                    .build()
                visionClient.newCall(req).execute().use { res ->
                    if (!res.isSuccessful) return@use null
                    val body = res.body?.string() ?: return@use null
                    val parsed = json.decodeFromString(RemoteImageSearchResponse.serializer(), body)
                    parsed.takeIf { it.results.isNotEmpty() }
                }
            }.getOrNull()
        }

    /**
     * Optional BYOK Gemini fallback: runs directly on the user's own API key (never sent
     * to Wallwidgy servers), then feeds the generated color+style description into BGE search.
     */
    suspend fun searchByImageWithGemini(
        jpegBytes: ByteArray,
        apiKey: String,
        model: String = "gemini-3.5-flash",
        limit: Int = 48
    ): RemoteImageSearchResponse? = withContext(Dispatchers.IO) {
        val cleanKey = apiKey.trim()
        val safeModel = model.trim().ifEmpty { "gemini-3.5-flash" }
        if (cleanKey.isEmpty() || jpegBytes.size < 256) return@withContext null
        runCatching {
            val b64 = Base64.encodeToString(jpegBytes, Base64.NO_WRAP)
            val payload = buildJsonObject {
                putJsonArray("contents") {
                    add(buildJsonObject {
                        putJsonArray("parts") {
                            add(buildJsonObject { put("text", GEMINI_VISION_PROMPT) })
                            add(buildJsonObject {
                                putJsonObject("inline_data") {
                                    put("mime_type", "image/jpeg")
                                    put("data", b64)
                                }
                            })
                        }
                    })
                }
                putJsonObject("generationConfig") {
                    put("maxOutputTokens", 120)
                }
            }.toString()

            val url = "https://generativelanguage.googleapis.com/v1beta/models/${URLEncoder.encode(safeModel, "UTF-8")}:generateContent?key=${URLEncoder.encode(cleanKey, "UTF-8")}"
            val req = Request.Builder()
                .url(url)
                .post(payload.toRequestBody("application/json".toMediaType()))
                .build()

            val caption = visionClient.newCall(req).execute().use { res ->
                if (!res.isSuccessful) return@use null
                val body = res.body?.string() ?: return@use null
                val root = json.parseToJsonElement(body).jsonObject
                root["candidates"]?.jsonArray?.firstOrNull()?.jsonObject
                    ?.get("content")?.jsonObject
                    ?.get("parts")?.jsonArray?.firstOrNull()?.jsonObject
                    ?.get("text")?.jsonPrimitive?.content
                    ?.replace(Regex("^[\"'`]+|[\"'`]+$"), "")
                    ?.replace(Regex("\\s+"), " ")
                    ?.trim()
                    ?.take(220)
            } ?: return@runCatching null

            if (caption.length < 4) return@runCatching null
            val cleanedQuery = caption
                .lowercase()
                .replace(Regex("[^a-z0-9,\\s-]"), " ")
                .replace(Regex("[-_]+"), " ")
                .replace(Regex("\\s+"), " ")
                .replace(",", " ")
                .trim()
                .take(200)
            val hits = searchIds(cleanedQuery.ifEmpty { caption }, limit = limit) ?: return@runCatching null
            if (hits.isEmpty()) return@runCatching null
            RemoteImageSearchResponse(
                query = cleanedQuery.ifEmpty { caption },
                model = safeModel,
                mode = "gemini-byok",
                results = hits
            )
        }.getOrNull()
    }
}
