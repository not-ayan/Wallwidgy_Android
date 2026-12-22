package com.notayan.wallwidgy.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.BackEventCompat
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.notayan.wallwidgy.ui.components.VerticalScrollStateScrollbar
import com.notayan.wallwidgy.ui.components.WallCircleIconButton
import com.notayan.wallwidgy.ui.components.WallHairlineCard
import com.notayan.wallwidgy.ui.components.WallHairlineDivider
import com.notayan.wallwidgy.ui.components.WallPrimaryPillButton
import com.notayan.wallwidgy.ui.components.WallRadius
import com.notayan.wallwidgy.ui.components.WallSecondaryPillButton
import com.notayan.wallwidgy.ui.components.rememberWallLayout
import com.notayan.wallwidgy.ui.icons.Download
import com.notayan.wallwidgy.ui.icons.OpenInNew
import com.notayan.wallwidgy.ui.icons.SystemUpdate
import com.notayan.wallwidgy.ui.icons.WarningAmber
import com.notayan.wallwidgy.ui.theme.WallTheme
import com.notayan.wallwidgy.ui.theme.tabular
import com.notayan.wallwidgy.ui.viewmodel.UpdateState
import com.notayan.wallwidgy.ui.viewmodel.WallpaperViewModel
import com.notayan.wallwidgy.update.UpdateManager

