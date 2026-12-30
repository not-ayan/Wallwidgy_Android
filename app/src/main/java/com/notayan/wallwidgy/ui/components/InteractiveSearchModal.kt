package com.notayan.wallwidgy.ui.components

import android.graphics.Bitmap
import androidx.activity.compose.PredictiveBackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.size.Precision
import com.notayan.wallwidgy.data.Wallpaper
import com.notayan.wallwidgy.data.cacheUrl
import com.notayan.wallwidgy.ui.icons.Category
import com.notayan.wallwidgy.ui.icons.Image
import com.notayan.wallwidgy.ui.icons.ImageSearch
import com.notayan.wallwidgy.ui.icons.WallIcons
import com.notayan.wallwidgy.ui.components.backdrop.backdrops.LayerBackdrop
import com.notayan.wallwidgy.ui.theme.WallTheme
import com.notayan.wallwidgy.ui.theme.tabular
import com.notayan.wallwidgy.ui.viewmodel.WallpaperViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale

private val CURATED_SEARCH_TAGS = listOf(
    "Minimalist",
    "Anime",
    "Nature",
    "AMOLED",
    "Abstract",
    "Dark",
    "Cars",
    "Art"
)

internal fun wallpaperMatchesTerm(wp: Wallpaper, term: String): Boolean {
    val meta = wp.data
    val cd = meta?.characterDetails
    return wp.fileName.contains(term, ignoreCase = true) ||
        wp.category.contains(term, ignoreCase = true) ||
        wp.resolution.contains(term, ignoreCase = true) ||
        wp.orientation.contains(term, ignoreCase = true) ||
        meta?.title?.contains(term, ignoreCase = true) == true ||
        meta?.series?.contains(term, ignoreCase = true) == true ||
        meta?.artStyle?.contains(term, ignoreCase = true) == true ||
        meta?.mood?.contains(term, ignoreCase = true) == true ||
        meta?.colorPalette?.contains(term, ignoreCase = true) == true ||
        meta?.technique?.contains(term, ignoreCase = true) == true ||
        meta?.environment?.contains(term, ignoreCase = true) == true ||
        meta?.lighting?.contains(term, ignoreCase = true) == true ||
        meta?.composition?.contains(term, ignoreCase = true) == true ||
        meta?.type?.contains(term, ignoreCase = true) == true ||
        meta?.sceneDescription?.contains(term, ignoreCase = true) == true ||
        meta?.tags?.any { it.contains(term, ignoreCase = true) } == true ||
        meta?.primaryColors?.any { it.contains(term, ignoreCase = true) } == true ||
        meta?.secondaryColors?.any { it.contains(term, ignoreCase = true) } == true ||
        meta?.objects?.any { it.contains(term, ignoreCase = true) } == true ||
        meta?.textures?.any { it.contains(term, ignoreCase = true) } == true ||
        meta?.styleInfluences?.any { it.contains(term, ignoreCase = true) } == true ||
        meta?.characterNames?.any { it.contains(term, ignoreCase = true) } == true ||
        (cd != null && (
            (cd.hairColor != null && cd.hairColor != "unknown" && cd.hairColor.contains(term, ignoreCase = true)) ||
            (cd.eyeColor != null && cd.eyeColor != "unknown" && cd.eyeColor.contains(term, ignoreCase = true)) ||
            (cd.clothingStyle != null && cd.clothingStyle != "unknown" && cd.clothingStyle.contains(term, ignoreCase = true)) ||
            (cd.pose != null && cd.pose != "unknown" && cd.pose.contains(term, ignoreCase = true)) ||
            (cd.facialExpression != null && cd.facialExpression != "unknown" && cd.facialExpression.contains(term, ignoreCase = true))
        ))
}

