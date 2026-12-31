package com.notayan.wallwidgy.ui.screens

import android.graphics.Bitmap
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.notayan.wallwidgy.auth.AuthState
import com.notayan.wallwidgy.community.COMMUNITY_CATEGORIES
import com.notayan.wallwidgy.community.COMMUNITY_REJECT_REASONS
import com.notayan.wallwidgy.community.CommunityAdminCounts
import com.notayan.wallwidgy.community.CommunityBan
import com.notayan.wallwidgy.community.CommunityBanRequest
import com.notayan.wallwidgy.community.CommunityMetadataPatch
import com.notayan.wallwidgy.community.CommunityReviewRequest
import com.notayan.wallwidgy.community.CommunitySubmission
import com.notayan.wallwidgy.community.formatFileSize
import com.notayan.wallwidgy.community.needsAuthHeaderForUrl
import com.notayan.wallwidgy.community.resolveMediaUrl
import com.notayan.wallwidgy.community.splitCommaList
import com.notayan.wallwidgy.ui.components.WallCircleIconButton
import com.notayan.wallwidgy.ui.components.WallHairlineCard
import com.notayan.wallwidgy.ui.components.WallHairlineDivider
import com.notayan.wallwidgy.ui.components.WallPrimaryPillButton
import com.notayan.wallwidgy.ui.components.WallRadius
import com.notayan.wallwidgy.ui.components.WallSecondaryPillButton
import com.notayan.wallwidgy.ui.components.rememberWallLayout
import com.notayan.wallwidgy.ui.icons.WallIcons
import com.notayan.wallwidgy.ui.theme.WallTheme
import com.notayan.wallwidgy.ui.theme.tabular
import com.notayan.wallwidgy.ui.viewmodel.WallpaperViewModel
import kotlinx.coroutines.launch

private data class AdminDraft(
    val title: String,
    val category: String,
    val series: String,
    val tagsText: String,
    val rejectReason: String
)

