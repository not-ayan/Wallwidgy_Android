package com.notayan.wallwidgy.ui.screens

import android.os.Build

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.FilterChip
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import com.notayan.wallwidgy.diagnostics.CrashLogEntry
import com.notayan.wallwidgy.diagnostics.CrashReporter
import com.notayan.wallwidgy.ui.components.LocalWallFeedback
import com.notayan.wallwidgy.ui.components.LogViewerDialog
import com.notayan.wallwidgy.ui.components.VerticalLazyListScrollbar
import com.notayan.wallwidgy.ui.components.VerticalStaggeredGridScrollbar
import com.notayan.wallwidgy.ui.components.WallCircleIconButton
import com.notayan.wallwidgy.ui.components.WallHairlineCard
import com.notayan.wallwidgy.ui.components.WallHairlineDivider
import com.notayan.wallwidgy.ui.components.WallPrimaryPillButton
import com.notayan.wallwidgy.ui.components.WallRadius
import com.notayan.wallwidgy.ui.components.WallScreenHeader
import com.notayan.wallwidgy.ui.components.WallSecondaryPillButton
import com.notayan.wallwidgy.ui.components.WallSectionHeading
import com.notayan.wallwidgy.ui.components.WallSwitch
import com.notayan.wallwidgy.ui.components.rememberWallLayout
import com.notayan.wallwidgy.ui.icons.BugReport
import com.notayan.wallwidgy.ui.icons.Code
import com.notayan.wallwidgy.ui.icons.DeleteOutline
import com.notayan.wallwidgy.ui.icons.Download
import com.notayan.wallwidgy.ui.icons.WallIcons
import com.notayan.wallwidgy.ui.icons.HelpOutline
import com.notayan.wallwidgy.ui.icons.Image
import com.notayan.wallwidgy.ui.icons.Link
import com.notayan.wallwidgy.ui.icons.OpenInNew
import com.notayan.wallwidgy.ui.icons.Schedule
import com.notayan.wallwidgy.ui.icons.Shield
import com.notayan.wallwidgy.ui.icons.SystemUpdate
import com.notayan.wallwidgy.ui.icons.WarningAmber
import com.notayan.wallwidgy.R
import com.notayan.wallwidgy.auth.AuthState
import com.notayan.wallwidgy.network.DohMode
import com.notayan.wallwidgy.ui.theme.AppIconManager
import com.notayan.wallwidgy.ui.theme.AppIconOption
import com.notayan.wallwidgy.ui.theme.WallTheme
import com.notayan.wallwidgy.ui.theme.tabular
import com.notayan.wallwidgy.ui.viewmodel.UpdateState
import com.notayan.wallwidgy.ui.viewmodel.WallpaperViewModel
import com.notayan.wallwidgy.update.UpdateManager
import coil.compose.AsyncImage
import coil.imageLoader
import coil.request.ImageRequest
import coil.size.Precision
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Calendar
import kotlin.math.roundToInt

