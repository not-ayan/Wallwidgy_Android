package com.notayan.wallwidgy.ui.screens

import android.app.WallpaperManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.text.format.DateUtils
import android.widget.Toast
import androidx.browser.customtabs.CustomTabColorSchemeParams
import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.size.Precision
import com.notayan.wallwidgy.auth.AppAccountSnapshot
import com.notayan.wallwidgy.auth.AppSetupWallpaper
import com.notayan.wallwidgy.auth.AppUserSetup
import com.notayan.wallwidgy.auth.AuthConstants
import com.notayan.wallwidgy.auth.AuthState
import com.notayan.wallwidgy.data.Wallpaper
import com.notayan.wallwidgy.ui.components.VerticalLazyListScrollbar
import com.notayan.wallwidgy.ui.components.WallCircleIconButton
import com.notayan.wallwidgy.ui.components.WallHairlineCard
import com.notayan.wallwidgy.ui.components.WallHairlineDivider
import com.notayan.wallwidgy.ui.components.WallPrimaryPillButton
import com.notayan.wallwidgy.ui.components.WallRadius
import com.notayan.wallwidgy.ui.components.WallSecondaryPillButton
import com.notayan.wallwidgy.ui.components.WallSectionHeading
import com.notayan.wallwidgy.ui.components.rememberWallLayout
import com.notayan.wallwidgy.ui.icons.OpenInNew
import com.notayan.wallwidgy.ui.icons.Shield
import com.notayan.wallwidgy.ui.icons.WallIcons
import com.notayan.wallwidgy.ui.icons.Wallpaper as WallpaperIcon
import com.notayan.wallwidgy.ui.theme.WallTheme
import com.notayan.wallwidgy.ui.theme.tabular
import com.notayan.wallwidgy.ui.viewmodel.WallpaperViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val DEFAULT_PROFILE_BACKDROP =
    "https://cdn.jsdelivr.net/gh/not-ayan/storage@main/cache/monochrome-mountain-landscape.webp"

