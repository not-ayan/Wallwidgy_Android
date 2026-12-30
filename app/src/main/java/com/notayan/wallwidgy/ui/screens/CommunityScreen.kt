package com.notayan.wallwidgy.ui.screens

import android.app.WallpaperManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.size.Precision
import com.notayan.wallwidgy.auth.AuthState
import com.notayan.wallwidgy.community.COMMUNITY_ART_STYLES
import com.notayan.wallwidgy.community.COMMUNITY_CATEGORIES
import com.notayan.wallwidgy.community.COMMUNITY_MOODS
import com.notayan.wallwidgy.community.COMMUNITY_REPORT_REASONS
import com.notayan.wallwidgy.community.CommunitySubmission
import com.notayan.wallwidgy.community.PreparedCommunityUpload
import com.notayan.wallwidgy.community.communityRowAspectRatios
import com.notayan.wallwidgy.community.formatFileSize
import com.notayan.wallwidgy.community.needsAuthHeaderForUrl
import com.notayan.wallwidgy.community.parseHexColorOrNull
import com.notayan.wallwidgy.community.resolveMediaUrl
import com.notayan.wallwidgy.community.splitCommaList
import com.notayan.wallwidgy.ui.components.feedbackClick
import com.notayan.wallwidgy.ui.components.WallCircleIconButton
import com.notayan.wallwidgy.ui.components.WallEase
import com.notayan.wallwidgy.ui.components.WallHairlineCard
import com.notayan.wallwidgy.ui.components.WallHairlineDivider
import com.notayan.wallwidgy.ui.components.WallMotion
import com.notayan.wallwidgy.ui.components.WallPrimaryPillButton
import com.notayan.wallwidgy.ui.components.WallRadius
import com.notayan.wallwidgy.ui.components.WallSecondaryPillButton
import com.notayan.wallwidgy.ui.components.artworkGlass
import com.notayan.wallwidgy.ui.components.captureGlass
import com.notayan.wallwidgy.ui.components.glassControlSheen
import com.notayan.wallwidgy.ui.components.rememberGlassBackdrop
import com.notayan.wallwidgy.ui.components.rememberWallLayout
import com.notayan.wallwidgy.ui.icons.OpenInNew
import com.notayan.wallwidgy.ui.icons.WallIcons
import com.notayan.wallwidgy.ui.theme.WallTheme
import com.notayan.wallwidgy.ui.theme.tabular
import com.notayan.wallwidgy.ui.viewmodel.WallpaperViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun CommunityScreen(
    viewModel: WallpaperViewModel,
    onBack: (() -> Unit)? = null,
    onOpenDetail: () -> Unit = {}
) {
    val tokens = WallTheme.tokens
    val context = LocalContext.current
    val layout = rememberWallLayout()
    val scope = rememberCoroutineScope()
    val authState by viewModel.authState.collectAsState()
    val applyingSlotId by viewModel.applyingSetupSlotId.collectAsState()
    val client = viewModel.communityClient
    val navBottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val gridBackdrop = rememberGlassBackdrop(tokens.frostedGlass)

    var activeTab by rememberSaveable { mutableStateOf("gallery") } // gallery | mine
    var selectedOrientation by rememberSaveable { mutableStateOf("All") }
    var selectedCategory by rememberSaveable { mutableStateOf("All") }
    var selectedSort by rememberSaveable { mutableStateOf("newest") }

    var items by remember { mutableStateOf<List<CommunitySubmission>>(emptyList()) }
    var mineItems by remember { mutableStateOf<List<CommunitySubmission>>(emptyList()) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var mediaToken by remember { mutableStateOf<String?>(client.cachedMediaAccessToken()) }

    var showSubmitSheet by remember { mutableStateOf(false) }
    var communityConfig by remember { mutableStateOf<com.notayan.wallwidgy.community.CommunityConfig?>(null) }
    var showRulesDialog by remember { mutableStateOf(false) }
    var dismissedNotice by rememberSaveable { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        client.getCommunityConfig().onSuccess { cfg ->
            communityConfig = cfg
        }
    }

    LaunchedEffect(authState is AuthState.SignedIn) {
        if (authState is AuthState.SignedIn) {
            mediaToken = client.getMediaAccessToken()
        }
    }

    fun refreshFeed() {
        if (authState !is AuthState.SignedIn) return
        scope.launch {
            isLoading = true
            errorMessage = null
            if (activeTab == "gallery") {
                client.listCommunity(
                    category = selectedCategory,
                    orientation = selectedOrientation,
                    sort = selectedSort
                ).onSuccess { res ->
                    items = res.items
                }.onFailure { err ->
                    errorMessage = err.message ?: "Failed to load community wallpapers"
                }
            } else {
                mediaToken = client.getMediaAccessToken()
                client.listMySubmissions()
                    .onSuccess { res -> mineItems = res.items }
                    .onFailure { err ->
                        errorMessage = err.message ?: "Failed to load your submissions"
                    }
            }
            isLoading = false
        }
    }

    LaunchedEffect(
        authState is AuthState.SignedIn,
        activeTab,
        selectedCategory,
        selectedOrientation,
        selectedSort
    ) {
        if (authState is AuthState.SignedIn) refreshFeed()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(tokens.bg)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .captureGlass(gridBackdrop, tokens.bg)
                .statusBarsPadding()
        ) {
            // Top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = layout.horizontalPadding, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (onBack != null) {
                    WallCircleIconButton(
                        icon = WallIcons.ArrowBack,
                        contentDescription = "Back",
                        onClick = onBack
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Community",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = tokens.textPrimary,
                        maxLines = 1
                    )
                    Text(
                        text = "Member uploads",
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.textSecondary,
                        maxLines = 1
                    )
                }
                if (communityConfig?.rules?.isNotEmpty() == true) {
                    WallCircleIconButton(
                        icon = Icons.Outlined.Info,
                        contentDescription = "Community rules",
                        onClick = { showRulesDialog = true }
                    )
                }
                if (authState is AuthState.SignedIn) {
                    WallPrimaryPillButton(
                        text = "Submit",
                        icon = WallIcons.Upload,
                        onClick = { showSubmitSheet = true }
                    )
                }
            }

            val activeNotice = communityConfig?.notice?.trim().orEmpty()
            if (activeNotice.isNotEmpty() && dismissedNotice != activeNotice) {
                Surface(
                    shape = RoundedCornerShape(WallRadius.control),
                    color = tokens.card,
                    border = BorderStroke(1.dp, tokens.border),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = layout.horizontalPadding)
                        .padding(bottom = 10.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = activeNotice,
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.textPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        Surface(
                            shape = CircleShape,
                            color = Color.Transparent,
                            modifier = Modifier
                                .size(28.dp)
                                .clickable { dismissedNotice = activeNotice }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = "Dismiss notice",
                                    tint = tokens.textSecondary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }

            if (authState !is AuthState.SignedIn) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = layout.horizontalPadding),
                    contentAlignment = Alignment.Center
                ) {
                    WallHairlineCard(contentPadding = PaddingValues(20.dp)) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(WallRadius.control))
                                    .background(tokens.control)
                                    .border(1.dp, tokens.border, RoundedCornerShape(WallRadius.control)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Lock,
                                    contentDescription = null,
                                    tint = tokens.textSecondary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Text(
                                text = "Members-only gallery",
                                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Medium),
                                color = tokens.textPrimary
                            )
                            Text(
                                text = "Sign in with your WallWidgy account to browse uploads, share wallpapers, and like favorites.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = tokens.textSecondary
                            )
                            WallPrimaryPillButton(
                                text = if (authState is AuthState.Authorizing) "Waiting for browser" else "Continue in browser",
                                icon = Icons.AutoMirrored.Outlined.OpenInNew,
                                enabled = authState !is AuthState.Authorizing,
                                onClick = { viewModel.startBrowserLogin(context) },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            } else {
                // Grouped control row: Gallery ▾ and Newest ▾ stay together on the left; orientation pill moves to the right
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = layout.horizontalPadding),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CommunityDropdownButton(
                        selectedValue = activeTab,
                        options = remember {
                            listOf(
                                "gallery" to "Gallery",
                                "mine" to "My uploads"
                            )
                        },
                        contentDescription = "Switch view",
                        onSelect = { activeTab = it }
                    )
                    if (activeTab == "gallery") {
                        CommunityDropdownButton(
                            selectedValue = selectedSort,
                            options = remember {
                                listOf(
                                    "newest" to "Newest",
                                    "popular" to "Most liked",
                                    "downloads" to "Most downloaded"
                                )
                            },
                            contentDescription = "Sort options",
                            onSelect = { selectedSort = it }
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    if (activeTab == "gallery") {
                        CommunityOrientationPill(
                            selectedOrientation = selectedOrientation,
                            onSelect = { selectedOrientation = it },
                            compactIconsOnly = !layout.isWide
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))

                if (activeTab == "gallery") {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = layout.horizontalPadding),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        items(
                            items = listOf("All") + COMMUNITY_CATEGORIES,
                            key = { it }
                        ) { cat ->
                            CommunityFilterChip(
                                label = cat,
                                selected = selectedCategory == cat,
                                onClick = feedbackClick { selectedCategory = cat }
                            )
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                }

                val displayList = if (activeTab == "gallery") items else mineItems
                when {
                    isLoading && displayList.isEmpty() -> {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(
                                color = tokens.accent,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }
                    errorMessage != null && displayList.isEmpty() -> {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = layout.horizontalPadding),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    text = errorMessage ?: "Something went wrong",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = tokens.textSecondary
                                )
                                WallSecondaryPillButton(
                                    text = "Retry",
                                    onClick = { refreshFeed() }
                                )
                            }
                        }
                    }
                    displayList.isEmpty() -> {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = layout.horizontalPadding),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = if (activeTab == "mine") "No submissions yet" else "No wallpapers match",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = tokens.textPrimary
                                )
                                Text(
                                    text = if (activeTab == "mine")
                                        "Share your first wallpaper and track review status here."
                                    else
                                        "Try another category or upload one for the community.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = tokens.textSecondary
                                )
                                Spacer(Modifier.height(4.dp))
                                WallPrimaryPillButton(
                                    text = "Submit wallpaper",
                                    icon = WallIcons.Upload,
                                    onClick = { showSubmitSheet = true }
                                )
                            }
                        }
                    }
                    else -> {
                        val columns = layout.wallpaperColumns(
                            isDesktopOrientation = activeTab == "gallery" && selectedOrientation == "Desktop"
                        )
                        val rowRatios = remember(displayList, columns) {
                            communityRowAspectRatios(displayList, columns)
                        }
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(columns),
                            contentPadding = PaddingValues(
                                start = layout.horizontalPadding,
                                end = layout.horizontalPadding,
                                top = 2.dp,
                                bottom = (if (layout.isWide) 104.dp else 94.dp) + navBottomInset
                            ),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            itemsIndexed(
                                items = displayList,
                                key = { _, item -> item.id },
                                contentType = { _, _ -> "community_wallpaper" }
                            ) { index, item ->
                                CommunityGridCard(
                                    item = item,
                                    aspectRatio = rowRatios[index / columns],
                                    baseUrl = client.baseUrl,
                                    mediaToken = mediaToken,
                                    showStatus = activeTab == "mine",
                                    modifier = Modifier.animateItem(
                                        fadeInSpec = tween(durationMillis = 220, easing = WallEase),
                                        placementSpec = WallMotion.SpatialSpring,
                                        fadeOutSpec = tween(durationMillis = 140, easing = WallMotion.ExitEase)
                                    ),
                                    onClick = {
                                        viewModel.openCommunityDetail(displayList, item.id)
                                        onOpenDetail()
                                    },
                                    onToggleLike = {
                                        if (item.status == "approved") {
                                            scope.launch {
                                                client.toggleLike(item.id).onSuccess { likeRes ->
                                                    items = items.map {
                                                        if (it.id == item.id) it.copy(likedByMe = likeRes.liked, likeCount = likeRes.likeCount) else it
                                                    }
                                                    mineItems = mineItems.map {
                                                        if (it.id == item.id) it.copy(likedByMe = likeRes.liked, likeCount = likeRes.likeCount) else it
                                                    }
                                                }
                                            }
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        if (showRulesDialog && communityConfig != null) {
            BackHandler(enabled = true) { showRulesDialog = false }
            val dialogShape = RoundedCornerShape(WallRadius.card)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = if (tokens.frostedGlass) 0.28f else 0.48f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { showRulesDialog = false }
                    )
                    .padding(horizontal = 24.dp),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = dialogShape,
                    color = if (gridBackdrop != null) Color.Transparent else tokens.card,
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (tokens.frostedGlass) tokens.borderStrong else tokens.border
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .artworkGlass(
                            backdrop = gridBackdrop,
                            shape = dialogShape,
                            broadSurface = true,
                            opacity = if (tokens.isDark) 0.72f else 0.80f,
                            castShadow = true
                        )
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {}
                        )
                ) {
                    Column(
                        modifier = Modifier.padding(22.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text(
                            text = "Community rules",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = tokens.textPrimary
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            communityConfig!!.rules.forEachIndexed { idx, rule ->
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(
                                        text = "${idx + 1}.",
                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = tokens.accent
                                    )
                                    Text(
                                        text = rule,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = tokens.textSecondary
                                    )
                                }
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            WallPrimaryPillButton(
                                text = "Got it",
                                onClick = { showRulesDialog = false }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showSubmitSheet) {
        val submitSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val dismissSheet = {
            scope.launch {
                submitSheetState.hide()
                showSubmitSheet = false
            }
            Unit
        }
        MaterialTheme(motionScheme = MotionScheme.expressive()) {
            ModalBottomSheet(
                onDismissRequest = { showSubmitSheet = false },
                sheetState = submitSheetState,
                sheetMaxWidth = 640.dp,
                shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                containerColor = tokens.card,
                contentColor = tokens.textPrimary,
                scrimColor = Color.Black.copy(alpha = 0.32f),
                dragHandle = {
                    Box(
                        Modifier
                            .padding(top = 16.dp, bottom = 6.dp)
                            .size(width = 32.dp, height = 4.dp)
                            .background(tokens.textSecondary, CircleShape)
                    )
                }
            ) {
                CommunitySubmitSheetContent(
                    viewModel = viewModel,
                    onCancel = dismissSheet,
                    onSubmitted = {
                        dismissSheet()
                        activeTab = "mine"
                        refreshFeed()
                        Toast.makeText(context, "Submitted for review", Toast.LENGTH_SHORT).show()
                    }
                )
            }
        }
    }
}

@Composable
private fun CommunityOrientationPill(
    selectedOrientation: String,
    onSelect: (String) -> Unit,
    compactIconsOnly: Boolean,
    modifier: Modifier = Modifier
) {
    val tokens = WallTheme.tokens
    val selectedIndex = when (selectedOrientation) {
        "Mobile" -> 1
        "Desktop" -> 2
        else -> 0
    }
    val slideProgress = animateFloatAsState(
        targetValue = selectedIndex.toFloat(),
        animationSpec = WallMotion.NavSpring,
        label = "comm_orient_slide"
    )
    val indicatorColor = if (tokens.frostedGlass) tokens.accent else tokens.accent.copy(alpha = 0.22f)
    val indicatorBorder = if (tokens.frostedGlass) tokens.accent else tokens.accent.copy(alpha = 0.42f)
    val pillShape = RoundedCornerShape(WallRadius.pill)

    Surface(
        shape = pillShape,
        color = if (tokens.frostedGlass) tokens.card.copy(alpha = 0.55f) else tokens.card,
        border = BorderStroke(1.dp, tokens.borderStrong),
        shadowElevation = 0.dp,
        modifier = modifier
            .height(38.dp)
            .then(if (tokens.frostedGlass) Modifier.glassControlSheen(pillShape) else Modifier)
    ) {
        Layout(
            modifier = Modifier.padding(4.dp),
            content = {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(WallRadius.pill))
                        .background(indicatorColor)
                        .drawWithCache {
                            val stroke = 1.dp.toPx()
                            onDrawBehind {
                                drawRoundRect(
                                    color = indicatorBorder,
                                    cornerRadius = CornerRadius(size.height * 0.5f, size.height * 0.5f),
                                    style = Stroke(width = stroke)
                                )
                            }
                        }
                )
                CommunityOrientationSegment(
                    selected = selectedIndex == 0,
                    label = "All",
                    icon = null,
                    contentDescription = "All orientations",
                    compactIconsOnly = compactIconsOnly,
                    onClick = { onSelect("All") }
                )
                CommunityOrientationSegment(
                    selected = selectedIndex == 1,
                    label = if (compactIconsOnly) null else "Mobile",
                    icon = WallIcons.Phone,
                    contentDescription = "Mobile wallpapers",
                    compactIconsOnly = compactIconsOnly,
                    onClick = { onSelect("Mobile") }
                )
                CommunityOrientationSegment(
                    selected = selectedIndex == 2,
                    label = if (compactIconsOnly) null else "Desktop",
                    icon = WallIcons.Monitor,
                    contentDescription = "Desktop wallpapers",
                    compactIconsOnly = compactIconsOnly,
                    onClick = { onSelect("Desktop") }
                )
            }
        ) { measurables, constraints ->
            val gapPx = 2.dp.roundToPx()
            val hPx = constraints.maxHeight
            val childLoose = Constraints(minHeight = hPx, maxHeight = hPx)
            val segPlaceables = (1..3).map { i -> measurables[i].measure(childLoose) }
            val segWidths = IntArray(3) { segPlaceables[it].width }
            val segOffsets = IntArray(3)
            var x = 0
            for (i in 0..2) {
                segOffsets[i] = x
                x += segWidths[i] + if (i < 2) gapPx else 0
            }

            val p = slideProgress.value.coerceIn(0f, 2f)
            val lo = p.toInt().coerceIn(0, 2)
            val hi = (lo + 1).coerceIn(0, 2)
            val t = p - lo
            val indX = (segOffsets[lo] + (segOffsets[hi] - segOffsets[lo]) * t).roundToInt()
            val indW = (segWidths[lo] + (segWidths[hi] - segWidths[lo]) * t).roundToInt().coerceAtLeast(1)

            val indicatorPlaceable = measurables[0].measure(Constraints.fixed(indW, hPx))
            layout(x, hPx) {
                indicatorPlaceable.placeRelative(indX, 0)
                for (i in 0..2) {
                    segPlaceables[i].placeRelative(segOffsets[i], 0)
                }
            }
        }
    }
}

@Composable
private fun CommunityOrientationSegment(
    selected: Boolean,
    label: String?,
    icon: ImageVector?,
    contentDescription: String,
    compactIconsOnly: Boolean,
    onClick: () -> Unit
) {
    val tokens = WallTheme.tokens
    val fgColor by animateColorAsState(
        targetValue = when {
            !selected -> tokens.textSecondary
            tokens.frostedGlass -> tokens.onAccent
            else -> tokens.accent
        },
        animationSpec = WallMotion.ColorSpring,
        label = "comm_orient_fg"
    )
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.92f else 1f,
        animationSpec = WallMotion.PressSpring,
        label = "comm_orient_press"
    )

    Row(
        modifier = Modifier
            .height(40.dp)
            .defaultMinSize(minWidth = if (compactIconsOnly) 36.dp else 66.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(WallRadius.pill))
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = feedbackClick(onClick)
            )
            .padding(horizontal = if (label == null) 9.dp else 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally)
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = fgColor,
                modifier = Modifier.size(15.dp)
            )
        }
        if (label != null) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                color = fgColor,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun CommunityDropdownButton(
    selectedValue: String,
    options: List<Pair<String, String>>,
    contentDescription: String,
    onSelect: (String) -> Unit
) {
    val tokens = WallTheme.tokens
    var expanded by remember { mutableStateOf(false) }
    val currentLabel = options.firstOrNull { it.first == selectedValue }?.second ?: options.firstOrNull()?.second.orEmpty()

    val pillShape = RoundedCornerShape(WallRadius.pill)
    Box {
        Surface(
            onClick = feedbackClick { expanded = true },
            shape = pillShape,
            color = if (tokens.frostedGlass) tokens.control.copy(alpha = 0.55f) else tokens.control,
            border = BorderStroke(1.dp, if (expanded) tokens.borderStrong else tokens.border),
            modifier = Modifier.height(38.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxHeight()
                    .then(if (tokens.frostedGlass) Modifier.glassControlSheen(pillShape) else Modifier)
                    .padding(start = 12.dp, end = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = currentLabel,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                    color = tokens.textPrimary,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
                Icon(
                    imageVector = Icons.Outlined.KeyboardArrowDown,
                    contentDescription = contentDescription,
                    tint = tokens.textSecondary,
                    modifier = Modifier.size(16.dp)
                )
            }
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            containerColor = tokens.card
        ) {
            options.forEach { (value, label) ->
                val isSelected = value == selectedValue
                DropdownMenuItem(
                    text = {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                            ),
                            color = if (isSelected) tokens.accent else tokens.textPrimary
                        )
                    },
                    trailingIcon = if (isSelected) {
                        {
                            Icon(
                                imageVector = Icons.Outlined.Check,
                                contentDescription = null,
                                tint = tokens.accent,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    } else null,
                    onClick = {
                        expanded = false
                        onSelect(value)
                    }
                )
            }
        }
    }
}

@Composable
private fun CommunityFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val tokens = WallTheme.tokens
    val bgColor by animateColorAsState(
        targetValue = when {
            selected -> tokens.accent
            tokens.frostedGlass -> tokens.control.copy(alpha = 0.55f)
            else -> tokens.card
        },
        animationSpec = WallMotion.ColorSpring,
        label = "comm_chip_bg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) tokens.accent else tokens.border,
        animationSpec = WallMotion.ColorSpring,
        label = "comm_chip_border"
    )
    val textColor by animateColorAsState(
        targetValue = if (selected) tokens.onAccent else tokens.textSecondary,
        animationSpec = WallMotion.ColorSpring,
        label = "comm_chip_text"
    )
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.93f else 1f,
        animationSpec = WallMotion.PressSpring,
        label = "comm_chip_press"
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .defaultMinSize(minHeight = 34.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(WallRadius.pill))
            .background(bgColor)
            .border(1.dp, borderColor, RoundedCornerShape(WallRadius.pill))
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = feedbackClick(onClick)
            )
            .padding(horizontal = 14.dp, vertical = 7.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
            ),
            color = textColor,
            maxLines = 1
        )
    }
}

