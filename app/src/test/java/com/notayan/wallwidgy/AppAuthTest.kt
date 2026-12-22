package com.notayan.wallwidgy

import com.notayan.wallwidgy.auth.AppAccountSnapshot
import com.notayan.wallwidgy.auth.AppAuthManager
import com.notayan.wallwidgy.auth.AppUserProfile
import com.notayan.wallwidgy.auth.AuthConstants
import com.notayan.wallwidgy.auth.AuthState
import com.notayan.wallwidgy.auth.AuthTokenStorage
import com.notayan.wallwidgy.auth.CallbackParseResult
import com.notayan.wallwidgy.auth.PendingPkceAuth
import com.notayan.wallwidgy.auth.PersistedAuthSession
import com.notayan.wallwidgy.auth.PkceHelper
import com.notayan.wallwidgy.data.Wallpaper
import com.notayan.wallwidgy.ui.viewmodel.reconcileCloudFavoritesToLocal
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import okio.Buffer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.URI

private class InMemoryAuthTokenStore(
    initialSession: PersistedAuthSession? = null,
    initialPending: PendingPkceAuth? = null
) : AuthTokenStorage {
    var session: PersistedAuthSession? = initialSession
    var pending: PendingPkceAuth? = initialPending

    override fun loadSession(): PersistedAuthSession? = session
    override fun saveSession(session: PersistedAuthSession) { this.session = session }
    override fun clearSession() { session = null }
    override fun loadPendingPkce(): PendingPkceAuth? = pending
    override fun savePendingPkce(pending: PendingPkceAuth) { this.pending = pending }
    override fun clearPendingPkce() { pending = null }
}

private fun jsonHttpResponse(
    request: okhttp3.Request,
    code: Int,
    bodyJson: String
): Response = Response.Builder()
    .request(request)
    .protocol(Protocol.HTTP_1_1)
    .code(code)
    .message(if (code in 200..299) "OK" else "Error")
    .body(bodyJson.toResponseBody("application/json; charset=utf-8".toMediaType()))
    .build()

class AppAuthTest {
    @Test
    fun pkceChallengeMatchesRfc7636Vector() {
        val verifier = "dBjftJeZ4CVP-mB92K27uhbUJU1p1r_wW1gFWFOEjXk"
        val expectedChallenge = "E9Melhoa2OwvFrEMTJguCHaoeK1t8URWbuGJSstw-cM"
        assertEquals(expectedChallenge, PkceHelper.computeS256Challenge(verifier))
    }

    @Test
    fun generatedVerifierAndStateHaveUrlSafeEntropy() {
        val v1 = PkceHelper.generateCodeVerifier()
        val v2 = PkceHelper.generateCodeVerifier()
        val s1 = PkceHelper.generateState()
        val s2 = PkceHelper.generateState()

        assertTrue(v1.length in 43..128)
        assertNotEquals(v1, v2)
        assertTrue(s1.length >= 32)
        assertNotEquals(s1, s2)
        assertFalse(v1.contains('='))
        assertFalse(v1.contains('+'))
        assertFalse(v1.contains('/'))
    }

    @Test
    fun timingSafeEqualsComparesByteArraysAccurately() {
        assertTrue(PkceHelper.timingSafeEquals("state_123", "state_123"))
        assertFalse(PkceHelper.timingSafeEquals("state_123", "state_124"))
        assertFalse(PkceHelper.timingSafeEquals("state_123", "state_12"))
        assertFalse(PkceHelper.timingSafeEquals("state_123", null))
        assertFalse(PkceHelper.timingSafeEquals(null, "state_123"))
    }