@Composable
fun UpdateAvailableScreen(
    viewModel: WallpaperViewModel,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val tokens = WallTheme.tokens
    val layout = rememberWallLayout()
    val lifecycleOwner = LocalLifecycleOwner.current

    val updateState by viewModel.updateState.collectAsState()
    val latestInfo by viewModel.latestUpdateInfo.collectAsState()

    var canInstallUnknownApps by remember {
        mutableStateOf(UpdateManager.canRequestPackageInstalls(context))
    }

    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                canInstallUnknownApps = UpdateManager.canRequestPackageInstalls(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val predictiveBackProgress = remember { Animatable(0f) }
    var predictiveBackEdge by remember { mutableIntStateOf(BackEventCompat.EDGE_LEFT) }

    PredictiveBackHandler(enabled = true) { progressFlow ->
        try {
            progressFlow.collect { backEvent ->
                predictiveBackEdge = backEvent.swipeEdge
                predictiveBackProgress.snapTo(backEvent.progress)
            }
            onDismiss()
        } catch (_: kotlinx.coroutines.CancellationException) {
            predictiveBackProgress.animateTo(0f, spring(dampingRatio = 0.86f, stiffness = 420f))
        }
    }

    val info = (updateState as? UpdateState.UpdateAvailable) ?: latestInfo
    val currentVersion = remember(info) {
        info?.currentVersion ?: UpdateManager.getCurrentVersion(context)
    }
    val targetVersion = when (val s = updateState) {
        is UpdateState.UpdateAvailable -> s.latestVersion
        is UpdateState.Downloading -> s.latestVersion.ifBlank { info?.latestVersion ?: "" }
        is UpdateState.ReadyToInstall -> s.latestVersion.ifBlank { info?.latestVersion ?: "" }
        else -> info?.latestVersion ?: ""
    }

    val metaLine = remember(info?.publishedAt, info?.assetSizeBytes, info?.assetName) {
        buildList {
            info?.publishedAt?.let { add(it) }
            val abi = info?.assetName?.let { name ->
                when {
                    name.contains("arm64-v8a", ignoreCase = true) -> "arm64-v8a"
                    name.contains("armeabi-v7a", ignoreCase = true) -> "armeabi-v7a"
                    name.contains("universal", ignoreCase = true) -> "universal"
                    else -> null
                }
            }
            if (abi != null) add(abi)
            val sizeStr = UpdateManager.formatBytes(info?.assetSizeBytes ?: 0L)
            if (sizeStr.isNotEmpty()) add(sizeStr)
        }.joinToString("  ·  ")
    }

    Surface(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                val p = predictiveBackProgress.value.coerceIn(0f, 1f)
                if (p > 0f) {
                    val s = 1f - 0.11f * p
                    scaleX = s
                    scaleY = s
                    val dir = if (predictiveBackEdge == BackEventCompat.EDGE_LEFT) 1f else -1f
                    translationX = dir * 24.dp.toPx() * p
                }
            }
            .let { mod ->
                val p = predictiveBackProgress.value
                if (p > 0f) mod.clip(RoundedCornerShape((28f * p).dp)) else mod
            },
        color = tokens.bg
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 680.dp)
                    .fillMaxSize()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = layout.horizontalPadding, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    WallCircleIconButton(
                        icon = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        onClick = onDismiss
                    )

                    if (!info?.releaseUrl.isNullOrBlank()) {
                        Surface(
                            onClick = {
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(info!!.releaseUrl)))
                                }.onFailure {
                                    Toast.makeText(context, "Could not open browser", Toast.LENGTH_SHORT).show()
                                }
                            },
                            shape = RoundedCornerShape(WallRadius.control),
                            color = tokens.control,
                            border = BorderStroke(1.dp, tokens.border)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "Release page",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = tokens.textPrimary
                                )
                                Icon(
                                    imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
                                    contentDescription = null,
                                    tint = tokens.textSecondary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }

                val scrollState = rememberScrollState()
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(scrollState)
                            .padding(horizontal = layout.horizontalPadding, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(WallRadius.control),
                                color = tokens.control,
                                border = BorderStroke(1.dp, tokens.border),
                                modifier = Modifier.size(48.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Outlined.SystemUpdate,
                                        contentDescription = null,
                                        tint = tokens.textSecondary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = when (updateState) {
                                        is UpdateState.ReadyToInstall -> "Ready to install"
                                        is UpdateState.Downloading -> "Downloading update"
                                        else -> "Update available"
                                    },
                                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Medium),
                                    color = tokens.textPrimary
                                )
                                if (targetVersion.isNotBlank()) {
                                    Text(
                                        text = "v$currentVersion → $targetVersion",
                                        style = MaterialTheme.typography.titleSmall.tabular,
                                        color = tokens.accent
                                    )
                                }
                                if (metaLine.isNotEmpty()) {
                                    Text(
                                        text = metaLine,
                                        style = MaterialTheme.typography.bodySmall.tabular,
                                        color = tokens.textSecondary
                                    )
                                }
                            }
                        }

                        if (!canInstallUnknownApps) {
                            WallHairlineCard(
                                containerColor = tokens.card,
                                borderColor = tokens.borderStrong,
                                contentPadding = PaddingValues(16.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.WarningAmber,
                                        contentDescription = null,
                                        tint = tokens.textSecondary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Install permission required",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = tokens.textPrimary
                                        )
                                        Text(
                                            text = "Allow Wallwidgy to install app updates on this device",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = tokens.textSecondary
                                        )
                                    }
                                    TextButton(
                                        onClick = { UpdateManager.openInstallPermissionSettings(context) }
                                    ) {
                                        Text("Allow", color = tokens.accent)
                                    }
                                }
                            }
                        }

                        WallHairlineDivider()

                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text(
                                text = "Release notes",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium),
                                color = tokens.textPrimary
                            )

                            val parsedLines = remember(info?.releaseNotes) {
                                parseReleaseNotes(info?.releaseNotes)
                            }
                            if (parsedLines.isEmpty()) {
                                Text(
                                    text = "Bug fixes and performance improvements",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = tokens.textSecondary
                                )
                            } else {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    parsedLines.forEach { block ->
                                        when (block) {
                                            is ChangelogBlock.Heading -> {
                                                Spacer(Modifier.height(4.dp))
                                                Text(
                                                    text = block.text,
                                                    style = MaterialTheme.typography.titleSmall.copy(
                                                        fontWeight = FontWeight.Medium
                                                    ),
                                                    color = tokens.textPrimary
                                                )
                                            }
                                            is ChangelogBlock.Bullet -> {
                                                Row(
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                    verticalAlignment = Alignment.Top
                                                ) {
                                                    Text(
                                                        text = "•",
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        color = tokens.textSecondary
                                                    )
                                                    Text(
                                                        text = block.text,
                                                        style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 21.sp),
                                                        color = tokens.textSecondary,
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                }
                                            }
                                            is ChangelogBlock.Paragraph -> {
                                                Text(
                                                    text = block.text,
                                                    style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 21.sp),
                                                    color = tokens.textSecondary
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(16.dp))
                    }
                    VerticalScrollStateScrollbar(scrollState = scrollState)
                }

                WallHairlineDivider()
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(tokens.card)
                        .navigationBarsPadding()
                        .padding(horizontal = layout.horizontalPadding, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    when (val state = updateState) {
                        is UpdateState.Downloading -> {
                            val dlText = UpdateManager.formatBytes(state.downloadedBytes)
                            val totText = UpdateManager.formatBytes(state.totalBytes)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (dlText.isNotEmpty() && totText.isNotEmpty()) {
                                        "$dlText / $totText"
                                    } else {
                                        "Downloading"
                                    },
                                    style = MaterialTheme.typography.bodySmall.tabular,
                                    color = tokens.textSecondary
                                )
                                if (state.progress >= 0) {
                                    Text(
                                        text = "${state.progress}%",
                                        style = MaterialTheme.typography.labelMedium.tabular,
                                        color = tokens.accent
                                    )
                                }
                            }
                            if (state.progress >= 0) {
                                LinearProgressIndicator(
                                    progress = { (state.progress / 100f).coerceIn(0f, 1f) },
                                    color = tokens.accent,
                                    trackColor = tokens.control,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(4.dp)
                                        .clip(RoundedCornerShape(WallRadius.pill))
                                )
                            } else {
                                LinearProgressIndicator(
                                    color = tokens.accent,
                                    trackColor = tokens.control,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(4.dp)
                                        .clip(RoundedCornerShape(WallRadius.pill))
                                )
                            }
                            WallSecondaryPillButton(
                                text = "Cancel",
                                onClick = { viewModel.cancelUpdateDownload() },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        is UpdateState.ReadyToInstall -> {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                WallSecondaryPillButton(
                                    text = "Later",
                                    onClick = onDismiss,
                                    modifier = Modifier.weight(1f)
                                )
                                WallPrimaryPillButton(
                                    text = if (canInstallUnknownApps) "Install update" else "Allow installs",
                                    icon = Icons.Outlined.SystemUpdate,
                                    onClick = {
                                        if (!UpdateManager.canRequestPackageInstalls(context)) {
                                            UpdateManager.openInstallPermissionSettings(context)
                                        } else {
                                            viewModel.installUpdate(context, state.apkFile)
                                        }
                                    },
                                    modifier = Modifier.weight(1.4f)
                                )
                            }
                        }

                        is UpdateState.Error -> {
                            Text(
                                text = state.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.danger,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                WallSecondaryPillButton(
                                    text = "Not now",
                                    onClick = onDismiss,
                                    modifier = Modifier.weight(1f)
                                )
                                WallPrimaryPillButton(
                                    text = "Retry",
                                    onClick = { viewModel.retryFromUpdateError(context) },
                                    modifier = Modifier.weight(1.4f)
                                )
                            }
                        }

                        else -> {
                            val downloadLabel = remember(info?.assetSizeBytes) {
                                val sz = UpdateManager.formatBytes(info?.assetSizeBytes ?: 0L)
                                if (sz.isNotEmpty()) "Download · $sz" else "Download"
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                if (targetVersion.isNotBlank()) {
                                    WallSecondaryPillButton(
                                        text = "Skip $targetVersion",
                                        onClick = { viewModel.skipUpdateVersion(targetVersion) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                WallPrimaryPillButton(
                                    text = downloadLabel,
                                    icon = Icons.Outlined.Download,
                                    enabled = info != null,
                                    onClick = {
                                        info?.let { viewModel.startDownload(context, it.downloadUrl) }
                                    },
                                    modifier = Modifier.weight(1.4f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private sealed interface ChangelogBlock {
    data class Heading(val text: String) : ChangelogBlock
    data class Bullet(val text: AnnotatedString) : ChangelogBlock
    data class Paragraph(val text: AnnotatedString) : ChangelogBlock
}

private fun parseReleaseNotes(raw: String?): List<ChangelogBlock> {
    if (raw.isNullOrBlank()) return emptyList()
    val result = mutableListOf<ChangelogBlock>()
    val lines = raw.replace("\r\n", "\n").lines()
    for (line in lines) {
        val trimmed = line.trim()
        if (trimmed.isEmpty()) continue
        when {
            trimmed.startsWith("#") -> {
                val heading = trimmed.trimStart('#').trim()
                if (heading.isNotEmpty()) {
                    result.add(ChangelogBlock.Heading(heading))
                }
            }
            trimmed.startsWith("- ") || trimmed.startsWith("* ") || trimmed.startsWith("• ") -> {
                val content = trimmed.drop(2).trim()
                if (content.isNotEmpty()) {
                    result.add(ChangelogBlock.Bullet(formatInlineMarkdown(content)))
                }
            }
            else -> {
                result.add(ChangelogBlock.Paragraph(formatInlineMarkdown(trimmed)))
            }
        }
    }
    return result
}

private fun formatInlineMarkdown(input: String): AnnotatedString = buildAnnotatedString {
    var i = 0
    while (i < input.length) {
        when {
            input.startsWith("**", i) -> {
                val end = input.indexOf("**", i + 2)
                if (end != -1) {
                    withStyle(SpanStyle(fontWeight = FontWeight.Medium)) {
                        append(input.substring(i + 2, end))
                    }
                    i = end + 2
                } else {
                    append("**")
                    i += 2
                }
            }
            input[i] == '`' -> {
                val end = input.indexOf('`', i + 1)
                if (end != -1) {
                    withStyle(SpanStyle(fontFamily = FontFamily.Monospace)) {
                        append(input.substring(i + 1, end))
                    }
                    i = end + 1
                } else {
                    append('`')
                    i++
                }
            }
            else -> {
                append(input[i])
                i++
            }
        }
    }
}
