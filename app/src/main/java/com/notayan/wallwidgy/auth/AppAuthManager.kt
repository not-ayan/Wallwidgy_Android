package com.notayan.wallwidgy.auth

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Build
import androidx.browser.customtabs.CustomTabColorSchemeParams
import androidx.browser.customtabs.CustomTabsIntent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.net.URLEncoder
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64

internal sealed class CallbackParseResult {
    data class AuthorizationCode(val code: String, val state: String) : CallbackParseResult()
    data class Denied(val error: String, val description: String?, val state: String?) : CallbackParseResult()
    data class Invalid(val reason: String) : CallbackParseResult()
}

internal object PkceHelper {
    private val secureRandom = SecureRandom()
    private val urlEncoder = Base64.getUrlEncoder().withoutPadding()

    fun generateCodeVerifier(): String {
        val bytes = ByteArray(32)
        secureRandom.nextBytes(bytes)
        return urlEncoder.encodeToString(bytes)
    }

    fun generateState(): String {
        val bytes = ByteArray(24)
        secureRandom.nextBytes(bytes)
        return urlEncoder.encodeToString(bytes)
    }

    fun computeS256Challenge(codeVerifier: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(codeVerifier.toByteArray(Charsets.US_ASCII))
        return urlEncoder.encodeToString(digest)
    }

    fun timingSafeEquals(a: String?, b: String?): Boolean {
        if (a == null || b == null) return false
        return MessageDigest.isEqual(a.toByteArray(Charsets.UTF_8), b.toByteArray(Charsets.UTF_8))
    }

    fun buildAuthorizationUriString(
        baseUrl: String,
        state: String,
        codeChallenge: String,
        deviceName: String,
        clientId: String = AuthConstants.CLIENT_ID,
        redirectUri: String = AuthConstants.REDIRECT_URI,
        scope: String = AuthConstants.DEFAULT_SCOPE
    ): String {
        fun enc(value: String): String = URLEncoder.encode(value, "UTF-8")
        return "${baseUrl.trimEnd('/')}/oauth/authorize" +
            "?client_id=${enc(clientId)}" +
            "&redirect_uri=${enc(redirectUri)}" +
            "&response_type=code" +
            "&scope=${enc(scope)}" +
            "&state=${enc(state)}" +
            "&code_challenge=${enc(codeChallenge)}" +
            "&code_challenge_method=S256" +
            "&device_name=${enc(deviceName)}"
    }

    fun parseCallbackParameters(
        scheme: String?,
        host: String?,
        path: String?,
        code: String?,
        state: String?,
        error: String?,
        errorDescription: String?
    ): CallbackParseResult {
        if (!scheme.equals("wallwidgy", ignoreCase = true) ||
            !host.equals("auth", ignoreCase = true) ||
            path?.startsWith("/callback") != true
        ) {
            return CallbackParseResult.Invalid("Not a Wallwidgy auth callback")
        }
        if (!error.isNullOrBlank()) {
            return CallbackParseResult.Denied(error, errorDescription, state)
        }
        if (code.isNullOrBlank() || state.isNullOrBlank()) {
            return CallbackParseResult.Invalid("Missing authorization code or state")
        }
        return CallbackParseResult.AuthorizationCode(code = code, state = state)
    }
}

object AuthConstants {
    const val BASE_URL = "https://wallwidgy.app"
    const val CLIENT_ID = "wallwidgy-android"
    const val REDIRECT_URI = "wallwidgy://auth/callback"
    const val DEFAULT_SCOPE = "profile favorites setups"
    const val MAX_SETUPS = 4
    const val PENDING_AUTH_TTL_MS = 10 * 60 * 1000L
    private const val ACCESS_EXPIRY_LEEWAY_MS = 30_000L

    internal fun needsRefresh(expiresAtMs: Long, nowMs: Long = System.currentTimeMillis()): Boolean =
        nowMs + ACCESS_EXPIRY_LEEWAY_MS >= expiresAtMs
}