private val CommunityFavoriteBg = Color(0x8F000000)
private val CommunityFavoriteBorder = Color(0x24FFFFFF)

@Composable
private fun CommunityGridCard(
    item: CommunitySubmission,
    aspectRatio: Float,
    baseUrl: String,
    mediaToken: String?,
    showStatus: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    onToggleLike: () -> Unit
) {
    val tokens = WallTheme.tokens
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val isDesktop = item.orientation.equals("Desktop", ignoreCase = true)
    val resolvedThumb = remember(item.thumbUrl, baseUrl) { resolveMediaUrl(item.thumbUrl, baseUrl) }
    val needsAuth = remember(resolvedThumb) { needsAuthHeaderForUrl(resolvedThumb) }
    val request = remember(resolvedThumb, mediaToken, needsAuth, isDesktop, context) {
        val data: Any? = if (needsAuth && mediaToken.isNullOrBlank()) null else resolvedThumb
        ImageRequest.Builder(context)
            .data(data)
            .memoryCacheKey(resolvedThumb)
            .size(if (isDesktop) 540 else 340, if (isDesktop) 340 else 600)
            .apply {
                if (needsAuth && !mediaToken.isNullOrBlank()) {
                    addHeader("Authorization", "Bearer $mediaToken")
                }
            }
            .precision(Precision.INEXACT)
            .allowRgb565(true)
            .crossfade(180)
            .build()
    }

    val cardInteraction = remember { MutableInteractionSource() }
    val isCardPressed by cardInteraction.collectIsPressedAsState()
    val cardScale by animateFloatAsState(
        targetValue = if (isCardPressed) 0.96f else 1f,
        animationSpec = WallMotion.PressSpring,
        label = "comm_card_press"
    )
    val favScale by animateFloatAsState(
        targetValue = if (item.likedByMe) 1.16f else 1f,
        animationSpec = WallMotion.PopSpring,
        label = "comm_fav_scale"
    )
    val favTint by animateColorAsState(
        targetValue = if (item.likedByMe) tokens.accent else Color.White,
        animationSpec = WallMotion.ColorSpring,
        label = "comm_fav_tint"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(aspectRatio)
            .graphicsLayer {
                scaleX = cardScale
                scaleY = cardScale
            }
            .clip(RoundedCornerShape(WallRadius.card))
            .background(tokens.card)
            .clickable(
                interactionSource = cardInteraction,
                indication = null,
                onClick = feedbackClick(onClick)
            )
    ) {
        AsyncImage(
            model = request,
            contentDescription = item.title,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        // Subtle status pill only when viewing My uploads
        if (showStatus) {
            val (label, tint) = when (item.status) {
                "approved" -> "Approved" to Color(0xFF6FD3A1)
                "rejected" -> "Rejected" to Color(0xFFF08B8B)
                else -> "Pending" to Color(0xFFF2C97D)
            }
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(10.dp)
                    .clip(RoundedCornerShape(WallRadius.pill))
                    .background(Color.Black.copy(alpha = 0.65f))
                    .border(1.dp, tint.copy(alpha = 0.45f), RoundedCornerShape(WallRadius.pill))
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = tint
                )
            }
        }

        // Clean floating heart button matching WallpaperCard verbatim
        if (item.status == "approved") {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(10.dp)
                    .size(34.dp)
                    .drawBehind {
                        drawCircle(color = CommunityFavoriteBg)
                        drawCircle(
                            color = CommunityFavoriteBorder,
                            radius = size.minDimension * 0.5f - 0.5.dp.toPx(),
                            style = Stroke(width = 1.dp.toPx())
                        )
                    }
                    .clickable(
                        interactionSource = null,
                        indication = null,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onToggleLike()
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (item.likedByMe) WallIcons.HeartFilled else WallIcons.HeartOutlined,
                    contentDescription = if (item.likedByMe) "Unlike" else "Like",
                    tint = favTint,
                    modifier = Modifier
                        .size(16.dp)
                        .graphicsLayer {
                            scaleX = favScale
                            scaleY = favScale
                        }
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CommunitySubmitSheetContent(
    viewModel: WallpaperViewModel,
    onCancel: () -> Unit,
    onSubmitted: () -> Unit
) {
    val tokens = WallTheme.tokens
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val client = viewModel.communityClient

    var selectedUri by remember { mutableStateOf<Uri?>(null) }
    var prepared by remember { mutableStateOf<PreparedCommunityUpload?>(null) }
    var isProcessing by remember { mutableStateOf(false) }
    var isSubmitting by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    var title by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Abstract") }
    var series by remember { mutableStateOf("") }
    var charactersText by remember { mutableStateOf("") }
    var tagsText by remember { mutableStateOf("") }
    var artStyle by remember { mutableStateOf("") }
    var mood by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var sourceUrl by remember { mutableStateOf("") }
    var confirmedRights by remember { mutableStateOf(false) }

    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        selectedUri = uri
        errorMessage = null
        scope.launch {
            isProcessing = true
            client.prepareImageUpload(context, uri)
                .onSuccess { info ->
                    prepared = info
                    if (title.isBlank()) title = info.suggestedTitle
                }
                .onFailure { err ->
                    prepared = null
                    errorMessage = err.message ?: "Could not read selected image"
                }
            isProcessing = false
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "Submit wallpaper",
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
            color = tokens.textPrimary
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(if (selectedUri != null) 210.dp else 130.dp)
                .clip(RoundedCornerShape(WallRadius.card))
                .background(tokens.bg)
                .border(1.dp, tokens.border, RoundedCornerShape(WallRadius.card))
                .clickable {
                    picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                },
            contentAlignment = Alignment.Center
        ) {
            if (selectedUri != null) {
                AsyncImage(
                    model = selectedUri,
                    contentDescription = "Selected wallpaper",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = WallIcons.Upload,
                        contentDescription = null,
                        tint = tokens.textSecondary,
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        text = if (isProcessing) "Reading image..." else "Tap to choose wallpaper",
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.textPrimary
                    )
                    Text(
                        text = "JPG, PNG, or WebP · up to 15 MB",
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.textSecondary
                    )
                }
            }
        }

        prepared?.let { info ->
            WallHairlineCard(contentPadding = PaddingValues(12.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "${info.orientation} · ${info.width}×${info.height} · ${formatFileSize(info.fileSize)} · ${info.colorPalette}",
                        style = MaterialTheme.typography.labelSmall.tabular,
                        color = tokens.textSecondary
                    )
                    if (info.primaryColors.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .border(1.dp, tokens.border, RoundedCornerShape(12.dp))
                                .background(tokens.control),
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            info.primaryColors.forEach { hex ->
                                val parsed = parseHexColorOrNull(hex)
                                Column(modifier = Modifier.weight(1f)) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(26.dp)
                                            .background(if (parsed != null) Color(parsed) else tokens.border)
                                    )
                                    Text(
                                        text = hex.uppercase(),
                                        style = MaterialTheme.typography.labelSmall.tabular,
                                        color = tokens.textSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Clip,
                                        modifier = Modifier
                                            .align(Alignment.CenterHorizontally)
                                            .padding(vertical = 3.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        OutlinedTextField(
            value = title,
            onValueChange = { title = it.take(60) },
            label = { Text("Title *") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = "Category *",
                style = MaterialTheme.typography.labelSmall,
                color = tokens.textSecondary
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(COMMUNITY_CATEGORIES) { cat ->
                    CommunityFilterChip(
                        label = cat,
                        selected = category == cat,
                        onClick = feedbackClick { category = cat }
                    )
                }
            }
        }

        OutlinedTextField(
            value = series,
            onValueChange = { series = it.take(60) },
            label = { Text("Series / franchise (optional)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = charactersText,
            onValueChange = { charactersText = it },
            label = { Text("Characters (comma-separated)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = tagsText,
            onValueChange = { tagsText = it },
            label = { Text("Tags (comma-separated)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = "Art style (optional)",
                style = MaterialTheme.typography.labelSmall,
                color = tokens.textSecondary
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(COMMUNITY_ART_STYLES) { s ->
                    CommunityFilterChip(
                        label = s,
                        selected = artStyle == s,
                        onClick = feedbackClick { artStyle = if (artStyle == s) "" else s }
                    )
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = "Mood (optional)",
                style = MaterialTheme.typography.labelSmall,
                color = tokens.textSecondary
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(COMMUNITY_MOODS) { m ->
                    CommunityFilterChip(
                        label = m,
                        selected = mood == m,
                        onClick = feedbackClick { mood = if (mood == m) "" else m }
                    )
                }
            }
        }

        OutlinedTextField(
            value = sourceUrl,
            onValueChange = { sourceUrl = it },
            label = { Text("Original source URL (optional)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = description,
            onValueChange = { description = it.take(240) },
            label = { Text("Notes or credit (optional)") },
            maxLines = 3,
            modifier = Modifier.fillMaxWidth()
        )

        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .clickable { confirmedRights = !confirmedRights }
        ) {
            Checkbox(
                checked = confirmedRights,
                onCheckedChange = { confirmedRights = it },
                colors = CheckboxDefaults.colors(checkedColor = tokens.accent)
            )
            Text(
                text = "I created this wallpaper or credited its source. No watermarks or NSFW.",
                style = MaterialTheme.typography.bodySmall,
                color = tokens.textSecondary
            )
        }

        if (!errorMessage.isNullOrBlank()) {
            Text(
                text = errorMessage ?: "",
                style = MaterialTheme.typography.bodySmall,
                color = tokens.danger
            )
        }

        WallHairlineDivider()

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            WallSecondaryPillButton(
                text = "Cancel",
                onClick = onCancel,
                modifier = Modifier.weight(1f)
            )
            WallPrimaryPillButton(
                text = if (isSubmitting) "Uploading..." else "Submit",
                icon = WallIcons.Upload,
                enabled = !isSubmitting && !isProcessing && prepared != null,
                onClick = {
                    val payload = prepared
                    if (payload == null) {
                        errorMessage = "Select a wallpaper image first."
                        return@WallPrimaryPillButton
                    }
                    if (title.isBlank()) {
                        errorMessage = "Enter a title."
                        return@WallPrimaryPillButton
                    }
                    if (!confirmedRights) {
                        errorMessage = "Confirm rights and no watermarks before submitting."
                        return@WallPrimaryPillButton
                    }
                    scope.launch {
                        isSubmitting = true
                        errorMessage = null
                        client.uploadSubmission(
                            prepared = payload,
                            title = title,
                            category = category,
                            series = series.trim().takeIf { it.isNotEmpty() },
                            characterNames = splitCommaList(charactersText, 10),
                            tags = splitCommaList(tagsText, 12),
                            artStyle = artStyle.takeIf { it.isNotEmpty() },
                            mood = mood.takeIf { it.isNotEmpty() },
                            description = description.trim().takeIf { it.isNotEmpty() },
                            sourceUrl = sourceUrl.trim().takeIf { it.isNotEmpty() }
                        ).onSuccess {
                            onSubmitted()
                        }.onFailure { err ->
                            errorMessage = err.message ?: "Upload failed"
                        }
                        isSubmitting = false
                    }
                },
                modifier = Modifier.weight(1.4f)
            )
        }
    }
}
