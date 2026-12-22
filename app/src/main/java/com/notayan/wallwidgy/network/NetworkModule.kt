package com.notayan.wallwidgy.network

import android.content.Context
import android.util.Log
import com.notayan.wallwidgy.data.Wallpaper
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.decodeFromStream
import okhttp3.Cache
import okhttp3.ConnectionPool
import okhttp3.ConnectionSpec
import okhttp3.Dispatcher
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import java.io.File
import java.io.IOException
import java.util.concurrent.TimeUnit

data class IndexFetchResult(
    val wallpapers: List<Wallpaper>,
    val hasStaleOrMissing: Boolean,
    val errorMessage: String? = null
)

internal fun normalizeIndexBaseUrl(url: String): Pair<String, String> {
    val indexUrl = if (url.endsWith("index.json")) {
        url
    } else if (url.endsWith("/")) {
        "${url}index.json"
    } else {
        "$url/index.json"
    }
    return indexUrl to indexUrl.substringBeforeLast("index.json")
}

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
            add(normalizeIndexBaseUrl(url))
        }
    }
}

private class MirrorAndRetryInterceptor(
    private val connectionPool: ConnectionPool
) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val original = chain.request()
        if (original.method != "GET") {
            return chain.proceed(original)
        }
        // Respect cache-only lookups immediately without network fallback
        val isOnlyIfCached = original.header("Cache-Control")?.contains("only-if-cached") == true
        if (isOnlyIfCached) {
            return chain.proceed(original)
        }

        val urlStr = original.url.toString()
        val isRawGithubRequest = urlStr.startsWith(WallpaperApi.BASE_URL)

        // If raw.githubusercontent.com recently remained blocked even via DoH, skip straight to CDN mirrors
        if (isRawGithubRequest && DohProxyController.shouldBypassRawDirect()) {
            return proceedWithMirrors(chain, original, urlStr)
        }

        var lastException: IOException? = null
        try {
            val res = chain.proceed(original)
            val hijacked = isHijackedHtmlResponse(urlStr, res)
            if (!hijacked && (res.isSuccessful || res.code == 304)) {
                if (isRawGithubRequest) {
                    DohProxyController.markRawDirectRecovered()
                }
                return res
            }
            if (!hijacked && res.code < 500 && res.code != 403 && res.code != 429) return res
            lastException = IOException(
                if (hijacked) "Blocked or captive-portal HTML response" else "HTTP ${res.code}"
            )
            res.close()
        } catch (e: IOException) {
            if (chain.call().isCanceled()) throw e
            lastException = e
        }

        if (chain.call().isCanceled()) {
            throw lastException ?: IOException("Request canceled")
        }

        // If direct host failed while DoH was in standby, engage 1.1.1.1/8.8.8.8 DoH proxy and retry direct first
        val shouldRetryWithDoh = DohProxyController.canAutoEngage() &&
            (isRawGithubRequest || DohNetworkPolicy.isGithubHost(original.url.host))

        if (shouldRetryWithDoh) {
            DohProxyController.engageFromConnectionFailure(
                "${original.url.host} unreachable -> connected to 1.1.1.1"
            )
            connectionPool.evictAll()
            try {
                val dohRes = chain.proceed(original)
                val hijacked = isHijackedHtmlResponse(urlStr, dohRes)
                if (!hijacked && (dohRes.isSuccessful || dohRes.code == 304)) {
                    if (isRawGithubRequest) {
                        DohProxyController.markRawDirectRecovered()
                    }
                    return dohRes
                }
                if (!hijacked && dohRes.code < 500 && dohRes.code != 403 && dohRes.code != 429) {
                    return dohRes
                }
                lastException = IOException(
                    if (hijacked) "Blocked or captive-portal HTML response via DoH" else "HTTP ${dohRes.code}"
                )
                dohRes.close()
            } catch (dohErr: IOException) {
                if (chain.call().isCanceled()) throw dohErr
                lastException = dohErr
            }
        }

        // If default raw.githubusercontent.com host failed/errored even over DoH, cascade across jsDelivr edge mirrors
        if (isRawGithubRequest) {
            if (DohProxyController.isDohActive()) {
                DohProxyController.markRawDirectBlocked()
            }
            return try {
                proceedWithMirrors(chain, original, urlStr)
            } catch (mirrorErr: IOException) {
                throw lastException ?: mirrorErr
            }
        }

        // Non-default URL transient retry once (now using DoH if engaged)
        return chain.proceed(original)
    }

    private fun proceedWithMirrors(
        chain: Interceptor.Chain,
        original: okhttp3.Request,
        rawUrl: String
    ): Response {
        val relativePath = rawUrl.removePrefix(WallpaperApi.BASE_URL)
        var lastError: IOException? = null
        for (mirrorBase in DohProxyController.getOrderedMirrorBaseUrls()) {
            if (chain.call().isCanceled()) {
                throw lastError ?: IOException("Request canceled")
            }
            val mirrorUrl = (mirrorBase + relativePath).toHttpUrlOrNull() ?: continue
            val mirrorReq = original.newBuilder().url(mirrorUrl).build()
            try {
                val res = chain.proceed(mirrorReq)
                val hijacked = isHijackedHtmlResponse(mirrorUrl.toString(), res)
                if (!hijacked && (res.isSuccessful || res.code == 304)) {
                    DohProxyController.setPreferredMirrorBaseUrl(mirrorBase)
                    return res
                }
                lastError = IOException(
                    if (hijacked) "Mirror returned HTML (${mirrorUrl.host})" else "Mirror HTTP ${res.code} (${mirrorUrl.host})"
                )
                res.close()
            } catch (e: IOException) {
                if (chain.call().isCanceled()) throw e
                lastError = e
            }
        }
        throw lastError ?: IOException("All CDN mirrors failed")
    }

    private fun isHijackedHtmlResponse(url: String, response: Response): Boolean {
        if (!response.isSuccessful) return false
        val contentType = response.header("Content-Type") ?: return false
        if (!contentType.contains("text/html", ignoreCase = true)) return false
        val path = url.substringBefore('?').lowercase()
        return path.endsWith(".json") ||
            path.endsWith(".webp") ||
            path.endsWith(".png") ||
            path.endsWith(".jpg") ||
            path.endsWith(".jpeg") ||
            path.endsWith(".avif") ||
            path.endsWith(".apk")
    }
}