internal class AppAuthManager(
    private val tokenStorage: AuthTokenStorage,
    private val httpClient: OkHttpClient,
    private val baseUrl: String = AuthConstants.BASE_URL
) {
    private val json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
        encodeDefaults = false
    }
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()
    private val refreshMutex = Mutex()
    @Volatile
    private var isHandlingCallback = false

    private val _authState = MutableStateFlow<AuthState>(
        tokenStorage.loadSession()?.let { AuthState.SignedIn(it.snapshot) } ?: AuthState.SignedOut
    )
    val authState: StateFlow<AuthState> = _authState.asStateFlow()

    fun isCallbackUri(uri: Uri?): Boolean {
        if (uri == null) return false
        return uri.scheme.equals("wallwidgy", ignoreCase = true) &&
            uri.host.equals("auth", ignoreCase = true) &&
            uri.path?.startsWith("/callback") == true
    }

    fun launchBrowserLogin(context: Context): Result<Unit> = runCatching {
        val verifier = PkceHelper.generateCodeVerifier()
        val challenge = PkceHelper.computeS256Challenge(verifier)
        val state = PkceHelper.generateState()
        val deviceName = buildDeviceLabel()

        tokenStorage.savePendingPkce(
            PendingPkceAuth(
                state = state,
                codeVerifier = verifier,
                redirectUri = AuthConstants.REDIRECT_URI,
                createdAtMs = System.currentTimeMillis()
            )
        )
        if (_authState.value !is AuthState.SignedIn) {
            _authState.value = AuthState.Authorizing
        }

        val authUriString = PkceHelper.buildAuthorizationUriString(
            baseUrl = baseUrl,
            state = state,
            codeChallenge = challenge,
            deviceName = deviceName
        )
        val authUri = Uri.parse(authUriString)

        val darkColors = CustomTabColorSchemeParams.Builder()
            .setToolbarColor(Color.parseColor("#0A0A0A"))
            .setNavigationBarColor(Color.parseColor("#0A0A0A"))
            .build()
        val customTabsIntent = CustomTabsIntent.Builder()
            .setDefaultColorSchemeParams(darkColors)
            .setShowTitle(true)
            .setShareState(CustomTabsIntent.SHARE_STATE_OFF)
            .build()
        customTabsIntent.intent.addFlags(Intent.FLAG_ACTIVITY_NO_HISTORY)

        try {
            customTabsIntent.launchUrl(context, authUri)
        } catch (_: Exception) {
            val fallbackIntent = Intent(Intent.ACTION_VIEW, authUri).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(fallbackIntent)
        }
    }.onFailure {
        if (_authState.value is AuthState.Authorizing) {
            _authState.value = AuthState.SignedOut
        }
    }

    fun cancelAuthorizingIfPending() {
        if (!isHandlingCallback && _authState.value is AuthState.Authorizing) {
            _authState.value = AuthState.SignedOut
        }
    }

    suspend fun handleAuthCallback(uri: Uri): Result<AppAccountSnapshot> =
        handleAuthCallbackParams(
            scheme = uri.scheme,
            host = uri.host,
            path = uri.path,
            code = uri.getQueryParameter("code"),
            state = uri.getQueryParameter("state"),
            error = uri.getQueryParameter("error"),
            errorDescription = uri.getQueryParameter("error_description")
        )

    internal suspend fun handleAuthCallbackParams(
        scheme: String?,
        host: String?,
        path: String?,
        code: String?,
        state: String?,
        error: String?,
        errorDescription: String?
    ): Result<AppAccountSnapshot> = withContext(Dispatchers.IO) {
        isHandlingCallback = true
        try {
            val parsed = PkceHelper.parseCallbackParameters(
                scheme = scheme,
                host = host,
                path = path,
                code = code,
                state = state,
                error = error,
                errorDescription = errorDescription
            )

            val pending = tokenStorage.loadPendingPkce()
            tokenStorage.clearPendingPkce()

            when (parsed) {
                is CallbackParseResult.Denied -> {
                    restoreSignedOutOrExisting()
                    val msg = if (parsed.error == "access_denied") {
                        "Browser sign-in canceled"
                    } else {
                        parsed.description ?: "Authorization failed (${parsed.error})"
                    }
                    Result.failure(IOException(msg))
                }
                is CallbackParseResult.Invalid -> {
                    restoreSignedOutOrExisting()
                    Result.failure(IOException(parsed.reason))
                }
                is CallbackParseResult.AuthorizationCode -> {
                    if (pending == null) {
                        restoreSignedOutOrExisting()
                        return@withContext Result.failure(IOException("No active sign-in session found"))
                    }
                    if (System.currentTimeMillis() - pending.createdAtMs > AuthConstants.PENDING_AUTH_TTL_MS) {
                        restoreSignedOutOrExisting()
                        return@withContext Result.failure(IOException("Sign-in request expired. Please try again."))
                    }
                    if (!PkceHelper.timingSafeEquals(parsed.state, pending.state)) {
                        restoreSignedOutOrExisting()
                        return@withContext Result.failure(IOException("Security state check failed. Please retry."))
                    }

                    runCatching {
                        val tokenPayload = json.encodeToString(
                            TokenCodeRequest.serializer(),
                            TokenCodeRequest(
                                grant_type = "authorization_code",
                                client_id = AuthConstants.CLIENT_ID,
                                code = parsed.code,
                                redirect_uri = pending.redirectUri,
                                code_verifier = pending.codeVerifier
                            )
                        )

                        val tokenRes = executeTokenRequest(tokenPayload)
                        val expiresAtMs = System.currentTimeMillis() + (tokenRes.expires_in * 1000L)
                        val snapshot = fetchSyncSnapshotInternal(tokenRes.access_token)
                        val persisted = PersistedAuthSession(
                            accessToken = tokenRes.access_token,
                            refreshToken = tokenRes.refresh_token,
                            accessTokenExpiresAtMs = expiresAtMs,
                            snapshot = snapshot
                        )
                        tokenStorage.saveSession(persisted)
                        _authState.value = AuthState.SignedIn(snapshot, lastSyncedAtMs = System.currentTimeMillis())
                        snapshot
                    }.onFailure {
                        restoreSignedOutOrExisting()
                    }
                }
            }
        } finally {
            isHandlingCallback = false
        }
    }

    suspend fun fetchSyncSnapshot(): Result<AppAccountSnapshot> = withContext(Dispatchers.IO) {
        updateSyncingFlag(true)
        runCatching {
            val req = Request.Builder()
                .url("${baseUrl.trimEnd('/')}/api/v1/app/sync")
                .get()
                .build()
            executeAuthorizedCall(req) { response ->
                val bodyStr = response.body?.string() ?: throw IOException("Empty sync response")
                val snapshot = json.decodeFromString(AppAccountSnapshot.serializer(), bodyStr)
                updateStoredSnapshot(snapshot)
                snapshot
            }
        }.onFailure { err ->
            setSyncError(err.message)
        }
    }

    suspend fun syncFavorites(
        favorites: List<String>,
        mode: String = "merge"
    ): Result<List<String>> = withContext(Dispatchers.IO) {
        updateSyncingFlag(true)
        runCatching {
            val payload = json.encodeToString(
                FavoritesSyncRequest.serializer(),
                FavoritesSyncRequest(favorites = favorites, mode = mode)
            )
            val req = Request.Builder()
                .url("${baseUrl.trimEnd('/')}/api/v1/app/favorites")
                .post(payload.toRequestBody(jsonMediaType))
                .build()
            executeAuthorizedCall(req) { response ->
                val bodyStr = response.body?.string() ?: throw IOException("Empty favorites response")
                val parsed = json.decodeFromString(FavoritesSyncResponse.serializer(), bodyStr)
                val current = (_authState.value as? AuthState.SignedIn)?.snapshot
                if (current != null) {
                    updateStoredSnapshot(current.copy(favorites = parsed.favorites, syncedAt = parsed.syncedAt))
                }
                parsed.favorites
            }
        }.onFailure { err ->
            setSyncError(err.message)
        }
    }

    suspend fun syncSingleFavorite(wallpaperId: String, action: String): Result<List<String>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val payload = json.encodeToString(
                    SingleFavoriteMutationRequest.serializer(),
                    SingleFavoriteMutationRequest(wallpaperId = wallpaperId, action = action)
                )
                val req = Request.Builder()
                    .url("${baseUrl.trimEnd('/')}/api/v1/app/favorites")
                    .patch(payload.toRequestBody(jsonMediaType))
                    .build()
                executeAuthorizedCall(req) { response ->
                    val bodyStr = response.body?.string() ?: throw IOException("Empty response")
                    val parsed = json.decodeFromString(FavoritesSyncResponse.serializer(), bodyStr)
                    val current = (_authState.value as? AuthState.SignedIn)?.snapshot
                    if (current != null) {
                        updateStoredSnapshot(current.copy(favorites = parsed.favorites, syncedAt = parsed.syncedAt))
                    }
                    parsed.favorites
                }
            }
        }

    suspend fun updateSetups(setups: List<AppUserSetup>): Result<List<AppUserSetup>> =
        withContext(Dispatchers.IO) {
            updateSyncingFlag(true)
            runCatching {
                val payload = json.encodeToString(
                    SetupUpdateRequest.serializer(),
                    SetupUpdateRequest(setups = setups.take(AuthConstants.MAX_SETUPS))
                )
                val req = Request.Builder()
                    .url("${baseUrl.trimEnd('/')}/api/v1/app/setups")
                    .post(payload.toRequestBody(jsonMediaType))
                    .build()
                executeAuthorizedCall(req) { response ->
                    val bodyStr = response.body?.string() ?: throw IOException("Empty setups response")
                    val parsed = json.decodeFromString(SetupsUpdateResponse.serializer(), bodyStr)
                    val current = (_authState.value as? AuthState.SignedIn)?.snapshot
                    if (current != null) {
                        updateStoredSnapshot(
                            current.copy(
                                setups = parsed.setups,
                                backdrop = parsed.backdrop ?: current.backdrop,
                                syncedAt = if (parsed.syncedAt > 0L) parsed.syncedAt else System.currentTimeMillis()
                            )
                        )
                    }
                    parsed.setups
                }
            }.onFailure { err ->
                setSyncError(err.message)
            }
        }

    suspend fun syncHiddenKeywords(keywords: List<String>): Result<List<String>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val payload = json.encodeToString(
                    HiddenKeywordsSyncRequest.serializer(),
                    HiddenKeywordsSyncRequest(hiddenKeywords = keywords)
                )
                val req = Request.Builder()
                    .url("${baseUrl.trimEnd('/')}/api/v1/app/sync")
                    .post(payload.toRequestBody(jsonMediaType))
                    .build()
                executeAuthorizedCall(req) { response ->
                    val bodyStr = response.body?.string() ?: throw IOException("Empty sync response")
                    val snapshot = json.decodeFromString(AppAccountSnapshot.serializer(), bodyStr)
                    updateStoredSnapshot(snapshot)
                    snapshot.hiddenKeywords
                }
            }
        }

    suspend fun signOut() = withContext(Dispatchers.IO) {
        val session = tokenStorage.loadSession()
        if (session != null) {
            runCatching {
                val payload = json.encodeToString(
                    RevokeTokenRequest.serializer(),
                    RevokeTokenRequest(refresh_token = session.refreshToken)
                )
                val req = Request.Builder()
                    .url("${baseUrl.trimEnd('/')}/api/app-auth/revoke")
                    .post(payload.toRequestBody(jsonMediaType))
                    .build()
                httpClient.newCall(req).execute().close()
            }
        }
        tokenStorage.clearSession()
        tokenStorage.clearPendingPkce()
        _authState.value = AuthState.SignedOut
    }

    /**
     * General-purpose authenticated GET/POST helper so future app endpoints share token refresh & revocation cleanly.
     */
    suspend fun <T> executeAuthorizedCall(
        baseRequest: Request,
        parser: (okhttp3.Response) -> T
    ): T {
        val initialToken = getValidAccessToken(forceRefresh = false)
            ?: throw IOException("Not signed in")
        val firstReq = baseRequest.newBuilder()
            .header("Authorization", "Bearer $initialToken")
            .build()

        httpClient.newCall(firstReq).execute().use { res ->
            if (res.code != 401) {
                if (!res.isSuccessful) {
                    throw IOException(extractServerError(res))
                }
                return parser(res)
            }
        }

        // Token expired or revoked server-side: try one refresh under mutex before signing out
        val refreshedToken = getValidAccessToken(forceRefresh = true)
            ?: throw IOException("Session expired. Please sign in again.")
        val retryReq = baseRequest.newBuilder()
            .header("Authorization", "Bearer $refreshedToken")
            .build()

        httpClient.newCall(retryReq).execute().use { retryRes ->
            if (retryRes.code == 401) {
                tokenStorage.clearSession()
                _authState.value = AuthState.SignedOut
                throw IOException("Session revoked. Please sign in again.")
            }
            if (!retryRes.isSuccessful) {
                throw IOException(extractServerError(retryRes))
            }
            return parser(retryRes)
        }
    }

    val apiBaseUrl: String
        get() = baseUrl.trimEnd('/')

    suspend fun getAccessTokenForMedia(): String? = getValidAccessToken(forceRefresh = false)

    private suspend fun getValidAccessToken(forceRefresh: Boolean): String? = refreshMutex.withLock {
        val stored = tokenStorage.loadSession() ?: return null
        if (!forceRefresh && !AuthConstants.needsRefresh(stored.accessTokenExpiresAtMs)) {
            return stored.accessToken
        }

        return try {
            val payload = json.encodeToString(
                RefreshTokenRequest.serializer(),
                RefreshTokenRequest(
                    grant_type = "refresh_token",
                    client_id = AuthConstants.CLIENT_ID,
                    refresh_token = stored.refreshToken
                )
            )
            val refreshed = executeTokenRequest(payload)
            val updated = stored.copy(
                accessToken = refreshed.access_token,
                refreshToken = refreshed.refresh_token,
                accessTokenExpiresAtMs = System.currentTimeMillis() + (refreshed.expires_in * 1000L)
            )
            tokenStorage.saveSession(updated)
            updated.accessToken
        } catch (err: AuthHttpException) {
            if (err.code == 401 || err.code == 400) {
                tokenStorage.clearSession()
                _authState.value = AuthState.SignedOut
            }
            null
        }
    }

    private fun executeTokenRequest(jsonPayload: String): AppTokenResponse {
        val request = Request.Builder()
            .url("${baseUrl.trimEnd('/')}/api/app-auth/token")
            .post(jsonPayload.toRequestBody(jsonMediaType))
            .build()
        httpClient.newCall(request).execute().use { response ->
            val bodyStr = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                val msg = runCatching {
                    val parsed = json.decodeFromString(OAuthErrorResponse.serializer(), bodyStr)
                    parsed.error_description?.takeIf { it.isNotBlank() }
                        ?: parsed.error?.takeIf { it.isNotBlank() }
                }.getOrNull() ?: "Token request failed (HTTP ${response.code})"
                throw AuthHttpException(response.code, msg)
            }
            return json.decodeFromString(AppTokenResponse.serializer(), bodyStr)
        }
    }

    private fun fetchSyncSnapshotInternal(accessToken: String): AppAccountSnapshot {
        val req = Request.Builder()
            .url("${baseUrl.trimEnd('/')}/api/v1/app/sync")
            .header("Authorization", "Bearer $accessToken")
            .get()
            .build()
        httpClient.newCall(req).execute().use { response ->
            if (!response.isSuccessful) {
                throw IOException(extractServerError(response))
            }
            val bodyStr = response.body?.string() ?: throw IOException("Empty sync response")
            return json.decodeFromString(AppAccountSnapshot.serializer(), bodyStr)
        }
    }

    private fun extractServerError(response: okhttp3.Response): String {
        val bodyStr = runCatching { response.body?.string().orEmpty() }.getOrDefault("")
        val serverMsg = runCatching {
            val parsed = json.decodeFromString(OAuthErrorResponse.serializer(), bodyStr)
            parsed.error_description?.takeIf { it.isNotBlank() }
                ?: parsed.message?.takeIf { it.isNotBlank() }
                ?: parsed.error?.takeIf { it.isNotBlank() }
        }.getOrNull()
        return serverMsg ?: "Request failed (HTTP ${response.code})"
    }

    private fun updateStoredSnapshot(snapshot: AppAccountSnapshot) {
        val stored = tokenStorage.loadSession()
        if (stored != null) {
            tokenStorage.saveSession(stored.copy(snapshot = snapshot))
        }
        _authState.value = AuthState.SignedIn(
            snapshot = snapshot,
            isSyncing = false,
            lastSyncedAtMs = System.currentTimeMillis(),
            syncError = null
        )
    }

    private fun updateSyncingFlag(syncing: Boolean) {
        val current = _authState.value
        if (current is AuthState.SignedIn) {
            _authState.value = current.copy(isSyncing = syncing, syncError = if (syncing) null else current.syncError)
        }
    }

    private fun setSyncError(message: String?) {
        val current = _authState.value
        if (current is AuthState.SignedIn) {
            _authState.value = current.copy(isSyncing = false, syncError = message ?: "Sync failed")
        }
    }

    private fun restoreSignedOutOrExisting() {
        val existing = tokenStorage.loadSession()
        _authState.value = existing?.let { AuthState.SignedIn(it.snapshot) } ?: AuthState.SignedOut
    }

    private fun buildDeviceLabel(): String {
        val manufacturer = Build.MANUFACTURER?.trim().orEmpty()
        val model = Build.MODEL?.trim().orEmpty()
        val combined = when {
            model.isBlank() -> "Android Device"
            manufacturer.isNotBlank() && model.startsWith(manufacturer, ignoreCase = true) -> model
            manufacturer.isNotBlank() -> "$manufacturer $model"
            else -> model
        }
        return combined.take(48)
    }

    private class AuthHttpException(val code: Int, message: String) : IOException(message)
}