@Composable
fun ProfileScreen(
    viewModel: WallpaperViewModel,
    onBack: () -> Unit,
    onOpenCommunity: () -> Unit = {},
    onOpenAdminModeration: () -> Unit = {},
    onWallpaperClick: (Wallpaper) -> Unit
) {
    val tokens = WallTheme.tokens
    val context = LocalContext.current
    val layout = rememberWallLayout()
    val authState by viewModel.authState.collectAsState()
    val localFavorites by viewModel.favorites.collectAsState()
    val applyingSlotId by viewModel.applyingSetupSlotId.collectAsState()

    val navBottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val listState = rememberLazyListState()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(tokens.bg),
        contentAlignment = Alignment.TopCenter
    ) {
        when (val state = authState) {
            AuthState.SignedOut, AuthState.Authorizing -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 640.dp)
                        .statusBarsPadding()
                        .padding(horizontal = layout.horizontalPadding, vertical = 16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        WallCircleIconButton(
                            icon = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = "Back",
                            onClick = onBack
                        )
                        Text(
                            text = "Profile",
                            style = MaterialTheme.typography.titleLarge,
                            color = tokens.textPrimary
                        )
                    }

                    Spacer(Modifier.height(24.dp))

                    WallHairlineCard(contentPadding = PaddingValues(16.dp)) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            horizontalAlignment = Alignment.Start
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(WallRadius.control))
                                    .background(tokens.control)
                                    .border(1.dp, tokens.border, RoundedCornerShape(WallRadius.control)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Person,
                                    contentDescription = null,
                                    tint = tokens.textSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = "Sign in with WallWidgy",
                                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Medium),
                                    color = tokens.textPrimary
                                )
                                Text(
                                    text = "Authorize this phone in your browser to sync favorites and setups",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = tokens.textSecondary
                                )
                            }

                            WallPrimaryPillButton(
                                text = if (state is AuthState.Authorizing) "Waiting for browser" else "Continue in browser",
                                icon = Icons.AutoMirrored.Outlined.OpenInNew,
                                enabled = state !is AuthState.Authorizing,
                                onClick = { viewModel.startBrowserLogin(context) },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }

            is AuthState.SignedIn -> {
                val snapshot = state.snapshot
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 760.dp),
                    contentPadding = PaddingValues(bottom = navBottomInset + 32.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    item(key = "hero") {
                        ProfileBackdropHero(
                            snapshot = snapshot,
                            horizontalPadding = layout.horizontalPadding,
                            onBack = onBack,
                            onOpenWebProfile = { openWebUrl(context, "${AuthConstants.BASE_URL}/profile") }
                        )
                    }

                    item(key = "sync_overview") {
                        Column(modifier = Modifier.padding(horizontal = layout.horizontalPadding)) {
                            SyncOverviewCard(
                                state = state,
                                localFavoritesCount = localFavorites.size,
                                onSyncNow = { viewModel.syncAccountNow(mergeLocal = true, silent = false) }
                            )
                        }
                    }

                    item(key = "setups_heading") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = layout.horizontalPadding),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            WallSectionHeading(title = "Synced setups")
                            WallSecondaryPillButton(
                                text = "Edit on web",
                                icon = Icons.AutoMirrored.Outlined.OpenInNew,
                                onClick = { openWebUrl(context, "${AuthConstants.BASE_URL}/profile") }
                            )
                        }
                    }

                    if (snapshot.setups.isEmpty()) {
                        item(key = "setups_empty") {
                            Box(modifier = Modifier.padding(horizontal = layout.horizontalPadding)) {
                                WallHairlineCard(contentPadding = PaddingValues(16.dp)) {
                                    Text(
                                        text = "No phone setups saved",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = tokens.textPrimary
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = "Create homescreen and lockscreen pairings on wallwidgy.app/profile, then tap Sync",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = tokens.textSecondary
                                    )
                                }
                            }
                        }
                    } else {
                        items(snapshot.setups, key = { it.id }) { setup ->
                            Box(modifier = Modifier.padding(horizontal = layout.horizontalPadding)) {
                                SyncedSetupCard(
                                    setup = setup,
                                    applyingSlotId = applyingSlotId,
                                    onInspectSlot = { slot ->
                                        val matched = viewModel.findWallpaperForSetupSlot(
                                            id = slot.id,
                                            name = slot.name,
                                            previewUrl = slot.previewUrl
                                        )
                                        if (matched != null) {
                                            onWallpaperClick(matched)
                                        } else {
                                            Toast.makeText(
                                                context,
                                                "External wallpaper — apply from this setup",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                    },
                                    onApplySlot = { slotKey, slot, flags ->
                                        val url = slot.downloadUrl ?: slot.previewUrl
                                        viewModel.applySetupWallpaper(context, slotKey, url, flags)
                                    },
                                    onApplyBoth = {
                                        val home = setup.homescreen
                                        val lock = setup.lockscreen
                                        if (home != null && lock != null) {
                                            viewModel.applySetupPair(
                                                context = context,
                                                setupKey = "${setup.id}_both",
                                                homeUrl = home.downloadUrl ?: home.previewUrl,
                                                lockUrl = lock.downloadUrl ?: lock.previewUrl
                                            )
                                        }
                                    }
                                )
                            }
                        }
                    }

                    item(key = "community_section") {
                        Column(
                            modifier = Modifier.padding(horizontal = layout.horizontalPadding),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            WallSectionHeading(title = "Community")
                            WallHairlineCard(contentPadding = PaddingValues(16.dp)) {
                                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(36.dp)
                                                .clip(RoundedCornerShape(WallRadius.chip))
                                                .background(tokens.control)
                                                .border(1.dp, tokens.border, RoundedCornerShape(WallRadius.chip)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = WallIcons.Users,
                                                contentDescription = null,
                                                tint = tokens.textSecondary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "Member gallery",
                                                style = MaterialTheme.typography.titleSmall,
                                                color = tokens.textPrimary
                                            )
                                            Text(
                                                text = "Browse community uploads or share your own wallpapers",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = tokens.textSecondary
                                            )
                                        }
                                    }
                                    WallSecondaryPillButton(
                                        text = "Open community",
                                        icon = WallIcons.Users,
                                        onClick = onOpenCommunity,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }

                            if (snapshot.user.isAdmin) {
                                WallHairlineCard(contentPadding = PaddingValues(16.dp)) {
                                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(36.dp)
                                                    .clip(RoundedCornerShape(WallRadius.chip))
                                                    .background(tokens.control)
                                                    .border(1.dp, tokens.border, RoundedCornerShape(WallRadius.chip)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Outlined.Shield,
                                                    contentDescription = null,
                                                    tint = tokens.accent,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = "Owner moderation",
                                                    style = MaterialTheme.typography.titleSmall,
                                                    color = tokens.textPrimary
                                                )
                                                Text(
                                                    text = "Review pending uploads, edit metadata, and handle reports",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = tokens.textSecondary
                                                )
                                            }
                                        }
                                        WallPrimaryPillButton(
                                            text = "Moderation queue",
                                            icon = Icons.Outlined.Shield,
                                            onClick = onOpenAdminModeration,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                }
                            }
                        }
                    }

                    item(key = "session_footer") {
                        Column(
                            modifier = Modifier.padding(horizontal = layout.horizontalPadding),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            WallSectionHeading(title = "Authorized session")
                            WallHairlineCard(contentPadding = PaddingValues(16.dp)) {
                                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(36.dp)
                                                .clip(RoundedCornerShape(WallRadius.chip))
                                                .background(tokens.control)
                                                .border(1.dp, tokens.border, RoundedCornerShape(WallRadius.chip)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Shield,
                                                contentDescription = null,
                                                tint = tokens.textSecondary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = snapshot.session?.deviceName ?: "Android Device",
                                                style = MaterialTheme.typography.titleSmall,
                                                color = tokens.textPrimary
                                            )
                                            Text(
                                                text = (snapshot.session?.scopes ?: listOf("profile", "favorites", "setups")).joinToString(", "),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = tokens.textSecondary
                                            )
                                        }
                                    }

                                    WallHairlineDivider()

                                    OutlinedButton(
                                        onClick = { viewModel.signOutAccount() },
                                        shape = RoundedCornerShape(WallRadius.pill),
                                        border = BorderStroke(1.dp, tokens.danger.copy(alpha = 0.45f)),
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = tokens.danger),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .defaultMinSize(minHeight = 44.dp)
                                    ) {
                                        Text(
                                            text = "Sign out of this device",
                                            style = MaterialTheme.typography.labelLarge
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                VerticalLazyListScrollbar(
                    listState = listState,
                    bottomPadding = navBottomInset + 16.dp
                )
            }
        }
    }
}