object NetworkModule {
    private const val PREFS_NAME = "wallwidgy_network"
    private const val PREF_DOH_MODE = "doh_mode"

    @Volatile
    private var appContext: Context? = null

    val dohStatus: StateFlow<DohStatus> = DohProxyController.status

    fun init(context: Context) {
        val ctx = context.applicationContext
        appContext = ctx
        runCatching {
            val prefs = ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val savedMode = DohMode.fromPref(prefs.getString(PREF_DOH_MODE, DohMode.AUTO.prefValue))
            DohProxyController.setMode(savedMode)
        }
    }

    private val connectionCleanupScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private fun evictConnectionsAsync() {
        connectionCleanupScope.launch {
            runCatching { sharedConnectionPool.evictAll() }
        }
    }

    fun setDohMode(mode: DohMode) {
        if (DohProxyController.getMode() != mode) {
            DohProxyController.setMode(mode)
            evictConnectionsAsync()
        }
        appContext?.let { ctx ->
            runCatching {
                ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                    .edit()
                    .putString(PREF_DOH_MODE, mode.prefValue)
                    .apply()
            }
        }
    }

    fun resetDohSessionFallback() {
        DohProxyController.resetSessionFallback()
        evictConnectionsAsync()
    }

    suspend fun testCloudflareDoh(): Result<Long> = withContext(Dispatchers.IO) {
        DohProxyController.testCloudflareConnection()
    }

