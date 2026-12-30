package com.notayan.wallwidgy.auth

import androidx.compose.runtime.Immutable
import kotlinx.serialization.Serializable

@Serializable
data class AppTokenResponse(
    val access_token: String,
    val token_type: String = "Bearer",
    val expires_in: Long = 900L,
    val refresh_token: String,
    val scope: String = "",
    val session_id: String = ""
)

@Immutable
@Serializable
data class AppUserProfile(
    val id: String,
    val username: String? = null,
    val displayName: String = "Curator",
    val email: String? = null,
    val imageUrl: String = "",
    val createdAt: Long = 0L,
    val isAdmin: Boolean = false
)

@Immutable
@Serializable
data class AppSetupWallpaper(
    val id: String? = null,
    val name: String? = null,
    val previewUrl: String,
    val downloadUrl: String? = null
)

@Immutable
@Serializable
data class AppUserSetup(
    val id: String,
    val name: String,
    val homescreen: AppSetupWallpaper? = null,
    val lockscreen: AppSetupWallpaper? = null
)

@Immutable
@Serializable
data class AppSessionSummary(
    val id: String,
    val clientId: String,
    val deviceName: String = "Android Device",
    val scopes: List<String> = emptyList()
)

@Immutable
@Serializable
data class AppAccountSnapshot(
    val user: AppUserProfile,
    val backdrop: String? = null,
    val favorites: List<String> = emptyList(),
    val setups: List<AppUserSetup> = emptyList(),
    val hiddenKeywords: List<String> = emptyList(),
    val syncedAt: Long = 0L,
    val session: AppSessionSummary? = null
)

@Serializable
internal data class PersistedAuthSession(
    val accessToken: String,
    val refreshToken: String,
    val accessTokenExpiresAtMs: Long,
    val snapshot: AppAccountSnapshot
)

@Serializable
data class PendingPkceAuth(
    val state: String,
    val codeVerifier: String,
    val redirectUri: String,
    val createdAtMs: Long
)

@Serializable
internal data class FavoritesSyncRequest(
    val favorites: List<String>,
    val mode: String = "merge"
)

@Serializable
internal data class FavoritesSyncResponse(
    val success: Boolean = false,
    val favorites: List<String> = emptyList(),
    val syncedAt: Long = 0L
)

@Serializable
internal data class SingleFavoriteMutationRequest(
    val wallpaperId: String,
    val action: String
)

@Serializable
internal data class SetupUpdateRequest(
    val setups: List<AppUserSetup>? = null,
    val backdrop: String? = null
)

@Serializable
internal data class HiddenKeywordsSyncRequest(
    val hiddenKeywords: List<String>
)

@Serializable
internal data class SetupsUpdateResponse(
    val success: Boolean = false,
    val setups: List<AppUserSetup> = emptyList(),
    val backdrop: String? = null,
    val syncedAt: Long = 0L
)

@Serializable
internal data class TokenCodeRequest(
    val grant_type: String,
    val client_id: String,
    val code: String,
    val redirect_uri: String,
    val code_verifier: String
)

@Serializable
internal data class RefreshTokenRequest(
    val grant_type: String,
    val client_id: String,
    val refresh_token: String
)

@Serializable
internal data class RevokeTokenRequest(
    val refresh_token: String
)

@Serializable
internal data class OAuthErrorResponse(
    val error: String? = null,
    val error_description: String? = null,
    val message: String? = null
)

sealed class AuthState {
    object SignedOut : AuthState()
    object Authorizing : AuthState()
    data class SignedIn(
        val snapshot: AppAccountSnapshot,
        val isSyncing: Boolean = false,
        val lastSyncedAtMs: Long = snapshot.syncedAt,
        val syncError: String? = null
    ) : AuthState()
}