@Composable
private fun ProfileBackdropHero(
    snapshot: AppAccountSnapshot,
    horizontalPadding: Dp,
    onBack: () -> Unit,
    onOpenWebProfile: () -> Unit
) {
    val tokens = WallTheme.tokens
    val context = LocalContext.current
    val backdropUrl = snapshot.backdrop?.takeIf { it.isNotBlank() } ?: DEFAULT_PROFILE_BACKDROP
    val backdropReq = remember(backdropUrl, context) {
        ImageRequest.Builder(context)
            .data(backdropUrl)
            .size(1080, 640)
            .precision(Precision.INEXACT)
            .bitmapConfig(Bitmap.Config.RGB_565)
            .crossfade(180)
            .build()
    }
    val avatarReq = remember(snapshot.user.imageUrl, context) {
        ImageRequest.Builder(context)
            .data(snapshot.user.imageUrl)
            .size(256, 256)
            .precision(Precision.INEXACT)
            .crossfade(140)
            .build()
    }
    val memberSince = remember(snapshot.user.createdAt) {
        if (snapshot.user.createdAt > 0L) {
            SimpleDateFormat("MMM yyyy", Locale.US).format(Date(snapshot.user.createdAt))
        } else {
            null
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(240.dp)
    ) {
        AsyncImage(
            model = backdropReq,
            contentDescription = "Profile backdrop",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to Color.Black.copy(alpha = 0.28f),
                        0.48f to tokens.bg.copy(alpha = 0.62f),
                        1.0f to tokens.bg
                    )
                )
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = horizontalPadding, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            WallCircleIconButton(
                icon = Icons.AutoMirrored.Outlined.ArrowBack,
                contentDescription = "Back",
                onClick = onBack,
                containerColor = Color(0x88000000),
                iconTint = Color.White,
                borderColor = Color(0x33FFFFFF)
            )
            Surface(
                onClick = onOpenWebProfile,
                shape = RoundedCornerShape(WallRadius.pill),
                color = Color(0x88000000),
                border = BorderStroke(1.dp, Color(0x33FFFFFF))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Manage on web",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }

        Row(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(horizontal = horizontalPadding, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (snapshot.user.imageUrl.isNotBlank()) {
                AsyncImage(
                    model = avatarReq,
                    contentDescription = snapshot.user.displayName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(tokens.card)
                        .border(1.dp, tokens.borderStrong, CircleShape)
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(tokens.card)
                        .border(1.dp, tokens.borderStrong, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Person,
                        contentDescription = null,
                        tint = tokens.textSecondary,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = snapshot.user.displayName,
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Medium),
                    color = tokens.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val subtitle = listOfNotNull(
                    snapshot.user.username?.let { "@$it" },
                    memberSince?.let { "Joined $it" }
                ).joinToString(" · ")
                if (subtitle.isNotBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (!snapshot.user.email.isNullOrBlank()) {
                    Text(
                        text = snapshot.user.email,
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun SyncOverviewCard(
    state: AuthState.SignedIn,
    localFavoritesCount: Int,
    onSyncNow: () -> Unit
) {
    val tokens = WallTheme.tokens
    val lastSyncLabel = remember(state.lastSyncedAtMs) {
        if (state.lastSyncedAtMs <= 0L) {
            "Not yet synced"
        } else {
            "Synced ${DateUtils.getRelativeTimeSpanString(state.lastSyncedAtMs, System.currentTimeMillis(), DateUtils.MINUTE_IN_MILLIS)}"
        }
    }

    WallHairlineCard(contentPadding = PaddingValues(16.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "Favorites",
                        style = MaterialTheme.typography.labelMedium,
                        color = tokens.textSecondary
                    )
                    Text(
                        text = "$localFavoritesCount",
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontSize = 28.sp,
                            fontWeight = FontWeight.Medium
                        ).tabular,
                        color = tokens.textPrimary
                    )
                }
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(40.dp)
                        .background(tokens.border)
                )
                Spacer(Modifier.width(16.dp))
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "Setups",
                        style = MaterialTheme.typography.labelMedium,
                        color = tokens.textSecondary
                    )
                    Text(
                        text = "${state.snapshot.setups.size}",
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontSize = 28.sp,
                            fontWeight = FontWeight.Medium
                        ).tabular,
                        color = tokens.textPrimary
                    )
                }
            }

            WallHairlineDivider()

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f).padding(end = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(if (state.syncError != null) tokens.danger else tokens.accent)
                    )
                    Text(
                        text = state.syncError ?: lastSyncLabel,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (state.syncError != null) tokens.danger else tokens.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                WallSecondaryPillButton(
                    text = if (state.isSyncing) "Syncing" else "Sync",
                    icon = Icons.Outlined.Refresh,
                    enabled = !state.isSyncing,
                    onClick = { if (!state.isSyncing) onSyncNow() }
                )
            }
        }
    }
}

@Composable
private fun SyncedSetupCard(
    setup: AppUserSetup,
    applyingSlotId: String?,
    onInspectSlot: (AppSetupWallpaper) -> Unit,
    onApplySlot: (slotKey: String, slot: AppSetupWallpaper, targetFlags: Int) -> Unit,
    onApplyBoth: () -> Unit
) {
    val tokens = WallTheme.tokens
    val isApplyingAny = applyingSlotId != null
    val isApplyingBoth = applyingSlotId == "${setup.id}_both"
    WallHairlineCard(contentPadding = PaddingValues(16.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = setup.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = tokens.textPrimary
                )
                Icon(
                    imageVector = Icons.Outlined.WallpaperIcon,
                    contentDescription = null,
                    tint = tokens.textSecondary,
                    modifier = Modifier.size(16.dp)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                SetupSlotPreview(
                    label = "Homescreen",
                    slot = setup.homescreen,
                    isApplying = applyingSlotId == "${setup.id}_home" || isApplyingBoth,
                    applyEnabled = !isApplyingAny,
                    onInspect = { setup.homescreen?.let(onInspectSlot) },
                    onApply = {
                        setup.homescreen?.let { slot ->
                            onApplySlot("${setup.id}_home", slot, WallpaperManager.FLAG_SYSTEM)
                        }
                    },
                    modifier = Modifier.weight(1f)
                )
                SetupSlotPreview(
                    label = "Lockscreen",
                    slot = setup.lockscreen,
                    isApplying = applyingSlotId == "${setup.id}_lock" || isApplyingBoth,
                    applyEnabled = !isApplyingAny,
                    onInspect = { setup.lockscreen?.let(onInspectSlot) },
                    onApply = {
                        setup.lockscreen?.let { slot ->
                            onApplySlot("${setup.id}_lock", slot, WallpaperManager.FLAG_LOCK)
                        }
                    },
                    modifier = Modifier.weight(1f)
                )
            }

            if (setup.homescreen != null && setup.lockscreen != null) {
                WallPrimaryPillButton(
                    text = if (isApplyingBoth) "Applying setup" else "Apply both screens",
                    enabled = !isApplyingAny,
                    onClick = onApplyBoth,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun SetupSlotPreview(
    label: String,
    slot: AppSetupWallpaper?,
    isApplying: Boolean,
    applyEnabled: Boolean,
    onInspect: () -> Unit,
    onApply: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = WallTheme.tokens
    val context = LocalContext.current

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(9f / 17.5f)
                .clip(RoundedCornerShape(12.dp))
                .background(tokens.control)
                .border(1.dp, tokens.border, RoundedCornerShape(12.dp))
                .clickable(enabled = slot != null, onClick = onInspect),
            contentAlignment = Alignment.Center
        ) {
            if (slot != null) {
                val req = remember(slot.previewUrl, context) {
                    ImageRequest.Builder(context)
                        .data(slot.previewUrl)
                        .size(360, 700)
                        .precision(Precision.INEXACT)
                        .bitmapConfig(Bitmap.Config.RGB_565)
                        .crossfade(false)
                        .build()
                }
                AsyncImage(
                    model = req,
                    contentDescription = slot.name ?: label,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                if (isApplying) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.52f)),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = Color.White,
                            strokeWidth = 2.dp
                        )
                    }
                }
            } else {
                Text(
                    text = "Empty",
                    style = MaterialTheme.typography.labelSmall,
                    color = tokens.textSecondary
                )
            }
        }

        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = tokens.textSecondary
        )

        if (slot != null) {
            WallSecondaryPillButton(
                text = if (isApplying) "Applying" else "Apply",
                enabled = applyEnabled,
                onClick = { if (applyEnabled) onApply() },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

private fun openWebUrl(context: Context, url: String) {
    val uri = Uri.parse(url)
    val darkColors = CustomTabColorSchemeParams.Builder()
        .setToolbarColor(AndroidColor.parseColor("#0A0A0A"))
        .build()
    val customTabsIntent = CustomTabsIntent.Builder()
        .setDefaultColorSchemeParams(darkColors)
        .setShowTitle(true)
        .build()
    try {
        customTabsIntent.launchUrl(context, uri)
    } catch (_: Exception) {
        context.startActivity(Intent(Intent.ACTION_VIEW, uri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        })
    }
}