    private val json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
    }

    private val sharedConnectionPool = ConnectionPool(8, 5, TimeUnit.MINUTES)

    val okHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .apply {
                appContext?.let { ctx ->
                    runCatching {
                        cache(Cache(File(ctx.cacheDir, "http_cache"), 25L * 1024 * 1024))
                    }
                }
            }
            .dns(DohProxyController)
            .connectionPool(sharedConnectionPool)
            .dispatcher(
                Dispatcher().apply {
                    maxRequests = 18
                    maxRequestsPerHost = 6
                }
            )
            .connectionSpecs(
                listOf(
                    ConnectionSpec.MODERN_TLS,
                    ConnectionSpec.COMPATIBLE_TLS,
                    ConnectionSpec.CLEARTEXT
                )
            )
            .addInterceptor(MirrorAndRetryInterceptor(sharedConnectionPool))
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(25, TimeUnit.SECONDS)
            .writeTimeout(15, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .build()
    }

    private val wallpapersListSerializer = ListSerializer(Wallpaper.serializer())

    @OptIn(ExperimentalSerializationApi::class)
    suspend fun fetchLatestRelease(
        url: String,
        userAgent: String = "Wallwidgy"
    ): GitHubRelease = withContext(Dispatchers.IO) {
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", userAgent)
            .header("Accept", "application/vnd.github+json")
            .build()
        okHttpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IOException("GitHub release check failed (HTTP ${response.code})")
            }
            val body = response.body ?: throw IOException("Empty response body")
            body.byteStream().use { stream ->
                json.decodeFromStream(GitHubRelease.serializer(), stream)
            }
        }
    }

    @OptIn(ExperimentalSerializationApi::class)
    suspend fun fetchIndices(
        defaultEnabled: Boolean,
        custom: Set<String>,
        enabledCustom: Set<String>,
        cacheControl: String? = null
    ): IndexFetchResult = withContext(Dispatchers.IO) {
        val targets = buildIndexTargets(defaultEnabled, custom, enabledCustom)
        if (targets.isEmpty()) return@withContext IndexFetchResult(emptyList(), hasStaleOrMissing = false)

        val results = coroutineScope {
            targets.map { (indexUrl, baseUrl) ->
                async {
                    try {
                        val reqBuilder = Request.Builder().url(indexUrl)
                        if (!cacheControl.isNullOrBlank()) {
                            reqBuilder.header("Cache-Control", cacheControl)
                        }
                        okHttpClient.newCall(reqBuilder.build()).execute().use { response ->
                            if (!response.isSuccessful) {
                                return@async Triple(emptyList<Wallpaper>(), true, "HTTP ${response.code}")
                            }
                            val body = response.body
                                ?: return@async Triple(emptyList<Wallpaper>(), true, "Empty response body")
                            val parsed = body.byteStream().use { stream ->
                                json.decodeFromStream(wallpapersListSerializer, stream)
                            }
                            val effectiveBaseUrl = if (baseUrl == null) {
                                WallpaperApi.MIRROR_BASE_URLS.firstOrNull { mirror ->
                                    mirror.toHttpUrlOrNull()?.host == response.request.url.host
                                }
                            } else {
                                baseUrl
                            }
                            val list = if (effectiveBaseUrl == null) {
                                parsed
                            } else {
                                parsed.map { it.copy(baseUrl = effectiveBaseUrl) }
                            }
                            val ageMs = System.currentTimeMillis() - response.receivedResponseAtMillis
                            val isStale = ageMs >= 300_000L
                            Triple(list, isStale, null as String?)
                        }
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        Log.w("NetworkModule", "Failed to fetch index $indexUrl", e)
                        val msg = e.message?.take(80) ?: e.javaClass.simpleName
                        Triple(emptyList<Wallpaper>(), true, "${e.javaClass.simpleName}: $msg")
                    }
                }
            }.awaitAll()
        }
        val combined = results.flatMap { it.first }.sortedByDescending { it.timestamp }
        val firstError = results.firstNotNullOfOrNull { it.third }
        IndexFetchResult(combined, results.any { it.second }, firstError)
    }
}
