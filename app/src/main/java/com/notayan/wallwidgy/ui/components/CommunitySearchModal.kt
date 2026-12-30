package com.notayan.wallwidgy.ui.components

import androidx.activity.compose.PredictiveBackHandler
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
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import com.notayan.wallwidgy.community.COMMUNITY_CATEGORIES
import com.notayan.wallwidgy.community.CommunitySubmission
import com.notayan.wallwidgy.community.needsAuthHeaderForUrl
import com.notayan.wallwidgy.community.resolveMediaUrl
import com.notayan.wallwidgy.ui.icons.Category
import com.notayan.wallwidgy.ui.icons.Image
import com.notayan.wallwidgy.ui.icons.ImageSearch
import com.notayan.wallwidgy.ui.icons.WallIcons
import com.notayan.wallwidgy.ui.components.backdrop.backdrops.LayerBackdrop
import com.notayan.wallwidgy.ui.theme.WallTheme
import com.notayan.wallwidgy.ui.theme.tabular
import com.notayan.wallwidgy.ui.viewmodel.WallpaperViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun CommunitySearchModal(
    backdrop: LayerBackdrop? = null,
    visible: Boolean,
    viewModel: WallpaperViewModel,
    onDismiss: () -> Unit,
    onSelectSubmission: (CommunitySubmission, List<CommunitySubmission>) -> Unit
) {
    val tokens = WallTheme.tokens
    val focusManager = LocalFocusManager.current
    val focusRequester = remember { FocusRequester() }
    val scope = rememberCoroutineScope()
    val client = viewModel.communityClient

    val predictiveBackProgress = remember { Animatable(0f) }

    PredictiveBackHandler(enabled = visible) { progressFlow ->
        try {
            progressFlow.collect { backEvent ->
                predictiveBackProgress.snapTo(backEvent.progress)
            }
            focusManager.clearFocus()
            predictiveBackProgress.snapTo(0f)
            onDismiss()
        } catch (_: CancellationException) {
            predictiveBackProgress.animateTo(0f, spring(dampingRatio = 0.86f, stiffness = 420f))
        }
    }

    var query by rememberSaveable { mutableStateOf("") }
    var orientationFilter by rememberSaveable { mutableStateOf("All") }
    var activeCategory by rememberSaveable { mutableStateOf("All") }
    var isGridView by rememberSaveable { mutableStateOf(false) }

    var mediaToken by remember { mutableStateOf<String?>(null) }
    var results by remember { mutableStateOf<List<CommunitySubmission>>(emptyList()) }
    var allLoaded by remember { mutableStateOf<List<CommunitySubmission>>(emptyList()) }
    var isLoading by remember { mutableStateOf(false) }

    val listState = rememberLazyListState()
    val gridState = rememberLazyGridState()

    val counts = remember(allLoaded) {
        var desktop = 0
        for (it in allLoaded) {
            if (it.orientation.equals("Desktop", ignoreCase = true)) desktop++
        }
        Triple(allLoaded.size, desktop, allLoaded.size - desktop)
    }

    LaunchedEffect(visible) {
        if (visible) {
            mediaToken = client.getMediaAccessToken()
            if (query.isEmpty() && activeCategory == "All") {
                runCatching { focusRequester.requestFocus() }
            }
        }
    }

    LaunchedEffect(visible, query, orientationFilter, activeCategory) {
        if (!visible) return@LaunchedEffect
        val trimmed = query.trim()
        if (trimmed.isNotEmpty()) delay(220)
        isLoading = true
        client.listCommunity(
            category = activeCategory,
            orientation = orientationFilter,
            sort = "newest",
            query = trimmed,
            limit = 60
        ).onSuccess { res ->
            results = res.items
            if (trimmed.isEmpty() && orientationFilter == "All" && activeCategory == "All") {
                allLoaded = res.items
            }
        }
        isLoading = false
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
                    // Top search input bar (matches InteractiveSearchModal)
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
                                    text = "Search community...",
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

                        if (query.isNotEmpty() || activeCategory != "All") {
                            Surface(
                                onClick = {
                                    query = ""
                                    activeCategory = "All"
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
                        CommunitySearchChip(
                            label = "All",
                            count = counts.first,
                            selected = orientationFilter == "All" && activeCategory == "All",
                            onClick = {
                                orientationFilter = "All"
                                activeCategory = "All"
                            }
                        )
                        CommunitySearchChip(
                            label = null,
                            accessibilityLabel = "Desktop",
                            count = counts.second,
                            icon = WallIcons.Monitor,
                            selected = orientationFilter == "Desktop",
                            onClick = {
                                orientationFilter = if (orientationFilter == "Desktop") "All" else "Desktop"
                            }
                        )
                        CommunitySearchChip(
                            label = null,
                            accessibilityLabel = "Mobile",
                            count = counts.third,
                            icon = WallIcons.Phone,
                            selected = orientationFilter == "Mobile",
                            onClick = {
                                orientationFilter = if (orientationFilter == "Mobile") "All" else "Mobile"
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
                        items(COMMUNITY_CATEGORIES, key = { it }) { cat ->
                            val selected = activeCategory == cat
                            CommunitySearchChip(
                                label = cat,
                                selected = selected,
                                onClick = {
                                    activeCategory = if (selected) "All" else cat
                                }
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
                            text = "COMMUNITY",
                            style = MaterialTheme.typography.labelSmall,
                            color = tokens.textSecondary
                        )
                        Text(
                            text = if (isLoading && results.isEmpty()) "Searching..." else "${results.size} found",
                            style = MaterialTheme.typography.labelSmall.tabular,
                            color = tokens.textSecondary
                        )
                    }

                    when {
                        isLoading && results.isEmpty() -> {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth(),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(
                                    color = tokens.accent,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                        }
                        results.isEmpty() -> {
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
                                    message = "Try another keyword, category, or orientation.",
                                    actionLabel = if (query.isNotEmpty() || activeCategory != "All" || orientationFilter != "All") "Clear filters" else null,
                                    onAction = {
                                        query = ""
                                        activeCategory = "All"
                                        orientationFilter = "All"
                                    }
                                )
                            }
                        }
                        else -> {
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
                                label = "comm_search_layout_toggle"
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
                                        items(items = results, key = { it.id }) { item ->
                                            CommunitySearchGridTile(
                                                item = item,
                                                baseUrl = client.baseUrl,
                                                mediaToken = mediaToken,
                                                onClick = {
                                                    focusManager.clearFocus()
                                                    onSelectSubmission(item, results)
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
                                        items(items = results, key = { it.id }) { item ->
                                            CommunitySearchResultRow(
                                                item = item,
                                                baseUrl = client.baseUrl,
                                                mediaToken = mediaToken,
                                                onToggleLike = {
                                                    if (item.status == "approved") {
                                                        scope.launch {
                                                            client.toggleLike(item.id).onSuccess { likeRes ->
                                                                val patch: (CommunitySubmission) -> CommunitySubmission = {
                                                                    if (it.id == item.id) it.copy(
                                                                        likedByMe = likeRes.liked,
                                                                        likeCount = likeRes.likeCount
                                                                    ) else it
                                                                }
                                                                results = results.map(patch)
                                                                allLoaded = allLoaded.map(patch)
                                                            }
                                                        }
                                                    }
                                                },
                                                onClick = {
                                                    focusManager.clearFocus()
                                                    onSelectSubmission(item, results)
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
}

@Composable
private fun CommunitySearchChip(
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
private fun CommunitySearchResultRow(
    item: CommunitySubmission,
    baseUrl: String,
    mediaToken: String?,
    onToggleLike: () -> Unit,
    onClick: () -> Unit
) {
    val tokens = WallTheme.tokens
    val context = LocalContext.current
    val resolvedThumb = remember(item.thumbUrl, baseUrl) { resolveMediaUrl(item.thumbUrl, baseUrl) }
    val imageRequest = remember(resolvedThumb, mediaToken, context) {
        ImageRequest.Builder(context)
            .data(resolvedThumb)
            .size(160, 160)
            .apply {
                if (needsAuthHeaderForUrl(resolvedThumb) && !mediaToken.isNullOrBlank()) {
                    addHeader("Authorization", "Bearer $mediaToken")
                }
            }
            .precision(Precision.INEXACT)
            .allowRgb565(true)
            .crossfade(140)
            .build()
    }
    val subtitle = remember(item.width, item.height, item.orientation, item.author.name) {
        "${item.width}×${item.height} · ${item.orientation} · ${item.author.name}"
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
            AsyncImage(
                model = imageRequest,
                contentDescription = item.title,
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
                    text = item.title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium),
                    color = tokens.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (item.status == "approved") {
                IconButton(
                    onClick = feedbackClick(onToggleLike),
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = if (item.likedByMe) WallIcons.HeartFilled else WallIcons.HeartOutlined,
                        contentDescription = if (item.likedByMe) "Remove like" else "Like",
                        tint = if (item.likedByMe) tokens.accent else tokens.textSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun CommunitySearchGridTile(
    item: CommunitySubmission,
    baseUrl: String,
    mediaToken: String?,
    onClick: () -> Unit
) {
    val tokens = WallTheme.tokens
    val context = LocalContext.current
    val resolvedThumb = remember(item.thumbUrl, baseUrl) { resolveMediaUrl(item.thumbUrl, baseUrl) }
    val imageRequest = remember(resolvedThumb, mediaToken, context) {
        ImageRequest.Builder(context)
            .data(resolvedThumb)
            .size(360, 480)
            .apply {
                if (needsAuthHeaderForUrl(resolvedThumb) && !mediaToken.isNullOrBlank()) {
                    addHeader("Authorization", "Bearer $mediaToken")
                }
            }
            .precision(Precision.INEXACT)
            .allowRgb565(true)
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
            contentDescription = item.title,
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
                text = item.title,
                style = MaterialTheme.typography.labelMedium,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