@Composable
fun AdminModerationScreen(
    viewModel: WallpaperViewModel,
    onBack: () -> Unit,
    onOpenDetail: () -> Unit = {}
) {
    val tokens = WallTheme.tokens
    val context = LocalContext.current
    val layout = rememberWallLayout()
    val scope = rememberCoroutineScope()
    val authState by viewModel.authState.collectAsState()
    val client = viewModel.communityClient
    val navBottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    val isAdmin = (authState as? AuthState.SignedIn)?.snapshot?.user?.isAdmin == true
    var statusTab by rememberSaveable { mutableStateOf("pending") }
    var items by remember { mutableStateOf<List<CommunitySubmission>>(emptyList()) }
    var bans by remember { mutableStateOf<List<CommunityBan>>(emptyList()) }
    var counts by remember { mutableStateOf(CommunityAdminCounts()) }
    var mediaToken by remember { mutableStateOf<String?>(null) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var busyId by remember { mutableStateOf<String?>(null) }
    var banTarget by remember { mutableStateOf<CommunitySubmission?>(null) }
    var banReasonDraft by remember { mutableStateOf("") }
    val drafts = remember { mutableStateMapOf<String, AdminDraft>() }

    fun loadBans() {
        if (!isAdmin) return
        scope.launch {
            isLoading = true
            errorMessage = null
            client.listBans()
                .onSuccess { list -> bans = list }
                .onFailure { err -> errorMessage = err.message ?: "Failed to load banned users" }
            isLoading = false
        }
    }

    fun loadQueue() {
        if (!isAdmin) return
        scope.launch {
            isLoading = true
            errorMessage = null
            mediaToken = client.getMediaAccessToken()
            client.listAdminQueue(statusTab)
                .onSuccess { res ->
                    items = res.items
                    counts = res.counts
                    res.items.forEach { item ->
                        drafts[item.id] = AdminDraft(
                            title = item.title,
                            category = item.category,
                            series = item.series.orEmpty(),
                            tagsText = item.tags.joinToString(", "),
                            rejectReason = item.rejectReason.orEmpty()
                        )
                    }
                }
                .onFailure { err ->
                    errorMessage = err.message ?: "Failed to load queue"
                }
            isLoading = false
        }
    }

    LaunchedEffect(isAdmin, statusTab) {
        if (!isAdmin) return@LaunchedEffect
        if (statusTab == "banned") loadBans() else loadQueue()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(tokens.bg)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = layout.horizontalPadding, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                WallCircleIconButton(
                    icon = WallIcons.ArrowBack,
                    contentDescription = "Back",
                    onClick = onBack
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Moderation queue",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = tokens.textPrimary
                    )
                    Text(
                        text = "Owner review panel",
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.textSecondary
                    )
                }
            }

            if (!isAdmin) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = layout.horizontalPadding),
                    contentAlignment = Alignment.Center
                ) {
                    WallHairlineCard(contentPadding = PaddingValues(20.dp)) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = "Admin access required",
                                style = MaterialTheme.typography.titleMedium,
                                color = tokens.textPrimary
                            )
                            Text(
                                text = "This queue is restricted to WallWidgy administrators and enforced by the server.",
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.textSecondary
                            )
                            WallPrimaryPillButton(
                                text = "Go back",
                                onClick = onBack,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            } else {
                val tabs = listOf(
                    Triple("pending", "Pending", counts.pending),
                    Triple("reported", "Reported", counts.reported),
                    Triple("approved", "Approved", counts.approved),
                    Triple("rejected", "Rejected", counts.rejected),
                    Triple("banned", "Banned", bans.size)
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = layout.horizontalPadding),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(tabs) { (id, label, count) ->
                        Surface(
                            onClick = { statusTab = id },
                            shape = RoundedCornerShape(WallRadius.pill),
                            color = if (statusTab == id) tokens.accent else tokens.card,
                            border = BorderStroke(1.dp, if (statusTab == id) tokens.accent else tokens.border)
                        ) {
                            Text(
                                text = "$label ($count)",
                                style = MaterialTheme.typography.labelMedium.tabular,
                                color = if (statusTab == id) tokens.onAccent else tokens.textSecondary,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                            )
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))

                when {
                    statusTab == "banned" && isLoading && bans.isEmpty() -> {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(
                                color = tokens.accent,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }
                    statusTab == "banned" && bans.isEmpty() -> {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = layout.horizontalPadding),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = errorMessage ?: "No banned users",
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.textSecondary
                            )
                        }
                    }
                    statusTab == "banned" -> {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(
                                start = layout.horizontalPadding,
                                end = layout.horizontalPadding,
                                bottom = navBottomInset + 96.dp
                            ),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(bans, key = { it.userId }) { ban ->
                                WallHairlineCard(contentPadding = PaddingValues(14.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            Text(
                                                text = ban.authorName?.takeIf { it.isNotBlank() } ?: "Unknown user",
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium),
                                                color = tokens.textPrimary
                                            )
                                            val subtitle = buildList {
                                                ban.authorHandle?.takeIf { it.isNotBlank() }?.let { add("@$it") }
                                                add(ban.userId.take(16))
                                            }.joinToString(" · ")
                                            Text(
                                                text = subtitle,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = tokens.textSecondary
                                            )
                                            if (!ban.reason.isNullOrBlank()) {
                                                Text(
                                                    text = ban.reason,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = tokens.textSecondary
                                                )
                                            }
                                        }
                                        WallSecondaryPillButton(
                                            text = "Unban",
                                            enabled = busyId != ban.userId,
                                            onClick = {
                                                scope.launch {
                                                    busyId = ban.userId
                                                    client.unbanUser(ban.userId)
                                                        .onSuccess {
                                                            Toast.makeText(context, "User unbanned", Toast.LENGTH_SHORT).show()
                                                            loadBans()
                                                        }
                                                        .onFailure { err ->
                                                            Toast.makeText(context, err.message ?: "Failed to unban", Toast.LENGTH_SHORT).show()
                                                        }
                                                    busyId = null
                                                }
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                    isLoading && items.isEmpty() -> {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(
                                color = tokens.accent,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }
                    errorMessage != null && items.isEmpty() -> {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = layout.horizontalPadding),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = errorMessage ?: "Failed to load queue",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = tokens.textSecondary
                                )
                                WallSecondaryPillButton(text = "Retry", onClick = { loadQueue() })
                            }
                        }
                    }
                    items.isEmpty() -> {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(
                                text = "No $statusTab submissions",
                                style = MaterialTheme.typography.bodyMedium,
                                color = tokens.textSecondary
                            )
                        }
                    }
                    else -> {
                        LazyColumn(
                            contentPadding = PaddingValues(
                                start = layout.horizontalPadding,
                                end = layout.horizontalPadding,
                                bottom = navBottomInset + 28.dp
                            ),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            items(items, key = { it.id }) { item ->
                                val draft = drafts[item.id] ?: AdminDraft(
                                    title = item.title,
                                    category = item.category,
                                    series = item.series.orEmpty(),
                                    tagsText = item.tags.joinToString(", "),
                                    rejectReason = item.rejectReason.orEmpty()
                                )
                                AdminModerationCard(
                                    item = item,
                                    draft = draft,
                                    baseUrl = client.baseUrl,
                                    mediaToken = mediaToken,
                                    isBusy = busyId == item.id,
                                    onDraftChange = { drafts[item.id] = it },
                                    onPreview = {
                                        val previewList = items.map { entry ->
                                            val entryDraft = drafts[entry.id]
                                            if (entryDraft != null) {
                                                entry.copy(
                                                    title = entryDraft.title.trim().takeIf { it.isNotEmpty() } ?: entry.title,
                                                    category = entryDraft.category,
                                                    series = entryDraft.series.trim().takeIf { it.isNotEmpty() },
                                                    tags = splitCommaList(entryDraft.tagsText, 12)
                                                )
                                            } else {
                                                entry
                                            }
                                        }
                                        viewModel.openCommunityDetail(previewList, item.id)
                                        onOpenDetail()
                                    },
                                    onBanUser = {
                                        banReasonDraft = draft.rejectReason.ifBlank { "Repeated policy violations" }
                                        banTarget = item
                                    },
                                    onAction = { action ->
                                        scope.launch {
                                            busyId = item.id
                                            val req = CommunityReviewRequest(
                                                id = item.id,
                                                action = action,
                                                rejectReason = draft.rejectReason.trim().takeIf { it.isNotEmpty() },
                                                metadata = CommunityMetadataPatch(
                                                    title = draft.title.trim().takeIf { it.isNotEmpty() } ?: item.title,
                                                    category = draft.category,
                                                    series = draft.series.trim().takeIf { it.isNotEmpty() },
                                                    tags = splitCommaList(draft.tagsText, 12)
                                                )
                                            )
                                            client.reviewSubmission(req)
                                                .onSuccess {
                                                    Toast.makeText(
                                                        context,
                                                        when (action) {
                                                            "approve" -> "Approved"
                                                            "edit" -> "Saved"
                                                            "reject" -> "Rejected"
                                                            "remove" -> "Removed"
                                                            else -> "Reports dismissed"
                                                        },
                                                        Toast.LENGTH_SHORT
                                                    ).show()
                                                    loadQueue()
                                                }
                                                .onFailure { err ->
                                                    Toast.makeText(
                                                        context,
                                                        err.message ?: "Action failed",
                                                        Toast.LENGTH_SHORT
                                                    ).show()
                                                }
                                            busyId = null
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        val pendingBan = banTarget
        if (pendingBan != null) {
            androidx.compose.material3.AlertDialog(
                onDismissRequest = { banTarget = null },
                containerColor = tokens.card,
                title = {
                    Text(
                        text = "Ban ${pendingBan.author.name}?",
                        color = tokens.textPrimary
                    )
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "This user will be blocked from uploading new community wallpapers.",
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.textSecondary
                        )
                        OutlinedTextField(
                            value = banReasonDraft,
                            onValueChange = { banReasonDraft = it.take(180) },
                            label = { Text("Reason (optional)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                },
                confirmButton = {
                    WallPrimaryPillButton(
                        text = "Ban user",
                        enabled = busyId != pendingBan.id,
                        onClick = {
                            val target = pendingBan
                            val reason = banReasonDraft.trim().takeIf { it.isNotEmpty() }
                            banTarget = null
                            scope.launch {
                                busyId = target.id
                                client.banUser(
                                    CommunityBanRequest(
                                        userId = target.author.id,
                                        authorName = target.author.name.takeIf { it.isNotBlank() },
                                        authorHandle = target.author.handle?.takeIf { it.isNotBlank() },
                                        reason = reason
                                    )
                                )
                                    .onSuccess {
                                        Toast.makeText(context, "Banned ${target.author.name}", Toast.LENGTH_SHORT).show()
                                        loadBans()
                                    }
                                    .onFailure { err ->
                                        Toast.makeText(context, err.message ?: "Failed to ban user", Toast.LENGTH_SHORT).show()
                                    }
                                busyId = null
                            }
                        }
                    )
                },
                dismissButton = {
                    WallSecondaryPillButton(
                        text = "Cancel",
                        onClick = { banTarget = null }
                    )
                }
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AdminModerationCard(
    item: CommunitySubmission,
    draft: AdminDraft,
    baseUrl: String,
    mediaToken: String?,
    isBusy: Boolean,
    onDraftChange: (AdminDraft) -> Unit,
    onPreview: () -> Unit,
    onBanUser: () -> Unit,
    onAction: (String) -> Unit
) {
    val tokens = WallTheme.tokens
    val context = LocalContext.current
    val resolvedThumb = remember(item.thumbUrl, baseUrl) { resolveMediaUrl(item.thumbUrl, baseUrl) }
    val request = remember(resolvedThumb, mediaToken, context) {
        ImageRequest.Builder(context)
            .data(resolvedThumb)
            .apply {
                if (needsAuthHeaderForUrl(resolvedThumb) && !mediaToken.isNullOrBlank()) {
                    addHeader("Authorization", "Bearer $mediaToken")
                }
            }
            .bitmapConfig(Bitmap.Config.RGB_565)
            .crossfade(true)
            .build()
    }

    WallHairlineCard(contentPadding = PaddingValues(14.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp)
                    .clip(RoundedCornerShape(WallRadius.control))
                    .background(tokens.bg)
                    .clickable(onClick = onPreview),
                contentAlignment = Alignment.Center
            ) {
                AsyncImage(
                    model = request,
                    contentDescription = draft.title.ifBlank { item.title },
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                )
            }

            WallSecondaryPillButton(
                text = "Preview as displayed",
                onClick = onPreview,
                modifier = Modifier.fillMaxWidth()
            )

            Text(
                text = "${item.author.name} · ${item.orientation} · ${item.width}×${item.height} · ${formatFileSize(item.fileSize)}",
                style = MaterialTheme.typography.labelSmall.tabular,
                color = tokens.textSecondary
            )

            if (item.reportCount > 0) {
                Text(
                    text = "${item.reportCount} open reports",
                    style = MaterialTheme.typography.labelSmall.tabular,
                    color = tokens.danger
                )
            }

            OutlinedTextField(
                value = draft.title,
                onValueChange = { onDraftChange(draft.copy(title = it.take(60))) },
                label = { Text("Title") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(COMMUNITY_CATEGORIES) { cat ->
                    Surface(
                        onClick = { onDraftChange(draft.copy(category = cat)) },
                        shape = RoundedCornerShape(WallRadius.pill),
                        color = if (draft.category == cat) tokens.accent else tokens.bg,
                        border = BorderStroke(1.dp, if (draft.category == cat) tokens.accent else tokens.border)
                    ) {
                        Text(
                            text = cat,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (draft.category == cat) tokens.onAccent else tokens.textSecondary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
            }

            OutlinedTextField(
                value = draft.series,
                onValueChange = { onDraftChange(draft.copy(series = it.take(60))) },
                label = { Text("Series") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = draft.tagsText,
                onValueChange = { onDraftChange(draft.copy(tagsText = it)) },
                label = { Text("Tags (comma-separated)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = draft.rejectReason,
                onValueChange = { onDraftChange(draft.copy(rejectReason = it.take(180))) },
                label = { Text("Reject / removal reason") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                COMMUNITY_REJECT_REASONS.forEach { reason ->
                    Surface(
                        onClick = { onDraftChange(draft.copy(rejectReason = reason)) },
                        shape = RoundedCornerShape(WallRadius.pill),
                        color = tokens.bg,
                        border = BorderStroke(1.dp, tokens.border)
                    ) {
                        Text(
                            text = reason,
                            style = MaterialTheme.typography.labelSmall,
                            color = tokens.textSecondary,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            WallHairlineDivider()

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                WallSecondaryPillButton(
                    text = "Ban user",
                    enabled = !isBusy,
                    onClick = onBanUser,
                    modifier = Modifier.weight(1f)
                )
                if (item.status != "rejected") {
                    WallSecondaryPillButton(
                        text = "Reject",
                        icon = androidx.compose.material.icons.Icons.Outlined.Close,
                        enabled = !isBusy,
                        onClick = { onAction("reject") },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (item.reportCount > 0) {
                    WallSecondaryPillButton(
                        text = "Dismiss",
                        enabled = !isBusy,
                        onClick = { onAction("dismiss_reports") }
                    )
                }
                WallPrimaryPillButton(
                    text = if (item.status == "approved") "Save changes" else "Approve",
                    icon = WallIcons.Check,
                    enabled = !isBusy,
                    onClick = { onAction(if (item.status == "approved") "edit" else "approve") },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}