@OptIn(coil.annotation.ExperimentalCoilApi::class)
@Composable
private fun FeedAndPreviewSettingsSection(viewModel: WallpaperViewModel) {
    val tokens = WallTheme.tokens
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val heroHeaderEnabled = viewModel.heroHeaderEnabled.collectAsState().value
    val autoHdLoadEnabled = viewModel.autoHdLoadEnabled.collectAsState().value
    var cacheRefreshTick by remember { mutableStateOf(0) }
    var isClearingCache by remember { mutableStateOf(false) }
    val cacheBytes by produceState(initialValue = 0L, context, cacheRefreshTick) {
        value = withContext(Dispatchers.IO) {
            directorySizeBytes(java.io.File(context.cacheDir, "coil_cache")) +
                directorySizeBytes(java.io.File(context.cacheDir, "http_cache"))
        }
    }
    val cacheLabel = remember(cacheBytes) {
        if (cacheBytes <= 0L) "Empty" else UpdateManager.formatBytes(cacheBytes)
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        WallSectionHeading(title = "Feed and previews")

        WallHairlineCard(contentPadding = PaddingValues(16.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SettingsToggleRow(
                    title = "Hero banner header",
                    subtitle = "Show the auto-scrolling banner on Home",
                    checked = heroHeaderEnabled,
                    onCheckedChange = viewModel::setHeroHeaderEnabled
                )
                SettingsToggleRow(
                    title = "Auto-load full resolution",
                    subtitle = "Load full quality automatically on open",
                    checked = autoHdLoadEnabled,
                    onCheckedChange = viewModel::setAutoHdLoadEnabled
                )
                Surface(
                    shape = RoundedCornerShape(WallRadius.control),
                    color = tokens.control,
                    border = BorderStroke(1.dp, tokens.border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "Image & feed cache",
                                style = MaterialTheme.typography.titleSmall,
                                color = tokens.textPrimary
                            )
                            Text(
                                text = "$cacheLabel used on device",
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.textSecondary
                            )
                        }
                        WallSecondaryPillButton(
                            text = if (isClearingCache) "Clearing..." else "Clear",
                            onClick = {
                                if (!isClearingCache) {
                                    isClearingCache = true
                                    scope.launch {
                                        withContext(Dispatchers.IO) {
                                            runCatching {
                                                context.imageLoader.memoryCache?.clear()
                                                context.imageLoader.diskCache?.clear()
                                                java.io.File(context.cacheDir, "coil_cache").deleteRecursively()
                                                java.io.File(context.cacheDir, "http_cache").deleteRecursively()
                                            }
                                        }
                                        cacheRefreshTick++
                                        isClearingCache = false
                                        Toast.makeText(context, "Cache cleared", Toast.LENGTH_SHORT).show()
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

private fun directorySizeBytes(dir: java.io.File): Long {
    if (!dir.exists()) return 0L
    if (dir.isFile) return dir.length()
    val children = dir.listFiles() ?: return 0L
    var total = 0L
    for (child in children) {
        total += directorySizeBytes(child)
    }
    return total
}

@Composable
private fun NetworkDohSection(viewModel: WallpaperViewModel) {
    val tokens = WallTheme.tokens
    val dohMode by viewModel.dohMode.collectAsState()
    val dohStatus by viewModel.dohStatus.collectAsState()
    val testMessage by viewModel.dohTestMessage.collectAsState()
    val isTesting by viewModel.isTestingDoh.collectAsState()

    val (badgeLabel, badgeColor) = when {
        dohMode == DohMode.OFF -> "System" to tokens.textSecondary
        dohStatus.usingMirrorForRaw -> "${dohStatus.activeEndpoint} + CDN" to tokens.accent
        dohStatus.proxyEngaged -> "${dohStatus.activeEndpoint} Active" to tokens.accent
        else -> "Standby" to tokens.textSecondary
    }

    val statusText = when {
        dohMode == DohMode.OFF -> "Using system DNS only; DoH failover is off."
        dohStatus.usingMirrorForRaw -> "raw.githubusercontent.com blocked -> using ${dohStatus.activeEndpoint} + jsDelivr mirror."
        dohStatus.proxyEngaged && dohMode == DohMode.ALWAYS -> "Routing DNS requests directly through ${dohStatus.activeEndpoint} DoH."
        dohStatus.proxyEngaged -> "Failover engaged -> routing requests via ${dohStatus.activeEndpoint} DoH."
        else -> "Connects to 1.1.1.1 automatically if raw.githubusercontent.com fails."
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        WallSectionHeading(title = "Connection and DoH")

        WallHairlineCard(contentPadding = PaddingValues(16.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "DNS over HTTPS",
                        style = MaterialTheme.typography.titleSmall,
                        color = tokens.textPrimary
                    )
                    Surface(
                        shape = RoundedCornerShape(WallRadius.pill),
                        color = tokens.control,
                        border = BorderStroke(1.dp, tokens.border)
                    ) {
                        Text(
                            text = badgeLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = badgeColor,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                Text(
                    text = statusText + " Cloudflare (1.1.1.1, 1.0.0.1) is tried first, followed by Google (8.8.8.8, 8.8.4.4) if needed.",
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.textSecondary
                )

                DohModeSegmentedPill(
                    selectedMode = dohMode,
                    onSelectMode = { viewModel.setDohMode(it) }
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val footerText = testMessage ?: dohStatus.lastLatencyMs?.let { "Last 1.1.1.1 lookup: $it ms" } ?: "Port 443 · RFC 8484"
                    Text(
                        text = footerText,
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.textSecondary,
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 10.dp),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Surface(
                        onClick = { if (!isTesting) viewModel.testDohConnection() },
                        enabled = !isTesting,
                        shape = RoundedCornerShape(WallRadius.pill),
                        color = tokens.control,
                        border = BorderStroke(1.dp, tokens.border)
                    ) {
                        Text(
                            text = if (isTesting) "Testing..." else "Test 1.1.1.1",
                            style = MaterialTheme.typography.labelMedium,
                            color = tokens.textPrimary,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DohModeSegmentedPill(
    selectedMode: DohMode,
    onSelectMode: (DohMode) -> Unit
) {
    val tokens = WallTheme.tokens
    val options = DohMode.entries
    val selectedIndex = options.indexOf(selectedMode).coerceAtLeast(0)
    val slideState = animateFloatAsState(
        targetValue = selectedIndex.toFloat(),
        animationSpec = spring(dampingRatio = 0.88f, stiffness = 420f),
        label = "dohModeSlide"
    )

    Surface(
        shape = RoundedCornerShape(WallRadius.pill),
        color = tokens.control,
        border = BorderStroke(1.dp, tokens.border),
        modifier = Modifier
            .fillMaxWidth()
            .height(42.dp)
    ) {
        Layout(
            modifier = Modifier
                .fillMaxSize()
                .padding(4.dp),
            content = {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(WallRadius.pill))
                        .background(tokens.accent.copy(alpha = 0.20f))
                        .border(
                            width = 1.dp,
                            color = tokens.accent.copy(alpha = 0.42f),
                            shape = RoundedCornerShape(WallRadius.pill)
                        )
                )
                options.forEachIndexed { index, option ->
                    val selected = index == selectedIndex
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(WallRadius.pill))
                            .clickable(
                                interactionSource = null,
                                indication = null,
                                onClick = { onSelectMode(option) }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = option.label,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                            ),
                            color = if (selected) tokens.accent else tokens.textSecondary,
                            maxLines = 1
                        )
                    }
                }
            }
        ) { measurables, constraints ->
            val count = options.size
            val gapPx = 4.dp.roundToPx()
            val usableWidth = (constraints.maxWidth - gapPx * (count - 1)).coerceAtLeast(count)
            val segWidth = usableWidth / count
            val heightPx = constraints.maxHeight

            val p = slideState.value.coerceIn(0f, (count - 1).toFloat())
            val indX = ((segWidth + gapPx) * p).roundToInt()

            val indicatorPlaceable = measurables[0].measure(Constraints.fixed(segWidth, heightPx))
            val optionPlaceables = (0 until count).map { i ->
                val w = if (i == count - 1) (usableWidth - segWidth * (count - 1)).coerceAtLeast(1) else segWidth
                measurables[i + 1].measure(Constraints.fixed(w, heightPx))
            }

            layout(constraints.maxWidth, heightPx) {
                indicatorPlaceable.placeRelative(indX, 0)
                for (i in 0 until count) {
                    optionPlaceables[i].placeRelative(i * (segWidth + gapPx), 0)
                }
            }
        }
    }
}

@Composable
private fun SettingsToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    enabled: Boolean = true
) {
    val tokens = WallTheme.tokens
    val feedback = LocalWallFeedback.current
    Surface(
        onClick = {
            if (enabled) {
                feedback?.select()
                onCheckedChange(!checked)
            }
        },
        enabled = enabled,
        shape = RoundedCornerShape(WallRadius.control),
        color = tokens.control,
        border = BorderStroke(1.dp, tokens.border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = tokens.textPrimary
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.textSecondary
                )
            }
            WallSwitch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                enabled = enabled
            )
        }
    }
}

private enum class AboutSectionKey {
    Updates,
    Count,
    FeedPreview,
    Sources,
    Network,
    Platform,
    AntiFilter,
    GeminiVision,
    Creator,
    Appearance,
    Diagnostics,
    Api,
    Legal
}

private val WideAboutSections = buildList {
    add(AboutSectionKey.Updates)
    add(AboutSectionKey.Count)
    add(AboutSectionKey.FeedPreview)
    add(AboutSectionKey.Sources)
    add(AboutSectionKey.Network)
    add(AboutSectionKey.Platform)
    add(AboutSectionKey.AntiFilter)
    add(AboutSectionKey.GeminiVision)
    add(AboutSectionKey.Creator)
    add(AboutSectionKey.Appearance)
    add(AboutSectionKey.Diagnostics)
    add(AboutSectionKey.Api)
    add(AboutSectionKey.Legal)
}

private val CompactAboutSections = buildList {
    add(AboutSectionKey.Updates)
    add(AboutSectionKey.Count)
    add(AboutSectionKey.FeedPreview)
    add(AboutSectionKey.Sources)
    add(AboutSectionKey.Network)
    add(AboutSectionKey.AntiFilter)
    add(AboutSectionKey.GeminiVision)
    add(AboutSectionKey.Appearance)
    add(AboutSectionKey.Platform)
    add(AboutSectionKey.Diagnostics)
    add(AboutSectionKey.Creator)
    add(AboutSectionKey.Api)
    add(AboutSectionKey.Legal)
}

@Composable
private fun AboutSectionContent(
    section: AboutSectionKey,
    viewModel: WallpaperViewModel,
    context: Context,
    creatorAge: Int,
    isBirthday: Boolean
) {
    when (section) {
        AboutSectionKey.Updates -> VersionUpdatesSection(viewModel = viewModel, context = context)
        AboutSectionKey.Count -> WallpaperCountCard(viewModel = viewModel)
        AboutSectionKey.FeedPreview -> FeedAndPreviewSettingsSection(viewModel = viewModel)
        AboutSectionKey.Sources -> IndexManagementSection(viewModel = viewModel, context = context)
        AboutSectionKey.Network -> NetworkDohSection(viewModel = viewModel)
        AboutSectionKey.Platform -> PlatformSection()
        AboutSectionKey.AntiFilter -> AntiFilterSection(viewModel = viewModel)
        AboutSectionKey.GeminiVision -> GeminiVisionKeySection(viewModel = viewModel, context = context)
        AboutSectionKey.Creator -> CreatorSection(
            creatorAge = creatorAge,
            isBirthday = isBirthday,
            onOpenGithub = { openUrl(context, "https://github.com/not-ayan") },
            onOpenEmail = { openEmail(context, "notayan99@gmail.com") },
            onOpenTelegram = { openUrl(context, "https://t.me/Not_ayan99") }
        )
        AboutSectionKey.Appearance -> AppearanceSection(viewModel = viewModel, context = context)
        AboutSectionKey.Diagnostics -> DiagnosticsSection(context = context)
        AboutSectionKey.Api -> DeveloperApiSection(
            onOpenDocs = { openUrl(context, "https://wallwidgy.vercel.app/api") }
        )
        AboutSectionKey.Legal -> LegalSection()
    }
}

@Composable
fun AboutScreen(
    viewModel: WallpaperViewModel,
    onBack: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val tokens = WallTheme.tokens
    val layout = rememberWallLayout()
    val isBirthday = remember { isTodayBirthday(10, 31) }
    val creatorAge = remember { calculateAge(2002, 10, 31) }

    LaunchedEffect(Unit) {
        viewModel.dismissSettingsHint()
    }

    Column(modifier = Modifier.fillMaxSize()) {
        if (onBack != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = layout.horizontalPadding, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                WallCircleIconButton(
                    icon = WallIcons.ArrowBack,
                    contentDescription = "Back",
                    onClick = onBack
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Settings & about",
                        style = MaterialTheme.typography.headlineMedium,
                        color = tokens.textPrimary
                    )
                    Text(
                        text = "App updates, sources, theme, and creator info",
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.textSecondary
                    )
                }
            }
        } else {
            WallScreenHeader(
                title = "Settings & about",
                subtitle = "App updates, sources, theme, and creator info",
                horizontalPadding = layout.horizontalPadding
            )
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.TopCenter
        ) {
            if (layout.isWide) {
                val gridState = rememberLazyStaggeredGridState()
                LazyVerticalStaggeredGrid(
                    state = gridState,
                    columns = StaggeredGridCells.Fixed(2),
                    modifier = Modifier
                        .widthIn(max = 1080.dp)
                        .fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = layout.horizontalPadding,
                        end = layout.horizontalPadding,
                        top = 8.dp,
                        bottom = 28.dp + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
                    ),
                    horizontalArrangement = Arrangement.spacedBy(20.dp),
                    verticalItemSpacing = 20.dp
                ) {
                    items(
                        count = WideAboutSections.size,
                        key = { WideAboutSections[it].name },
                        contentType = { WideAboutSections[it] }
                    ) { index ->
                        AboutSectionContent(
                            section = WideAboutSections[index],
                            viewModel = viewModel,
                            context = context,
                            creatorAge = creatorAge,
                            isBirthday = isBirthday
                        )
                    }
                }
                VerticalStaggeredGridScrollbar(gridState = gridState)
            } else {
                val listState = rememberLazyListState()
                val navBottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = layout.horizontalPadding,
                        end = layout.horizontalPadding,
                        top = 8.dp,
                        bottom = 100.dp + navBottomInset
                    ),
                    verticalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    items(
                        count = CompactAboutSections.size,
                        key = { CompactAboutSections[it].name },
                        contentType = { CompactAboutSections[it] }
                    ) { index ->
                        AboutSectionContent(
                            section = CompactAboutSections[index],
                            viewModel = viewModel,
                            context = context,
                            creatorAge = creatorAge,
                            isBirthday = isBirthday
                        )
                    }
                }
                VerticalLazyListScrollbar(
                    listState = listState,
                    bottomPadding = 86.dp + navBottomInset
                )
            }
        }
    }
}

@Composable
private fun VersionUpdatesSection(
    viewModel: WallpaperViewModel,
    context: Context
) {
    val tokens = WallTheme.tokens
    val updateState by viewModel.updateState.collectAsState()
    val currentVersion by produceState(initialValue = "...") {
        value = withContext(Dispatchers.IO) { UpdateManager.getCurrentVersion(context) }
    }

    WallHairlineCard(contentPadding = PaddingValues(16.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .background(tokens.control, RoundedCornerShape(WallRadius.control))
                        .border(1.dp, tokens.border, RoundedCornerShape(WallRadius.control)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.SystemUpdate,
                        contentDescription = null,
                        tint = tokens.textSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(
                        text = "Wallwidgy",
                        style = MaterialTheme.typography.titleMedium,
                        color = tokens.textPrimary
                    )
                    Text(
                        text = "v$currentVersion",
                        style = MaterialTheme.typography.bodySmall.tabular,
                        color = tokens.textSecondary
                    )
                }
            }

            if (!com.notayan.wallwidgy.BuildConfig.ENABLE_SELF_UPDATER) {
                StatusBadgePill(label = "F-Droid", color = tokens.textSecondary)
            } else when (updateState) {
                is UpdateState.Checking -> {
                    CircularProgressIndicator(
                        color = tokens.accent,
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp
                    )
                }
                is UpdateState.UpdateAvailable -> {
                    StatusBadgePill(label = "Update available", color = tokens.accent)
                }
                is UpdateState.ReadyToInstall -> {
                    StatusBadgePill(label = "Ready", color = Color(0xFF4CAF50))
                }
                is UpdateState.UpToDate -> {
                    StatusBadgePill(label = "Up to date", color = Color(0xFF4CAF50))
                }
                else -> {}
            }
        }

        if (!com.notayan.wallwidgy.BuildConfig.ENABLE_SELF_UPDATER) {
            Spacer(Modifier.height(10.dp))
            Text(
                text = "Updates for this build are delivered through F-Droid.",
                style = MaterialTheme.typography.bodySmall,
                color = tokens.textSecondary
            )
            return@WallHairlineCard
        }

        when (val state = updateState) {
            is UpdateState.Idle -> {
                Spacer(Modifier.height(16.dp))
                WallSecondaryPillButton(
                    text = "Check for updates",
                    icon = Icons.Outlined.Refresh,
                    onClick = { viewModel.checkForUpdates(context) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
            is UpdateState.Checking -> {
                Spacer(Modifier.height(14.dp))
                Text(
                    text = "Checking for new releases...",
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.textSecondary
                )
            }
            is UpdateState.UpToDate -> {
                Spacer(Modifier.height(12.dp))
                Text(
                    text = "Running the latest build.",
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.textSecondary
                )
                Spacer(Modifier.height(12.dp))
                WallSecondaryPillButton(
                    text = "Check again",
                    onClick = { viewModel.checkForUpdates(context) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
            is UpdateState.UpdateAvailable -> {
                val sizeStr = remember(state.assetSizeBytes) { UpdateManager.formatBytes(state.assetSizeBytes) }
                Spacer(Modifier.height(14.dp))
                Text(
                    text = if (sizeStr.isNotEmpty()) {
                        "${state.latestVersion} · $sizeStr ready to download."
                    } else {
                        "Version ${state.latestVersion} is ready to download."
                    },
                    style = MaterialTheme.typography.bodyMedium.tabular,
                    color = tokens.textPrimary
                )
                if (!state.releaseNotes.isNullOrBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = state.releaseNotes,
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.textSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    WallSecondaryPillButton(
                        text = "View details",
                        onClick = { viewModel.openUpdateScreen() },
                        modifier = Modifier.weight(1f)
                    )
                    WallPrimaryPillButton(
                        text = "Download",
                        icon = Icons.Outlined.Download,
                        onClick = { viewModel.startDownload(context, state.downloadUrl) },
                        modifier = Modifier.weight(1.2f)
                    )
                }
            }
            is UpdateState.Downloading -> {
                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Downloading ${state.latestVersion}",
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.textPrimary
                    )
                    Text(
                        text = if (state.progress >= 0) "${state.progress}%" else "...",
                        style = MaterialTheme.typography.bodySmall.tabular,
                        color = tokens.accent
                    )
                }
                Spacer(Modifier.height(8.dp))
                if (state.progress >= 0) {
                    LinearProgressIndicator(
                        progress = { (state.progress / 100f).coerceIn(0f, 1f) },
                        color = tokens.accent,
                        trackColor = tokens.control,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(WallRadius.pill))
                    )
                } else {
                    LinearProgressIndicator(
                        color = tokens.accent,
                        trackColor = tokens.control,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(WallRadius.pill))
                    )
                }
                Spacer(Modifier.height(12.dp))
                WallSecondaryPillButton(
                    text = "Cancel",
                    onClick = { viewModel.cancelUpdateDownload() },
                    modifier = Modifier.fillMaxWidth()
                )
            }
            is UpdateState.ReadyToInstall -> {
                Spacer(Modifier.height(14.dp))
                WallPrimaryPillButton(
                    text = "Install update",
                    icon = Icons.Outlined.CheckCircle,
                    onClick = {
                        if (!UpdateManager.canRequestPackageInstalls(context)) {
                            viewModel.openUpdateScreen()
                        } else {
                            viewModel.installUpdate(context, state.apkFile)
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
            is UpdateState.Error -> {
                Spacer(Modifier.height(12.dp))
                Text(
                    text = "Update check failed: ${state.message}",
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.danger
                )
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    WallSecondaryPillButton(
                        text = "Dismiss",
                        onClick = { viewModel.resetUpdateState() },
                        modifier = Modifier.weight(1f)
                    )
                    WallPrimaryPillButton(
                        text = "Retry",
                        onClick = { viewModel.checkForUpdates(context) },
                        modifier = Modifier.weight(1.2f)
                    )
                }
            }
        }
    }
}

@Composable
private fun WallpaperCountCard(viewModel: WallpaperViewModel) {
    val tokens = WallTheme.tokens
    val wallpaperCount by viewModel.wallpaperCount.collectAsState()

    WallHairlineCard(contentPadding = PaddingValues(18.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .background(tokens.control, RoundedCornerShape(WallRadius.control)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Image,
                        contentDescription = null,
                        tint = tokens.accent,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Catalog size",
                        style = MaterialTheme.typography.titleMedium,
                        color = tokens.textPrimary
                    )
                    Text(
                        text = "Active wallpapers across sources",
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.textSecondary
                    )
                }
            }
            Text(
                text = "$wallpaperCount",
                style = MaterialTheme.typography.headlineSmall.tabular,
                color = tokens.accent
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun IndexManagementSection(
    viewModel: WallpaperViewModel,
    context: Context
) {
    val tokens = WallTheme.tokens
    val coroutineScope = rememberCoroutineScope()

    val currentDefaultIndexEnabled by viewModel.defaultIndexEnabled.collectAsState()
    val currentCustomIndices by viewModel.customIndices.collectAsState()
    val currentEnabledCustomIndices by viewModel.enabledCustomIndices.collectAsState()

    var localDefaultIndexEnabled by remember(currentDefaultIndexEnabled) { mutableStateOf(currentDefaultIndexEnabled) }
    var localCustomIndices by remember(currentCustomIndices) { mutableStateOf(currentCustomIndices) }
    var localEnabledCustomIndices by remember(currentEnabledCustomIndices) { mutableStateOf(currentEnabledCustomIndices) }

    val onToggleDefault: (Boolean) -> Unit = { localDefaultIndexEnabled = it }
    val onToggleCustom: (String, Boolean) -> Unit = { url, enabled ->
        localEnabledCustomIndices = if (enabled) localEnabledCustomIndices + url else localEnabledCustomIndices - url
    }
    val onRemoveCustom: (String) -> Unit = { url ->
        localCustomIndices = localCustomIndices - url
        localEnabledCustomIndices = localEnabledCustomIndices - url
    }
    val onOpenGuide = remember(context) { { openUrl(context, "https://github.com/not-ayan/custom_index") } }
    val hasChanges = localDefaultIndexEnabled != currentDefaultIndexEnabled ||
        localCustomIndices != currentCustomIndices ||
        localEnabledCustomIndices != currentEnabledCustomIndices
    val onSaveChanges: () -> Unit = {
        coroutineScope.launch {
            viewModel.saveIndexSettings(localDefaultIndexEnabled, localCustomIndices, localEnabledCustomIndices)
            Toast.makeText(context, "Sources updated", Toast.LENGTH_SHORT).show()
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        WallSectionHeading(title = "Wallpaper sources")

        WallHairlineCard(contentPadding = PaddingValues(18.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text(
                    text = "Manage the JSON index feeds used to fetch wallpapers.",
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.textSecondary
                )

                Surface(
                    shape = RoundedCornerShape(WallRadius.control),
                    color = tokens.control,
                    border = BorderStroke(1.dp, tokens.border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.WarningAmber,
                            contentDescription = null,
                            tint = tokens.textSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Disabling or removing an index clears favorites saved from it.",
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.textSecondary
                        )
                    }
                }

                // Default Index Row
                Surface(
                    onClick = { onToggleDefault(!localDefaultIndexEnabled) },
                    shape = RoundedCornerShape(WallRadius.control),
                    color = tokens.control,
                    border = BorderStroke(1.dp, tokens.border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 12.dp)
                        ) {
                            FlowRow(
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "Default index",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = tokens.textPrimary
                                )
                                StatusBadgePill(label = "Built-in", color = tokens.accent)
                            }
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = "github.com/not-ayan/storage/main/index.json",
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        WallSwitch(
                            checked = localDefaultIndexEnabled,
                            onCheckedChange = onToggleDefault
                        )
                    }
                }

                WallHairlineDivider()

                Text(
                    text = "Custom feeds",
                    style = MaterialTheme.typography.labelLarge,
                    color = tokens.textSecondary
                )

                if (localCustomIndices.isEmpty()) {
                    Text(
                        text = "No custom repositories added.",
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.textSecondary
                    )
                } else {
                    localCustomIndices.forEach { url ->
                        val isEnabled = localEnabledCustomIndices.contains(url)
                        val feedTitle = remember(url) {
                            url.substringBeforeLast("/").substringAfterLast("/").ifEmpty { "Custom feed" }
                        }
                        Surface(
                            shape = RoundedCornerShape(WallRadius.control),
                            color = tokens.control,
                            border = BorderStroke(1.dp, tokens.border),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(end = 10.dp)
                                ) {
                                    Text(
                                        text = feedTitle,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = tokens.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = url,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = tokens.textSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    WallSwitch(
                                        checked = isEnabled,
                                        onCheckedChange = { onToggleCustom(url, it) }
                                    )
                                    IconButton(onClick = { onRemoveCustom(url) }) {
                                        Icon(
                                            imageVector = Icons.Outlined.DeleteOutline,
                                            contentDescription = "Remove index",
                                            tint = tokens.danger,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                AddCustomIndexUrlRow(
                    onAdd = { trimmed ->
                        localCustomIndices = localCustomIndices + trimmed
                        localEnabledCustomIndices = localEnabledCustomIndices + trimmed
                    }
                )

                Surface(
                    onClick = onOpenGuide,
                    shape = RoundedCornerShape(WallRadius.control),
                    color = tokens.control,
                    border = BorderStroke(1.dp, tokens.border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.HelpOutline,
                            contentDescription = null,
                            tint = tokens.accent,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "How to create a custom index",
                            style = MaterialTheme.typography.labelLarge,
                            color = tokens.accent
                        )
                        Spacer(Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
                            contentDescription = null,
                            tint = tokens.accent,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }

                if (hasChanges) {
                    WallHairlineDivider()
                    WallPrimaryPillButton(
                        text = "Save sources",
                        icon = Icons.Outlined.CheckCircle,
                        onClick = onSaveChanges,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

@Composable
private fun AddCustomIndexUrlRow(onAdd: (String) -> Unit) {
    val tokens = WallTheme.tokens
    val focusManager = LocalFocusManager.current
    var newIndexUrl by remember { mutableStateOf("") }

    val submitUrl = {
        if (newIndexUrl.isNotBlank()) {
            onAdd(newIndexUrl.trim())
            newIndexUrl = ""
            focusManager.clearFocus()
        }
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        OutlinedTextField(
            value = newIndexUrl,
            onValueChange = { newIndexUrl = it },
            placeholder = {
                Text(
                    text = "Paste index.json URL",
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.textSecondary
                )
            },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { submitUrl() }),
            shape = RoundedCornerShape(WallRadius.control),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = tokens.control,
                unfocusedContainerColor = tokens.control,
                focusedTextColor = tokens.textPrimary,
                unfocusedTextColor = tokens.textPrimary,
                focusedBorderColor = tokens.accent,
                unfocusedBorderColor = tokens.border
            ),
            modifier = Modifier.weight(1f)
        )

        Surface(
            onClick = submitUrl,
            shape = RoundedCornerShape(WallRadius.control),
            color = tokens.accent,
            modifier = Modifier.height(52.dp)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Add,
                    contentDescription = "Add",
                    tint = tokens.onAccent,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "Add",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = tokens.onAccent
                )
            }
        }
    }
}

@Composable
private fun GeminiVisionKeySection(viewModel: WallpaperViewModel, context: Context) {
    val tokens = WallTheme.tokens
    val savedKey by viewModel.geminiApiKey.collectAsState()
    val savedModel by viewModel.geminiModel.collectAsState()
    var draft by remember(savedKey) { mutableStateOf(savedKey) }
    val hasChanges = draft.trim() != savedKey.trim()
    val models = listOf(
        "gemini-3.5-flash" to "3.5 Flash",
        "gemini-3.5-flash-lite" to "3.5 Lite",
        "gemini-3.1-flash-lite" to "3.1 Lite"
    )

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        WallSectionHeading(
            title = "Image search fallback",
            trailing = if (savedKey.isNotBlank()) "Key saved" else "Optional"
        )
        WallHairlineCard(contentPadding = PaddingValues(16.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "If Wallwidgy's vision service is busy or capped, images are sent directly to Google's Gemini API using your own key (not through Wallwidgy servers). The key is encrypted on this device with Android Keystore.",
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.textSecondary
                )
                WallSecondaryPillButton(
                    text = "Get a free key from Google AI Studio",
                    onClick = { openUrl(context, "https://aistudio.google.com/apikey") },
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    models.forEach { (id, label) ->
                        val selected = savedModel == id
                        Surface(
                            onClick = { viewModel.setGeminiModel(id) },
                            shape = RoundedCornerShape(WallRadius.pill),
                            color = if (selected) tokens.highContrastCta else tokens.control,
                            border = BorderStroke(1.dp, if (selected) tokens.highContrastCta else tokens.border),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp)
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) tokens.onHighContrastCta else tokens.textSecondary,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    placeholder = { Text("Paste Gemini API key (AIza...)") },
                    singleLine = true,
                    visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (savedKey.isNotBlank() || draft.isNotBlank()) {
                        WallSecondaryPillButton(
                            text = "Clear",
                            onClick = {
                                draft = ""
                                viewModel.setGeminiApiKey("")
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    WallPrimaryPillButton(
                        text = "Save",
                        enabled = hasChanges,
                        onClick = { viewModel.setGeminiApiKey(draft) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun AntiFilterSection(viewModel: WallpaperViewModel) {
    val tokens = WallTheme.tokens
    val savedRaw by viewModel.excludedKeywordsRaw.collectAsState()
    val savedList by viewModel.excludedKeywords.collectAsState()
    val excludedCount by viewModel.excludedFileNames.collectAsState()
    var draft by remember(savedRaw) { mutableStateOf(savedRaw) }
    val hasChanges = draft.trim() != savedRaw.trim()

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        WallSectionHeading(title = "Hidden keywords")

        WallHairlineCard(contentPadding = PaddingValues(18.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Warning: Experimental and may not work properly. Filtering relies on wallpaper metadata and tags, so some matching wallpapers might still appear or be hidden unintentionally.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )

                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    label = { Text("Words to hide (comma separated)") },
                    placeholder = { Text("e.g. cars, dark, naruto", color = tokens.textSecondary) },
                    singleLine = false,
                    maxLines = 3,
                    shape = RoundedCornerShape(WallRadius.control),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = tokens.accent,
                        unfocusedBorderColor = tokens.border,
                        focusedTextColor = tokens.textPrimary,
                        unfocusedTextColor = tokens.textPrimary,
                        focusedLabelColor = tokens.accent,
                        unfocusedLabelColor = tokens.textSecondary,
                        cursorColor = tokens.accent
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                if (savedList.isNotEmpty()) {
                    Text(
                        text = "Hiding ${excludedCount.size} wallpapers (${savedList.joinToString(", ")})",
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.textSecondary
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (savedRaw.isNotEmpty() || draft.isNotEmpty()) {
                        WallSecondaryPillButton(
                            text = "Clear",
                            onClick = {
                                draft = ""
                                viewModel.setExcludedKeywordsRaw("")
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    WallPrimaryPillButton(
                        text = if (hasChanges) "Save" else "Saved",
                        enabled = hasChanges,
                        onClick = { viewModel.setExcludedKeywordsRaw(draft) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AppearanceSection(
    viewModel: WallpaperViewModel,
    context: Context
) {
    val tokens = WallTheme.tokens
    val coroutineScope = rememberCoroutineScope()

    val frostedGlassEnabled by viewModel.frostedGlassEnabled.collectAsState()
    val useSystemFont by viewModel.useSystemFont.collectAsState()
    val currentMonetEnabled by viewModel.monetEnabled.collectAsState()
    val currentAccentColor by viewModel.customAccentColor.collectAsState()
    val recentColors by viewModel.recentColors.collectAsState()

    var localMonetEnabled by remember(currentMonetEnabled) { mutableStateOf(currentMonetEnabled) }
    var localAccentColor by remember(currentAccentColor) { mutableStateOf(currentAccentColor) }

    val onMonetChange: (Boolean) -> Unit = { localMonetEnabled = it }
    val onAccentChange: (Int) -> Unit = { localAccentColor = it }
    val hasChanges = localMonetEnabled != currentMonetEnabled || localAccentColor != currentAccentColor
    val onSaveTheme: () -> Unit = {
        coroutineScope.launch {
            viewModel.saveThemeSettings(localMonetEnabled, localAccentColor)
            Toast.makeText(context, "Appearance updated", Toast.LENGTH_SHORT).show()
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        WallSectionHeading(title = "Appearance")

        LocalWallFeedback.current?.let { feedback ->
            WallHairlineCard(contentPadding = PaddingValues(18.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SettingsToggleRow(
                        title = "Haptics",
                        subtitle = "Feel taps, selections, and adjustment ticks.",
                        checked = feedback.hapticsEnabled,
                        onCheckedChange = feedback::setHaptics
                    )
                    SettingsToggleRow(
                        title = "Tap sounds",
                        subtitle = "Use media volume for taps and slider ticks. Silent mode and Do Not Disturb mute them.",
                        checked = feedback.soundsEnabled,
                        onCheckedChange = feedback::setSounds
                    )
                }
            }
        }

        WallHairlineCard(contentPadding = PaddingValues(18.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                SettingsToggleRow(
                    title = "Frosted glass",
                    subtitle = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        "Use frosted controls and blur behind floating navigation and search."
                    } else {
                        "Use tinted glass-style surfaces throughout the app."
                    },
                    checked = frostedGlassEnabled,
                    onCheckedChange = viewModel::setFrostedGlassEnabled
                )
                if (frostedGlassEnabled) {
                    Text(
                        "Glass surfaces are tinted from your accent color below.",
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.textSecondary
                    )
                }

                WallHairlineDivider()

                SettingsToggleRow(
                    title = "Use system font",
                    subtitle = "Use your device font. Turn off to use the Aspekta font.",
                    checked = useSystemFont,
                    onCheckedChange = viewModel::setUseSystemFont
                )

                WallHairlineDivider()

                SettingsToggleRow(
                    title = "Dynamic color (Monet)",
                        subtitle = "Derive accent color from system wallpaper on Android 12+.",
                        checked = localMonetEnabled,
                        onCheckedChange = onMonetChange
                    )

                    if (!localMonetEnabled) {
                        WallHairlineDivider()

                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = "Presets and recent",
                                style = MaterialTheme.typography.labelLarge,
                                color = tokens.textSecondary
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                recentColors.forEach { colorInt ->
                                    val color = Color(colorInt)
                                    val isSelected = localAccentColor == colorInt
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(color)
                                            .border(
                                                width = if (isSelected) 2.5.dp else 1.dp,
                                                color = if (isSelected) tokens.textPrimary else tokens.borderStrong,
                                                shape = CircleShape
                                            )
                                            .clickable { onAccentChange(colorInt) },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (isSelected) {
                                            Icon(
                                                imageVector = Icons.Default.Check,
                                                contentDescription = "Selected",
                                                tint = if (color.luminance() > 0.5f) Color.Black else Color.White,
                                                modifier = Modifier.size(15.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        WallHairlineDivider()

                        CustomAccentPickerCard(
                            selectedColorInt = localAccentColor,
                            onAccentChange = onAccentChange
                        )
                    }

                    if (hasChanges) {
                        WallHairlineDivider()
                        WallPrimaryPillButton(
                            text = "Apply theme",
                            icon = Icons.Outlined.CheckCircle,
                            onClick = onSaveTheme,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                WallHairlineDivider()

                AppIconSwitcherBlock(context = context)
            }
        }
    }
}

@Composable
private fun AppIconSwitcherBlock(context: Context) {
    val tokens = WallTheme.tokens
    var selectedIcon by remember { mutableStateOf(AppIconManager.getCurrentIcon(context)) }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = "App icon",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = tokens.textPrimary
            )
            Text(
                text = "Choose your launcher icon. Your home screen may take a moment to refresh.",
                style = MaterialTheme.typography.bodySmall,
                color = tokens.textSecondary
            )
        }

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AppIconOption.entries.forEach { option ->
                val isSelected = selectedIcon == option
                Surface(
                    shape = RoundedCornerShape(WallRadius.control),
                    color = if (isSelected) tokens.accent.copy(alpha = 0.10f) else tokens.control,
                    border = BorderStroke(
                        width = if (isSelected) 1.5.dp else 1.dp,
                        color = if (isSelected) tokens.accent else tokens.border
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(WallRadius.control))
                        .clickable {
                            if (selectedIcon != option) {
                                AppIconManager.setAppIcon(context, option)
                                selectedIcon = option
                                Toast.makeText(
                                    context,
                                    "Switched app icon to ${option.label}",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .border(1.dp, tokens.borderStrong, RoundedCornerShape(12.dp))
                        ) {
                            when (option) {
                                AppIconOption.Og -> {
                                    Image(
                                        painter = painterResource(id = R.drawable.ic_launcher_og_background),
                                        contentDescription = null,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    Image(
                                        painter = painterResource(id = R.drawable.ic_launcher_og_foreground),
                                        contentDescription = option.label,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                                AppIconOption.Winter -> {
                                    Image(
                                        painter = painterResource(id = R.drawable.ic_launcher_winter_background),
                                        contentDescription = null,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    Image(
                                        painter = painterResource(id = R.drawable.ic_launcher_winter_foreground),
                                        contentDescription = option.label,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                                AppIconOption.Neo -> {
                                    Image(
                                        painter = painterResource(id = R.mipmap.ic_launcher_background),
                                        contentDescription = null,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    Image(
                                        painter = painterResource(id = R.drawable.ic_launcher_foreground),
                                        contentDescription = option.label,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            }
                        }

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = option.label,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = tokens.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = option.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = "Selected",
                                tint = tokens.accent,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CustomAccentPickerCard(
    selectedColorInt: Int,
    onAccentChange: (Int) -> Unit
) {
    val tokens = WallTheme.tokens
    val hsvTmp = remember { FloatArray(3) }
    var hueValue by remember { mutableFloatStateOf(0f) }
    var saturationValue by remember { mutableFloatStateOf(0f) }
    var brightnessValue by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(selectedColorInt) {
        android.graphics.Color.colorToHSV(selectedColorInt, hsvTmp)
        hueValue = hsvTmp[0]
        saturationValue = hsvTmp[1]
        brightnessValue = hsvTmp[2]
    }

    val previewColor = remember(selectedColorInt) { Color(selectedColorInt) }
    val previewLuminance = remember(previewColor) { previewColor.luminance() }
    val hexText = remember(selectedColorInt) { String.format("#%06X", 0xFFFFFF and selectedColorInt) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = "Custom accent",
            style = MaterialTheme.typography.labelLarge,
            color = tokens.textSecondary
        )

        Surface(
            shape = RoundedCornerShape(WallRadius.control),
            color = previewColor,
            border = BorderStroke(1.dp, tokens.borderStrong),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = hexText,
                    style = MaterialTheme.typography.titleSmall.tabular.copy(fontWeight = FontWeight.SemiBold),
                    color = if (previewLuminance > 0.5f) Color.Black else Color.White
                )
            }
        }

        ColorChannelSlider(
            label = "Hue",
            valueText = "${hueValue.roundToInt()}°",
            value = hueValue,
            range = 0f..360f,
            thumbAndTrackColor = Color.hsv(hueValue, 0.7f, 0.85f),
            onValueChange = {
                hueValue = it
                hsvTmp[0] = it
                hsvTmp[1] = saturationValue
                hsvTmp[2] = brightnessValue
                onAccentChange(android.graphics.Color.HSVToColor(hsvTmp))
            }
        )

        ColorChannelSlider(
            label = "Saturation",
            valueText = "${(saturationValue * 100).roundToInt()}%",
            value = saturationValue,
            range = 0f..1f,
            thumbAndTrackColor = Color.hsv(hueValue, saturationValue, 0.85f),
            onValueChange = {
                saturationValue = it
                hsvTmp[0] = hueValue
                hsvTmp[1] = it
                hsvTmp[2] = brightnessValue
                onAccentChange(android.graphics.Color.HSVToColor(hsvTmp))
            }
        )

        ColorChannelSlider(
            label = "Brightness",
            valueText = "${(brightnessValue * 100).roundToInt()}%",
            value = brightnessValue,
            range = 0f..1f,
            thumbAndTrackColor = previewColor,
            onValueChange = {
                brightnessValue = it
                hsvTmp[0] = hueValue
                hsvTmp[1] = saturationValue
                hsvTmp[2] = it
                onAccentChange(android.graphics.Color.HSVToColor(hsvTmp))
            }
        )
    }
}

@Composable
private fun ColorChannelSlider(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    thumbAndTrackColor: Color,
    onValueChange: (Float) -> Unit
) {
    val tokens = WallTheme.tokens
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = tokens.textSecondary
            )
            Text(
                text = valueText,
                style = MaterialTheme.typography.bodySmall.tabular,
                color = tokens.textPrimary
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = thumbAndTrackColor,
                activeTrackColor = thumbAndTrackColor,
                inactiveTrackColor = tokens.control
            ),
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PlatformSection() {
    val tokens = WallTheme.tokens
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        WallSectionHeading(title = "About Wallwidgy")

        WallHairlineCard(contentPadding = PaddingValues(18.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "A curated collection of minimalist and artistic wallpapers built for clean desktop and mobile setups.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = tokens.textSecondary
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    NeutralChipPill("Minimalist")
                    NeutralChipPill("Full resolution")
                    NeutralChipPill("Open index")
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CreatorSection(
    creatorAge: Int,
    isBirthday: Boolean,
    onOpenGithub: () -> Unit,
    onOpenEmail: () -> Unit,
    onOpenTelegram: () -> Unit
) {
    val tokens = WallTheme.tokens
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        WallSectionHeading(title = "Creator")

        WallHairlineCard(contentPadding = PaddingValues(18.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Ayan",
                            style = MaterialTheme.typography.titleMedium,
                            color = tokens.textPrimary
                        )
                        Text(
                            text = "Assam, India · $creatorAge years",
                            style = MaterialTheme.typography.bodySmall.tabular,
                            color = tokens.textSecondary
                        )
                    }
                    if (isBirthday) {
                        StatusBadgePill(label = "Birthday today", color = tokens.accent)
                    }
                }

                Text(
                    text = "Building minimalist tools, interfaces, and wallpaper collections.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = tokens.textSecondary
                )

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ConnectChipButton(
                        icon = GithubIcon,
                        label = "GitHub",
                        onClick = onOpenGithub,
                        modifier = Modifier.defaultMinSize(minWidth = 96.dp)
                    )
                    ConnectChipButton(
                        icon = Icons.Outlined.Email,
                        label = "Email",
                        onClick = onOpenEmail,
                        modifier = Modifier.defaultMinSize(minWidth = 96.dp)
                    )
                    ConnectChipButton(
                        icon = Icons.AutoMirrored.Outlined.Send,
                        label = "Telegram",
                        onClick = onOpenTelegram,
                        modifier = Modifier.defaultMinSize(minWidth = 96.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun DiagnosticsSection(context: Context) {
    val tokens = WallTheme.tokens
    val coroutineScope = rememberCoroutineScope()
    var crashReports by remember { mutableStateOf<List<CrashLogEntry>>(emptyList()) }
    var nonFatalCount by remember { mutableIntStateOf(0) }
    var capturingLogcat by remember { mutableStateOf(false) }
    var activeViewerTitle by remember { mutableStateOf<String?>(null) }
    var activeViewerSubtitle by remember { mutableStateOf<String?>(null) }
    var activeViewerFileName by remember { mutableStateOf("wallwidgy-logcat.txt") }
    var activeViewerContent by remember { mutableStateOf<String?>(null) }
    var activeViewerIsLogcat by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        crashReports = withContext(Dispatchers.IO) { CrashReporter.listCrashReports(context) }
        nonFatalCount = CrashReporter.getRecentNonFatalEvents().size
    }

    val captureAndShowLogcat: () -> Unit = {
        if (!capturingLogcat) {
            capturingLogcat = true
            coroutineScope.launch {
                val report = CrashReporter.captureDiagnosticLogcat(context)
                capturingLogcat = false
                crashReports = withContext(Dispatchers.IO) { CrashReporter.listCrashReports(context) }
                nonFatalCount = CrashReporter.getRecentNonFatalEvents().size
                activeViewerTitle = "Live logcat"
                activeViewerSubtitle = "App diagnostics"
                activeViewerFileName = "wallwidgy-logcat-${System.currentTimeMillis()}.txt"
                activeViewerContent = report
                activeViewerIsLogcat = true
            }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        WallSectionHeading(title = "Diagnostics")

        WallHairlineCard(contentPadding = PaddingValues(18.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.BugReport,
                            contentDescription = null,
                            tint = if (crashReports.isEmpty()) tokens.accent else tokens.danger,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Crash logs & logcat",
                            style = MaterialTheme.typography.titleMedium,
                            color = tokens.textPrimary
                        )
                    }
                    StatusBadgePill(
                        label = if (crashReports.isEmpty()) {
                            "Healthy"
                        } else {
                            "${crashReports.size} crash${if (crashReports.size == 1) "" else "es"}"
                        },
                        color = if (crashReports.isEmpty()) Color(0xFF4CAF50) else tokens.danger
                    )
                }

                Text(
                    text = "Inspect saved uncaught crashes or capture current app logcat to copy or share when reporting a bug.",
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.textSecondary
                )

                val latestCrash = crashReports.firstOrNull()
                if (latestCrash != null) {
                    val formattedTime = remember(latestCrash.timestampMillis) {
                        java.text.SimpleDateFormat("MMM d, HH:mm:ss", java.util.Locale.getDefault())
                            .format(java.util.Date(latestCrash.timestampMillis))
                    }
                    Surface(
                        shape = RoundedCornerShape(WallRadius.control),
                        color = tokens.control,
                        border = BorderStroke(1.dp, tokens.border),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Latest crash · $formattedTime",
                                style = MaterialTheme.typography.labelMedium.tabular,
                                color = tokens.textPrimary
                            )
                            Text(
                                text = latestCrash.summary,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = FontFamily.Monospace
                                ),
                                color = tokens.textSecondary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                } else if (nonFatalCount > 0) {
                    Text(
                        text = "$nonFatalCount non-fatal warning${if (nonFatalCount == 1) "" else "s"} captured in this session.",
                        style = MaterialTheme.typography.bodySmall.tabular,
                        color = tokens.textSecondary
                    )
                }

                WallPrimaryPillButton(
                    text = if (capturingLogcat) "Capturing logcat..." else "Capture logcat",
                    icon = Icons.Outlined.Code,
                    enabled = !capturingLogcat,
                    onClick = captureAndShowLogcat,
                    modifier = Modifier.fillMaxWidth()
                )

                if (latestCrash != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        WallSecondaryPillButton(
                            text = "View crash",
                            icon = Icons.Outlined.WarningAmber,
                            onClick = {
                                activeViewerTitle = "Crash report"
                                activeViewerSubtitle = latestCrash.fileName
                                activeViewerFileName = latestCrash.fileName
                                activeViewerContent = latestCrash.content
                                activeViewerIsLogcat = false
                            },
                            modifier = Modifier.weight(1f)
                        )
                        WallSecondaryPillButton(
                            text = "Clear logs",
                            icon = Icons.Outlined.DeleteOutline,
                            onClick = {
                                coroutineScope.launch {
                                    withContext(Dispatchers.IO) { CrashReporter.clearCrashReports(context) }
                                    crashReports = emptyList()
                                    nonFatalCount = 0
                                    Toast.makeText(context, "Diagnostics cleared", Toast.LENGTH_SHORT).show()
                                }
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                } else if (nonFatalCount > 0) {
                    WallSecondaryPillButton(
                        text = "Clear session warnings",
                        icon = Icons.Outlined.DeleteOutline,
                        onClick = {
                            coroutineScope.launch {
                                withContext(Dispatchers.IO) { CrashReporter.clearCrashReports(context) }
                                nonFatalCount = 0
                                Toast.makeText(context, "Diagnostics cleared", Toast.LENGTH_SHORT).show()
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }

    val viewerContent = activeViewerContent
    val viewerTitle = activeViewerTitle
    if (viewerContent != null && viewerTitle != null) {
        LogViewerDialog(
            title = viewerTitle,
            subtitle = activeViewerSubtitle,
            logText = viewerContent,
            fileName = activeViewerFileName,
            onDismiss = {
                activeViewerContent = null
                activeViewerTitle = null
            },
            onRefresh = if (activeViewerIsLogcat) captureAndShowLogcat else null
        )
    }
}

@Composable
private fun DeveloperApiSection(onOpenDocs: () -> Unit) {
    val tokens = WallTheme.tokens
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        WallSectionHeading(title = "Developer API")

        WallHairlineCard(contentPadding = PaddingValues(18.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Code,
                            contentDescription = null,
                            tint = tokens.accent,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "REST endpoints",
                            style = MaterialTheme.typography.titleMedium,
                            color = tokens.textPrimary
                        )
                    }
                    StatusBadgePill(label = "Live", color = Color(0xFF4CAF50))
                }

                Text(
                    text = "Query wallpapers programmatically with category and orientation filters. No API key required.",
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.textSecondary
                )

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    BulletStatusRow("Random wallpaper endpoint", true)
                    BulletStatusRow("Category and device filtering", true)
                    BulletStatusRow("CORS enabled and documented", true)
                    BulletStatusRow("Rate limiting", false)
                }

                WallSecondaryPillButton(
                    text = "View API docs",
                    icon = Icons.AutoMirrored.Outlined.OpenInNew,
                    onClick = onOpenDocs,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun LegalSection() {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        WallSectionHeading(title = "Legal and privacy")

        WallHairlineCard(contentPadding = PaddingValues(18.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                LegalRow(
                    icon = Icons.Outlined.Shield,
                    title = "Copyright and usage",
                    description = "All wallpapers are for personal use. Reach out if any item requires attribution removal or takedown."
                )
                WallHairlineDivider()
                LegalRow(
                    icon = Icons.Outlined.Info,
                    title = "Privacy",
                    description = "No ads, tracking, or third-party analytics SDKs are included."
                )
                WallHairlineDivider()
                LegalRow(
                    icon = Icons.Outlined.Link,
                    title = "License",
                    description = "Open source under the MIT License. Provided as-is without warranty."
                )
            }
        }
    }
}

@Composable
private fun StatusBadgePill(label: String, color: Color) {
    Surface(
        shape = RoundedCornerShape(WallRadius.pill),
        color = color.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.35f))
    ) {
        Text(
            text = label,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            style = MaterialTheme.typography.labelSmall,
            color = color
        )
    }
}

@Composable
private fun NeutralChipPill(label: String) {
    val tokens = WallTheme.tokens
    Surface(
        shape = RoundedCornerShape(WallRadius.pill),
        color = tokens.control,
        border = BorderStroke(1.dp, tokens.border)
    ) {
        Text(
            text = label,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            style = MaterialTheme.typography.labelMedium,
            color = tokens.textSecondary
        )
    }
}

@Composable
private fun ConnectChipButton(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = WallTheme.tokens
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(WallRadius.control),
        color = tokens.control,
        border = BorderStroke(1.dp, tokens.border),
        modifier = modifier.height(40.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tokens.textPrimary,
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = tokens.textPrimary,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun BulletStatusRow(text: String, completed: Boolean) {
    val tokens = WallTheme.tokens
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = if (completed) Icons.Outlined.CheckCircle else Icons.Outlined.Schedule,
            contentDescription = null,
            tint = if (completed) tokens.accent else tokens.textSecondary,
            modifier = Modifier.size(15.dp)
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = if (completed) tokens.textPrimary else tokens.textSecondary
        )
    }
}

@Composable
private fun LegalRow(
    icon: ImageVector,
    title: String,
    description: String
) {
    val tokens = WallTheme.tokens
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tokens.accent,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = tokens.textPrimary
            )
        }
        Text(
            text = description,
            style = MaterialTheme.typography.bodySmall,
            color = tokens.textSecondary,
            modifier = Modifier.padding(start = 24.dp)
        )
    }
}

private fun openUrl(context: Context, url: String) {
    try {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    } catch (_: Exception) {
        Toast.makeText(context, "Could not open browser", Toast.LENGTH_SHORT).show()
    }
}

private fun openEmail(context: Context, email: String) {
    try {
        context.startActivity(Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:$email")))
    } catch (_: Exception) {
        Toast.makeText(context, "Could not open email app", Toast.LENGTH_SHORT).show()
    }
}

private fun calculateAge(birthYear: Int, birthMonth: Int, birthDay: Int): Int {
    val today = Calendar.getInstance()
    val birth = Calendar.getInstance().apply { set(birthYear, birthMonth - 1, birthDay) }
    var age = today.get(Calendar.YEAR) - birth.get(Calendar.YEAR)
    if (today.get(Calendar.MONTH) < birth.get(Calendar.MONTH) ||
        (today.get(Calendar.MONTH) == birth.get(Calendar.MONTH) && today.get(Calendar.DAY_OF_MONTH) < birth.get(Calendar.DAY_OF_MONTH))
    ) {
        age--
    }
    return age
}

private fun isTodayBirthday(birthMonth: Int, birthDay: Int): Boolean {
    val today = Calendar.getInstance()
    return today.get(Calendar.MONTH) == (birthMonth - 1) && today.get(Calendar.DAY_OF_MONTH) == birthDay
}

private val GithubIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "Github",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).path(
        fill = SolidColor(Color.Black),
        pathFillType = PathFillType.NonZero
    ) {
        moveTo(12f, 2f)
        curveTo(6.477f, 2f, 2f, 6.484f, 2f, 12.017f)
        curveTo(2f, 16.446f, 4.87f, 20.203f, 8.866f, 21.54f)
        curveTo(9.366f, 21.634f, 9.549f, 21.321f, 9.549f, 21.054f)
        curveTo(9.549f, 20.819f, 9.54f, 20.196f, 9.535f, 19.373f)
        curveTo(6.753f, 19.977f, 6.167f, 18.03f, 6.167f, 18.03f)
        curveTo(5.713f, 16.877f, 5.057f, 16.57f, 5.057f, 16.57f)
        curveTo(4.148f, 15.948f, 5.126f, 15.961f, 5.126f, 15.961f)
        curveTo(6.13f, 16.032f, 6.658f, 16.995f, 6.658f, 16.995f)
        curveTo(7.55f, 18.528f, 8.998f, 18.084f, 9.569f, 17.828f)
        curveTo(9.66f, 17.181f, 9.919f, 16.74f, 10.206f, 16.489f)
        curveTo(7.985f, 16.237f, 5.65f, 15.377f, 5.65f, 11.537f)
        curveTo(5.65f, 10.443f, 6.04f, 9.548f, 6.682f, 8.85f)
        curveTo(6.579f, 8.597f, 6.236f, 7.577f, 6.78f, 6.197f)
        curveTo(6.78f, 6.197f, 7.62f, 5.927f, 9.53f, 7.222f)
        curveTo(10.328f, 7.001f, 11.183f, 6.89f, 12.033f, 6.886f)
        curveTo(12.882f, 6.89f, 13.737f, 7.001f, 14.538f, 7.222f)
        curveTo(16.446f, 5.927f, 17.284f, 6.197f, 17.284f, 6.197f)
        curveTo(17.83f, 7.577f, 17.487f, 8.597f, 17.385f, 8.85f)
        curveTo(18.029f, 9.548f, 18.417f, 10.443f, 18.417f, 11.537f)
        curveTo(18.417f, 15.387f, 16.078f, 16.234f, 13.85f, 16.48f)
        curveTo(14.21f, 16.79f, 14.53f, 17.4f, 14.53f, 18.327f)
        curveTo(14.53f, 19.645f, 14.518f, 20.707f, 14.518f, 21.025f)
        curveTo(14.518f, 21.295f, 14.699f, 21.61f, 15.207f, 21.51f)
        curveTo(19.201f, 20.177f, 22f, 16.429f, 22f, 12.017f)
        curveTo(22f, 6.484f, 17.522f, 2f, 12f, 2f)
        close()
    }.build()
}