internal fun filterInteractiveWallpapers(
    wallpapers: List<Wallpaper>,
    query: String,
    platformFilter: String?,
    activeTag: String?
): List<Wallpaper> {
    if (wallpapers.isEmpty()) return emptyList()
    val trimmed = query.trim()
    val combinedQuery = when {
        !activeTag.isNullOrBlank() && trimmed.isNotBlank() -> "$trimmed $activeTag"
        !activeTag.isNullOrBlank() -> activeTag
        else -> trimmed
    }

    val orientationFiltered = if (platformFilter.isNullOrBlank()) {
        wallpapers
    } else {
        wallpapers.filter { it.orientation.equals(platformFilter, ignoreCase = true) }
    }
    if (combinedQuery.isBlank()) return orientationFiltered

    return com.notayan.wallwidgy.search.SmartSearchRanker.rank(orientationFiltered, combinedQuery)
}

@Composable
fun InteractiveSearchModal(
    backdrop: LayerBackdrop? = null,
    visible: Boolean,
    viewModel: WallpaperViewModel,
    onDismiss: () -> Unit,
    onSelectWallpaper: (Wallpaper) -> Unit,
    onMatchScreen: (String) -> Unit = {}
) {
    val tokens = WallTheme.tokens
    val focusManager = LocalFocusManager.current
    val focusRequester = remember { FocusRequester() }
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            coroutineScope.launch {
                val cached = com.notayan.wallwidgy.wallpaper.WallpaperMatcher
                    .cacheImageUriForMatching(context, uri)
                if (cached != null) {
                    viewModel.setMatchSourcePhoto(cached)
                    focusManager.clearFocus()
                    onMatchScreen("photo")
                }
            }
        }
    }

    val predictiveBackProgress = remember { Animatable(0f) }

    PredictiveBackHandler(enabled = visible) { progressFlow ->
        try {
            progressFlow.collect { backEvent ->
                predictiveBackProgress.snapTo(backEvent.progress)
            }
            focusManager.clearFocus()
            predictiveBackProgress.snapTo(0f)
            onDismiss()
        } catch (_: kotlinx.coroutines.CancellationException) {
            predictiveBackProgress.animateTo(0f, spring(dampingRatio = 0.86f, stiffness = 420f))
        }
    }

    var query by rememberSaveable { mutableStateOf("") }
    var platformFilter by rememberSaveable { mutableStateOf<String?>(null) }
    var activeTag by rememberSaveable { mutableStateOf<String?>(null) }
    var isGridView by rememberSaveable { mutableStateOf(false) }

    val allWallpapers by viewModel.allWallpapers.collectAsState()
    val favorites by viewModel.favorites.collectAsState()
    val excludedFileNames by viewModel.excludedFileNames.collectAsState()

    val counts = remember(allWallpapers) {
        var desktop = 0
        for (wp in allWallpapers) {
            if (wp.orientation.equals("Desktop", ignoreCase = true)) desktop++
        }
        Triple(allWallpapers.size, desktop, allWallpapers.size - desktop)
    }

    var results by remember {
        mutableStateOf(
            if (visible) {
                val allowed = if (excludedFileNames.isEmpty()) allWallpapers else allWallpapers.filter { it.fileName !in excludedFileNames }
                filterInteractiveWallpapers(allowed, query, platformFilter, activeTag)
            } else {
                emptyList()
            }
        )
    }

    LaunchedEffect(allWallpapers, query, platformFilter, activeTag, visible, excludedFileNames) {
        if (!visible) return@LaunchedEffect
        val allowed = withContext(Dispatchers.Default) {
            if (excludedFileNames.isEmpty()) {
                allWallpapers
            } else {
                allWallpapers.filter { it.fileName !in excludedFileNames }
            }
        }
        // 1. Instant local SmartSearchRanker results (< 5 ms)
        val localResults = withContext(Dispatchers.Default) {
            filterInteractiveWallpapers(allowed, query, platformFilter, activeTag)
        }
        results = localResults

        // 2. Refine with server-side bge-small-en-v1.5 semantic results when online
        val trimmed = query.trim()
        val tag = activeTag?.trim().orEmpty()
        val combined = when {
            tag.isNotEmpty() && trimmed.isNotEmpty() -> "$trimmed $tag"
            tag.isNotEmpty() -> tag
            else -> trimmed
        }
        if (combined.length < 2) return@LaunchedEffect
        kotlinx.coroutines.delay(240)
        val remoteHits = com.notayan.wallwidgy.search.RemoteSearchClient.searchIds(combined, limit = 120)
            ?: return@LaunchedEffect
        if (remoteHits.isEmpty()) return@LaunchedEffect

        val platform = platformFilter
        val blended = withContext(Dispatchers.Default) {
            val base = if (platform.isNullOrBlank()) {
                allowed
            } else {
                allowed.filter { it.orientation.equals(platform, ignoreCase = true) }
            }
            val byId = HashMap<String, Wallpaper>(base.size)
            for (wp in base) byId[wp.fileName] = wp

            val lowerQuery = combined.lowercase(Locale.US)
            val terms = lowerQuery.split(Regex("\\s+")).filter { it.isNotBlank() }
            val scores = LinkedHashMap<String, Double>()
            for (hit in remoteHits) {
                val wp = byId[hit.id] ?: continue
                val localScore = com.notayan.wallwidgy.search.SmartSearchRanker.scoreWallpaper(wp, lowerQuery, terms)
                scores[hit.id] = hit.score + (localScore * 0.14).coerceAtMost(0.45)
            }
            for (wp in localResults.take(40)) {
                if (wp.fileName in scores) continue
                val localScore = com.notayan.wallwidgy.search.SmartSearchRanker.scoreWallpaper(wp, lowerQuery, terms)
                if (localScore >= 1.1) {
                    scores[wp.fileName] = 0.50 + (localScore * 0.14).coerceAtMost(0.45)
                }
            }
            scores.entries
                .sortedByDescending { it.value }
                .mapNotNull { byId[it.key] }
        }
        if (blended.isNotEmpty()) {
            results = blended
        }
    }

    val listState = rememberLazyListState()
    val gridState = rememberLazyGridState()

    LaunchedEffect(visible) {
        if (visible && query.isEmpty() && activeTag == null) {
            runCatching { focusRequester.requestFocus() }
        }
    }

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(220, easing = WallEase)),
        exit = fadeOut(tween(150, easing = WallMotion.ExitEase))
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = if (backdrop == null) 0.72f else 0.44f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {
                        focusManager.clearFocus()
                        onDismiss()
                    }
                )
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            contentAlignment = Alignment.TopCenter
        ) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = if (backdrop == null) tokens.card.copy(alpha = 0.98f) else Color.Transparent,
                border = if (backdrop == null) BorderStroke(1.dp, tokens.borderStrong) else null,
                shadowElevation = 0.dp,
                modifier = Modifier
                    .animateEnterExit(
                        enter = fadeIn(tween(200, easing = WallEase)) +
                            slideInVertically(WallMotion.SheetSpring) { it / 8 } +
                            scaleIn(
                                animationSpec = WallMotion.ScaleSpring,
                                initialScale = 0.90f,
                                transformOrigin = TransformOrigin(0.86f, 0.96f)
                            ),
                        exit = fadeOut(tween(140, easing = WallMotion.ExitEase)) +
                            slideOutVertically(tween(170, easing = WallMotion.ExitEase)) { it / 10 } +
                            scaleOut(
                                animationSpec = tween(170, easing = WallMotion.ExitEase),
                                targetScale = 0.92f,
                                transformOrigin = TransformOrigin(0.86f, 0.96f)
                            )
                    )
                    .fillMaxWidth()
                    .widthIn(max = 720.dp)
                    .fillMaxHeight(0.86f)
                    .graphicsLayer {
                        val p = predictiveBackProgress.value.coerceIn(0f, 1f)
                        if (p > 0f) {
                            val s = 1f - 0.09f * p
                            scaleX = s
                            scaleY = s
                            translationY = 34.dp.toPx() * p
                            alpha = 1f - 0.35f * p
                        }
                    }
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    )
                    .artworkGlass(backdrop, RoundedCornerShape(24.dp), broadSurface = true, opacity = 0.73f)
            ) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        // Top search input bar
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(58.dp)
                                .padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = WallIcons.Search,
                                contentDescription = null,
                                tint = tokens.textSecondary,
                                modifier = Modifier.size(20.dp)
                            )

                            Box(
                                modifier = Modifier.weight(1f),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                if (query.isEmpty()) {
                                    Text(
                                        text = "Start searching...",
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = tokens.textSecondary.copy(alpha = 0.65f),
                                        maxLines = 1
                                    )
                                }
                                BasicTextField(
                                    value = query,
                                    onValueChange = { query = it },
                                    singleLine = true,
                                    textStyle = MaterialTheme.typography.bodyLarge.copy(
                                        color = tokens.textPrimary
                                    ),
                                    cursorBrush = SolidColor(tokens.accent),
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                    keyboardActions = KeyboardActions(
                                        onSearch = { focusManager.clearFocus() }
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .focusRequester(focusRequester)
                                )
                            }

                            if (query.isNotEmpty() || activeTag != null) {
                                Surface(
                                    onClick = {
                                        query = ""
                                        activeTag = null
                                    },
                                    shape = RoundedCornerShape(WallRadius.pill),
                                    color = tokens.control,
                                    border = BorderStroke(1.dp, tokens.border)
                                ) {
                                    Text(
                                        text = "Clear",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = tokens.textSecondary,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                            }

                            IconButton(
                                onClick = feedbackClick { isGridView = !isGridView },
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(
                                    imageVector = if (isGridView) Icons.Outlined.Category else Icons.Outlined.Image,
                                    contentDescription = if (isGridView) "Switch to list view" else "Switch to grid view",
                                    tint = if (isGridView) tokens.accent else tokens.textSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }

                            IconButton(
                                onClick = {
                                    focusManager.clearFocus()
                                    onDismiss()
                                },
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = "Close search",
                                    tint = tokens.textPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        WallHairlineDivider()

                        // Device selector row: All (N), Desktop icon + N, Mobile icon + N
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            SearchFilterChip(
                                label = "All",
                                count = counts.first,
                                selected = platformFilter == null && activeTag == null,
                                onClick = {
                                    platformFilter = null
                                    activeTag = null
                                }
                            )
                            SearchFilterChip(
                                label = null,
                                accessibilityLabel = "Desktop",
                                count = counts.second,
                                icon = WallIcons.Monitor,
                                selected = platformFilter == "Desktop",
                                onClick = {
                                    platformFilter = if (platformFilter == "Desktop") null else "Desktop"
                                }
                            )
                            SearchFilterChip(
                                label = null,
                                accessibilityLabel = "Mobile",
                                count = counts.third,
                                icon = WallIcons.Phone,
                                selected = platformFilter == "Mobile",
                                onClick = {
                                    platformFilter = if (platformFilter == "Mobile") null else "Mobile"
                                }
                            )
                        }

                        // Category tags row, separate from the device selector
                        LazyRow(
                            modifier = Modifier.fillMaxWidth(),
                            contentPadding = PaddingValues(start = 14.dp, end = 14.dp, bottom = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            items(CURATED_SEARCH_TAGS, key = { it }) { tag ->
                                val selected = activeTag.equals(tag, ignoreCase = true)
                                SearchFilterChip(
                                    label = tag,
                                    selected = selected,
                                    onClick = {
                                        activeTag = if (selected) null else tag
                                    }
                                )
                            }
                        }

                        // Device / photo visual match entry (collapses cleanly while typing)
                        AnimatedVisibility(
                            visible = query.isEmpty() && activeTag == null
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 14.dp, end = 14.dp, bottom = 10.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                MatchQuickPill(
                                    label = "Home",
                                    icon = WallIcons.HomeOutlined,
                                    onClick = {
                                        focusManager.clearFocus()
                                        onMatchScreen("home")
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                                MatchQuickPill(
                                    label = "Lock",
                                    icon = WallIcons.Wallpaper,
                                    onClick = {
                                        focusManager.clearFocus()
                                        onMatchScreen("lock")
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                                MatchQuickPill(
                                    label = "Photo",
                                    icon = Icons.Outlined.Image,
                                    onClick = {
                                        photoPicker.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        WallHairlineDivider()

                        // Results header
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "WALLPAPERS",
                                style = MaterialTheme.typography.labelSmall,
                                color = tokens.textSecondary
                            )
                            Text(
                                text = "${results.size} found",
                                style = MaterialTheme.typography.labelSmall.tabular,
                                color = tokens.textSecondary
                            )
                        }

                        if (results.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                WallEmptyState(
                                    icon = Icons.Outlined.ImageSearch,
                                    title = "No matches found",
                                    message = "Try another keyword, tag, or device orientation.",
                                    actionLabel = if (query.isNotEmpty() || activeTag != null || platformFilter != null) "Clear filters" else null,
                                    onAction = {
                                        query = ""
                                        activeTag = null
                                        platformFilter = null
                                    }
                                )
                            }
                        } else {
                            AnimatedContent(
                                targetState = isGridView,
                                transitionSpec = {
                                    (fadeIn(tween(200, easing = WallEase)) +
                                        scaleIn(WallMotion.ScaleSpring, initialScale = 0.96f)) togetherWith
                                        fadeOut(tween(120, easing = WallMotion.ExitEase))
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth(),
                                label = "search_layout_toggle"
                            ) { gridMode ->
                                if (gridMode) {
                                    LazyVerticalGrid(
                                        state = gridState,
                                        columns = GridCells.Fixed(2),
                                        modifier = Modifier.fillMaxSize(),
                                        contentPadding = PaddingValues(12.dp),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        items(
                                            items = results,
                                            key = { it.fileName }
                                        ) { wallpaper ->
                                            SearchGridTile(
                                                wallpaper = wallpaper,
                                                onClick = {
                                                    focusManager.clearFocus()
                                                    onSelectWallpaper(wallpaper)
                                                }
                                            )
                                        }
                                    }
                                } else {
                                    LazyColumn(
                                        state = listState,
                                        modifier = Modifier.fillMaxSize(),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        items(
                                            items = results,
                                            key = { it.fileName }
                                        ) { wallpaper ->
                                            SearchResultRow(
                                                wallpaper = wallpaper,
                                                isFavorite = favorites.contains(wallpaper.fileName),
                                                onToggleFavorite = { viewModel.toggleFavorite(wallpaper) },
                                                onClick = {
                                                    focusManager.clearFocus()
                                                    onSelectWallpaper(wallpaper)
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

@Composable
private fun MatchQuickPill(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = WallTheme.tokens
    val shape = RoundedCornerShape(WallRadius.pill)
    val bgColor = if (tokens.frostedGlass) tokens.control.copy(alpha = 0.55f) else tokens.control
    Row(
        modifier = modifier
            .clip(shape)
            .background(bgColor)
            .border(1.dp, tokens.border, shape)
            .clickable(onClick = feedbackClick(onClick))
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tokens.textSecondary,
            modifier = Modifier.size(14.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
            color = tokens.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun SearchFilterChip(
    label: String?,
    selected: Boolean,
    onClick: () -> Unit,
    count: Int? = null,
    icon: ImageVector? = null,
    accessibilityLabel: String? = null
) {
    val tokens = WallTheme.tokens
    val chipColor = when {
        selected -> tokens.highContrastCta
        tokens.frostedGlass -> tokens.control.copy(alpha = 0.55f)
        else -> tokens.control
    }
    val shape = RoundedCornerShape(WallRadius.pill)
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .clip(shape)
            .background(chipColor)
            .border(1.dp, if (selected) tokens.highContrastCta else tokens.border, shape)
            .clickable(onClick = feedbackClick(onClick))
            .then(
                if (accessibilityLabel != null) {
                    Modifier.semantics { contentDescription = accessibilityLabel }
                } else Modifier
            )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (selected) tokens.onHighContrastCta else tokens.textSecondary,
                    modifier = Modifier.size(14.dp)
                )
            }
            if (!label.isNullOrEmpty()) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (selected) tokens.onHighContrastCta else tokens.textSecondary
                )
            }
            if (count != null && count > 0) {
                Text(
                    text = "$count",
                    style = MaterialTheme.typography.labelSmall.tabular,
                    color = if (selected) tokens.onHighContrastCta.copy(alpha = 0.78f) else tokens.textSecondary.copy(alpha = 0.75f)
                )
            }
        }
    }
}

@Composable
private fun SearchResultRow(
    wallpaper: Wallpaper,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onClick: () -> Unit
) {
    val tokens = WallTheme.tokens
    val context = LocalContext.current
    val title = remember(wallpaper.fileName, wallpaper.data?.title) {
        wallpaper.data?.title?.takeIf { it.isNotBlank() }
            ?: wallpaper.fileName.substringBeforeLast('.')
    }
    val subtitle = remember(wallpaper.resolution, wallpaper.orientation, wallpaper.category) {
        listOfNotNull(
            wallpaper.resolution.takeIf { it.isNotBlank() },
            wallpaper.orientation.takeIf { it.isNotBlank() },
            wallpaper.category.takeIf { it.isNotBlank() }
        ).joinToString(" · ")
    }

    Surface(
        onClick = feedbackClick(onClick),
        shape = RoundedCornerShape(14.dp),
        color = Color.Transparent,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            val imageRequest = remember(wallpaper.cacheUrl, context) {
                ImageRequest.Builder(context)
                    .data(wallpaper.cacheUrl)
                    .size(160, 160)
                    .precision(Precision.INEXACT)
                    .bitmapConfig(Bitmap.Config.RGB_565)
                    .crossfade(140)
                    .build()
            }
            AsyncImage(
                model = imageRequest,
                contentDescription = title,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(52.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(tokens.control)
                    .border(1.dp, tokens.border, RoundedCornerShape(10.dp))
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium),
                    color = tokens.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (subtitle.isNotBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            IconButton(
                onClick = feedbackClick(onToggleFavorite),
                modifier = Modifier.size(36.dp)
            ) {
                Icon(
                    imageVector = if (isFavorite) WallIcons.HeartFilled else WallIcons.HeartOutlined,
                    contentDescription = if (isFavorite) "Remove favorite" else "Add favorite",
                    tint = if (isFavorite) tokens.accent else tokens.textSecondary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun SearchGridTile(
    wallpaper: Wallpaper,
    onClick: () -> Unit
) {
    val tokens = WallTheme.tokens
    val context = LocalContext.current
    val title = remember(wallpaper.fileName, wallpaper.data?.title) {
        wallpaper.data?.title?.takeIf { it.isNotBlank() }
            ?: wallpaper.fileName.substringBeforeLast('.')
    }
    val imageRequest = remember(wallpaper.cacheUrl, context) {
        ImageRequest.Builder(context)
            .data(wallpaper.cacheUrl)
            .size(360, 480)
            .precision(Precision.INEXACT)
            .bitmapConfig(Bitmap.Config.RGB_565)
            .crossfade(140)
            .build()
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(0.75f)
            .clip(RoundedCornerShape(14.dp))
            .background(tokens.control)
            .border(1.dp, tokens.border, RoundedCornerShape(14.dp))
            .clickable(onClick = feedbackClick(onClick))
    ) {
        AsyncImage(
            model = imageRequest,
            contentDescription = title,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(Color.Black.copy(alpha = 0.56f))
                .padding(horizontal = 10.dp, vertical = 8.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
