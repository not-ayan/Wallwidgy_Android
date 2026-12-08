package com.notayan.wallwidgy.network

import android.content.Context
import android.util.Log
import com.jakewharton.retrofit2.converter.kotlinx.serialization.asConverterFactory
import com.notayan.wallwidgy.data.Wallpaper
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import okhttp3.Cache
import okhttp3.ConnectionPool
import okhttp3.Dispatcher
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import retrofit2.Retrofit
import java.io.File
import java.util.concurrent.TimeUnit

data class IndexFetchResult(
    val wallpapers: List<Wallpaper>,
    val hasStaleOrMissing: Boolean
)

internal fun buildIndexTargets(
    defaultEnabled: Boolean,
    custom: Set<String>,
    enabledCustom: Set<String>
): List<Pair<String, String?>> = buildList {
    if (defaultEnabled) {
        add("${WallpaperApi.BASE_URL}index.json" to null)
    }
    for (url in custom) {
        if (enabledCustom.contains(url)) {
            val indexUrl = if (url.endsWith("index.json")) url else {
                if (url.endsWith("/")) "${url}index.json" else "$url/index.json"
            }
            add(indexUrl to indexUrl.substringBeforeLast("index.json"))
        }
    }
}

object NetworkModule {
    @Volatile
    private var appContext: Context? = null

    fun init(context: Context) {
        appContext = context.applicationContext
    }

    private val json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
    }

    val okHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .apply {
                appContext?.let { ctx ->
                    cache(Cache(File(ctx.cacheDir, "http_cache"), 25L * 1024 * 1024))
                }
            }
            .connectionPool(ConnectionPool(10, 5, TimeUnit.MINUTES))
            .dispatcher(
                Dispatcher().apply {
                    maxRequests = 32
                    maxRequestsPerHost = 12
                }
            )
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .build()
    }

    private val retrofit: Retrofit by lazy {
        Retrofit.Builder()
            .baseUrl(WallpaperApi.BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
    }

    val api: WallpaperApi by lazy {
        retrofit.create(WallpaperApi::class.java)
    }

    suspend fun fetchIndices(
        defaultEnabled: Boolean,
        custom: Set<String>,
        enabledCustom: Set<String>,
        cacheControl: String? = null,
        checkStaleEtag: Boolean = false
    ): IndexFetchResult = withContext(Dispatchers.IO) {
        val targets = buildIndexTargets(defaultEnabled, custom, enabledCustom)
        if (targets.isEmpty()) return@withContext IndexFetchResult(emptyList(), hasStaleOrMissing = false)

        val results = coroutineScope {
            targets.map { (indexUrl, baseUrl) ->
                async {
                    try {
                        val response = api.getWallpapersResponse(indexUrl, cacheControl)
                        if (!response.isSuccessful) {
                            return@async emptyList<Wallpaper>() to true
                        }
                        val body = response.body().orEmpty()
                        val list = if (baseUrl == null) body else body.map { it.copy(baseUrl = baseUrl) }
                        val raw = response.raw()
                        val ageMs = System.currentTimeMillis() - raw.receivedResponseAtMillis
                        var isStale = ageMs >= 300_000L
                        if (checkStaleEtag && cacheControl != null && isStale) {
                            val etag = raw.header("ETag")
                            if (etag != null && isRemoteUnchanged(indexUrl, etag)) {
                                isStale = false
                            }
                        }
                        list to isStale
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        Log.w("NetworkModule", "Failed to fetch index $indexUrl", e)
                        emptyList<Wallpaper>() to true
                    }
                }
            }.awaitAll()
        }
        val combined = results.flatMap { it.first }.sortedByDescending { it.timestamp }
        IndexFetchResult(combined, results.any { it.second })
    }

    private fun isRemoteUnchanged(url: String, etag: String): Boolean {
        return try {
            val req = Request.Builder()
                .url(url)
                .head()
                .header("If-None-Match", etag)
                .build()
            okHttpClient.newCall(req).execute().use { it.code == 304 }
        } catch (_: Exception) {
            false
        }
    }
}