    @Test
    fun buildAuthorizationUriEncodesRequiredPkceParameters() {
        val uriString = PkceHelper.buildAuthorizationUriString(
            baseUrl = "https://wallwidgy.app/",
            state = "st_abc",
            codeChallenge = "ch_xyz",
            deviceName = "Pixel 9 Pro"
        )
        val uri = URI(uriString)
        assertEquals("https", uri.scheme)
        assertEquals("wallwidgy.app", uri.host)
        assertEquals("/oauth/authorize", uri.path)
        assertTrue(uri.rawQuery.contains("client_id=wallwidgy-android"))
        assertTrue(uri.rawQuery.contains("response_type=code"))
        assertTrue(uri.rawQuery.contains("code_challenge_method=S256"))
        assertTrue(uri.rawQuery.contains("code_challenge=ch_xyz"))
        assertTrue(uri.rawQuery.contains("state=st_abc"))
        assertTrue(uri.rawQuery.contains("device_name=Pixel+9+Pro"))
    }

    @Test
    fun parseCallbackParametersDistinguishesCodeDeniedAndInvalid() {
        val ok = PkceHelper.parseCallbackParameters(
            scheme = "wallwidgy",
            host = "auth",
            path = "/callback",
            code = "wwc_code",
            state = "st_1",
            error = null,
            errorDescription = null
        )
        assertEquals(CallbackParseResult.AuthorizationCode("wwc_code", "st_1"), ok)

        val denied = PkceHelper.parseCallbackParameters(
            scheme = "wallwidgy",
            host = "auth",
            path = "/callback",
            code = null,
            state = "st_1",
            error = "access_denied",
            errorDescription = "User canceled"
        )
        assertTrue(denied is CallbackParseResult.Denied)
        assertEquals("access_denied", (denied as CallbackParseResult.Denied).error)

        val wrongHost = PkceHelper.parseCallbackParameters(
            scheme = "wallwidgy",
            host = "other",
            path = "/callback",
            code = "wwc_code",
            state = "st_1",
            error = null,
            errorDescription = null
        )
        assertTrue(wrongHost is CallbackParseResult.Invalid)

        val missingState = PkceHelper.parseCallbackParameters(
            scheme = "wallwidgy",
            host = "auth",
            path = "/callback",
            code = "wwc_code",
            state = "",
            error = null,
            errorDescription = null
        )
        assertTrue(missingState is CallbackParseResult.Invalid)
    }

    @Test
    fun accessTokenNeedsRefreshWithinLeewayWindow() {
        val now = 1_000_000L
        assertFalse(AuthConstants.needsRefresh(expiresAtMs = now + 60_000L, nowMs = now))
        assertTrue(AuthConstants.needsRefresh(expiresAtMs = now + 20_000L, nowMs = now))
        assertTrue(AuthConstants.needsRefresh(expiresAtMs = now - 5_000L, nowMs = now))
    }

    @Test
    fun reconcileCloudFavoritesMapsWebExtensionsToAndroidFilenames() {
        val catalog = listOf(
            Wallpaper(fileName = "sakura_night", fileCacheName = "sakura_night.webp", fileMainName = "sakura_night.png"),
            Wallpaper(fileName = "Alpine-Peak", fileCacheName = "Alpine-Peak.webp", fileMainName = "Alpine-Peak.png")
        )
        val cloudIds = listOf("sakura_night.png", "alpine-peak.webp", "sakura_night", "future_wall_01.png", "  ")

        val reconciled = reconcileCloudFavoritesToLocal(cloudIds, catalog)
        assertEquals(setOf("sakura_night", "Alpine-Peak", "future_wall_01.png"), reconciled)
    }

    @Test
    fun appAuthManagerExchangesCodeAndPersistsVerifiedSession() = runBlocking {
        val verifier = PkceHelper.generateCodeVerifier()
        val expectedChallenge = PkceHelper.computeS256Challenge(verifier)
        val expectedState = "state_csrf_123456"
        val store = InMemoryAuthTokenStore(
            initialPending = PendingPkceAuth(
                state = expectedState,
                codeVerifier = verifier,
                redirectUri = AuthConstants.REDIRECT_URI,
                createdAtMs = System.currentTimeMillis()
            )
        )

        var observedChallenge: String? = null
        val client = OkHttpClient.Builder()
            .addInterceptor { chain ->
                val req = chain.request()
                val buf = Buffer()
                req.body?.writeTo(buf)
                val bodyStr = buf.readUtf8()

                when (req.url.encodedPath) {
                    "/api/app-auth/token" -> {
                        val reqJson = Json.parseToJsonElement(bodyStr).jsonObject
                        assertEquals("authorization_code", reqJson["grant_type"]?.jsonPrimitive?.content)
                        assertEquals("wwc_valid_code", reqJson["code"]?.jsonPrimitive?.content)
                        val verifierSent = reqJson["code_verifier"]?.jsonPrimitive?.content.orEmpty()
                        observedChallenge = PkceHelper.computeS256Challenge(verifierSent)
                        jsonHttpResponse(
                            req,
                            200,
                            """{"access_token":"jwt_1","token_type":"Bearer","expires_in":900,"refresh_token":"wwr_1","scope":"profile favorites setups","session_id":"wws_1"}"""
                        )
                    }
                    "/api/v1/app/sync" -> {
                        assertEquals("Bearer jwt_1", req.header("Authorization"))
                        jsonHttpResponse(
                            req,
                            200,
                            """{"user":{"id":"user_1","username":"ayan","displayName":"Ayan"},"favorites":["sakura.png"],"setups":[],"syncedAt":1700000000000}"""
                        )
                    }
                    else -> error("Unexpected path ${req.url.encodedPath}")
                }
            }
            .build()

        val manager = AppAuthManager(store, client, baseUrl = "https://wallwidgy.app")
        val res = manager.handleAuthCallbackParams(
            scheme = "wallwidgy",
            host = "auth",
            path = "/callback",
            code = "wwc_valid_code",
            state = expectedState,
            error = null,
            errorDescription = null
        )

        assertTrue(res.isSuccess)
        assertEquals(expectedChallenge, observedChallenge)
        assertNull(store.pending)
        assertNotNull(store.session)
        assertEquals("wwr_1", store.session?.refreshToken)
        assertTrue(manager.authState.value is AuthState.SignedIn)
        assertEquals("ayan", (manager.authState.value as AuthState.SignedIn).snapshot.user.username)
    }

    @Test
    fun appAuthManagerRejectsCsrfStateMismatchWithoutNetworkCall() = runBlocking {
        var networkCalled = false
        val store = InMemoryAuthTokenStore(
            initialPending = PendingPkceAuth(
                state = "expected_state_123456",
                codeVerifier = PkceHelper.generateCodeVerifier(),
                redirectUri = AuthConstants.REDIRECT_URI,
                createdAtMs = System.currentTimeMillis()
            )
        )
        val client = OkHttpClient.Builder()
            .addInterceptor {
                networkCalled = true
                error("Network must not be called on state mismatch")
            }
            .build()

        val manager = AppAuthManager(store, client, baseUrl = "https://wallwidgy.app")
        val res = manager.handleAuthCallbackParams(
            scheme = "wallwidgy",
            host = "auth",
            path = "/callback",
            code = "wwc_code",
            state = "tampered_state_999999",
            error = null,
            errorDescription = null
        )

        assertTrue(res.isFailure)
        assertFalse(networkCalled)
        assertNull(store.pending)
        assertEquals(AuthState.SignedOut, manager.authState.value)
    }

    @Test
    fun appAuthManagerRotatesRefreshTokenOn401AndSignsOutOnRevocation() = runBlocking {
        val snapshot = AppAccountSnapshot(
            user = AppUserProfile(id = "user_1", username = "ayan", displayName = "Ayan")
        )
        val store = InMemoryAuthTokenStore(
            initialSession = PersistedAuthSession(
                accessToken = "expired_jwt",
                refreshToken = "wwr_initial",
                accessTokenExpiresAtMs = System.currentTimeMillis() + 600_000L,
                snapshot = snapshot
            )
        )

        var revokeRequested = false
        var syncAttempt = 0
        val client = OkHttpClient.Builder()
            .addInterceptor { chain ->
                val req = chain.request()
                val buf = Buffer()
                req.body?.writeTo(buf)
                val bodyStr = buf.readUtf8()

                when (req.url.encodedPath) {
                    "/api/v1/app/sync" -> {
                        syncAttempt++
                        val auth = req.header("Authorization")
                        if (auth == "Bearer expired_jwt") {
                            jsonHttpResponse(req, 401, """{"error":"token_expired"}""")
                        } else if (auth == "Bearer rotated_jwt" && syncAttempt == 2) {
                            jsonHttpResponse(
                                req,
                                200,
                                """{"user":{"id":"user_1","username":"ayan","displayName":"Ayan"},"favorites":["wall_a.png"],"setups":[],"syncedAt":1700000000000}"""
                            )
                        } else {
                            jsonHttpResponse(req, 401, """{"error":"session_revoked"}""")
                        }
                    }
                    "/api/app-auth/token" -> {
                        val reqJson = Json.parseToJsonElement(bodyStr).jsonObject
                        if (reqJson["refresh_token"]?.jsonPrimitive?.content == "wwr_initial") {
                            jsonHttpResponse(
                                req,
                                200,
                                """{"access_token":"rotated_jwt","token_type":"Bearer","expires_in":900,"refresh_token":"wwr_rotated","scope":"profile favorites setups","session_id":"wws_1"}"""
                            )
                        } else {
                            jsonHttpResponse(req, 401, """{"error":"session_revoked"}""")
                        }
                    }
                    "/api/app-auth/revoke" -> {
                        val reqJson = Json.parseToJsonElement(bodyStr).jsonObject
                        revokeRequested = reqJson["refresh_token"]?.jsonPrimitive?.content == "wwr_rotated"
                        jsonHttpResponse(req, 200, """{"revoked":true}""")
                    }
                    else -> error("Unexpected path ${req.url.encodedPath}")
                }
            }
            .build()

        val manager = AppAuthManager(store, client, baseUrl = "https://wallwidgy.app")
        // First sync gets 401 -> rotates refresh token -> succeeds on retry
        val synced = manager.fetchSyncSnapshot()
        assertTrue(synced.isSuccess)
        assertEquals("rotated_jwt", store.session?.accessToken)
        assertEquals("wwr_rotated", store.session?.refreshToken)

        // Sign out revokes current rotated refresh token cleanly
        manager.signOut()
        assertTrue(revokeRequested)
        assertNull(store.session)
        assertEquals(AuthState.SignedOut, manager.authState.value)
    }

    @Test
    fun appAuthManagerClearsSessionWhenRefreshEndpointRejectsWith401() = runBlocking {
        val snapshot = AppAccountSnapshot(
            user = AppUserProfile(id = "user_1", username = "ayan", displayName = "Ayan")
        )
        val store = InMemoryAuthTokenStore(
            initialSession = PersistedAuthSession(
                accessToken = "old_jwt",
                refreshToken = "wwr_revoked",
                accessTokenExpiresAtMs = System.currentTimeMillis() + 600_000L,
                snapshot = snapshot
            )
        )

        val client = OkHttpClient.Builder()
            .addInterceptor { chain ->
                val req = chain.request()
                when (req.url.encodedPath) {
                    "/api/v1/app/sync" -> jsonHttpResponse(req, 401, """{"error":"session_revoked"}""")
                    "/api/app-auth/token" -> jsonHttpResponse(req, 401, """{"error":"session_revoked","error_description":"Revoked on web"}""")
                    else -> error("Unexpected path ${req.url.encodedPath}")
                }
            }
            .build()

        val manager = AppAuthManager(store, client, baseUrl = "https://wallwidgy.app")
        val res = manager.fetchSyncSnapshot()
        assertTrue(res.isFailure)
        assertNull(store.session)
        assertEquals(AuthState.SignedOut, manager.authState.value)
    }
}
