package com.notayan.wallwidgy.ui.components

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.notayan.wallwidgy.diagnostics.CrashLogEntry
import com.notayan.wallwidgy.diagnostics.CrashReporter
import com.notayan.wallwidgy.ui.icons.Code
import com.notayan.wallwidgy.ui.icons.ContentCopy
import com.notayan.wallwidgy.ui.icons.WarningAmber
import com.notayan.wallwidgy.ui.theme.WallTheme
import com.notayan.wallwidgy.ui.theme.tabular
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun CrashRecoveryDialog(
    crashEntry: CrashLogEntry,
    onViewLog: () -> Unit,
    onShare: () -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = WallTheme.tokens
    val formattedTime = remember(crashEntry.timestampMillis) {
        SimpleDateFormat("MMM d, HH:mm:ss", Locale.getDefault()).format(Date(crashEntry.timestampMillis))
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .widthIn(max = 460.dp),
            shape = RoundedCornerShape(WallRadius.card),
            color = tokens.card,
            border = BorderStroke(1.dp, tokens.borderStrong),
            shadowElevation = 0.dp
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(WallRadius.control),
                        color = tokens.danger.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, tokens.danger.copy(alpha = 0.35f)),
                        modifier = Modifier.size(38.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Outlined.WarningAmber,
                                contentDescription = null,
                                tint = tokens.danger,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "App recovered from a crash",
                            style = MaterialTheme.typography.titleMedium,
                            color = tokens.textPrimary
                        )
                        Text(
                            text = "Recorded $formattedTime",
                            style = MaterialTheme.typography.bodySmall.tabular,
                            color = tokens.textSecondary
                        )
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = "Dismiss",
                            tint = tokens.textSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(WallRadius.control),
                    color = tokens.control,
                    border = BorderStroke(1.dp, tokens.border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = crashEntry.summary,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.5.sp,
                            lineHeight = 16.sp
                        ),
                        color = tokens.textPrimary,
                        maxLines = 4,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(12.dp)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    WallSecondaryPillButton(
                        text = "View log",
                        icon = Icons.Outlined.Code,
                        onClick = onViewLog,
                        modifier = Modifier.weight(1f)
                    )
                    WallPrimaryPillButton(
                        text = "Share .txt",
                        icon = Icons.Outlined.Share,
                        onClick = onShare,
                        modifier = Modifier.weight(1f)
                    )
                }

                WallSecondaryPillButton(
                    text = "Dismiss",
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
fun LogViewerDialog(
    title: String,
    subtitle: String?,
    logText: String,
    fileName: String,
    onDismiss: () -> Unit,
    onRefresh: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val tokens = WallTheme.tokens
    val lines = remember(logText) { logText.lines() }
    val listState = rememberLazyListState()

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.84f)
                .padding(horizontal = 16.dp, vertical = 20.dp)
                .widthIn(max = 680.dp),
            shape = RoundedCornerShape(WallRadius.card),
            color = tokens.card,
            border = BorderStroke(1.dp, tokens.borderStrong),
            shadowElevation = 0.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleLarge,
                            color = tokens.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val infoText = buildString {
                            if (!subtitle.isNullOrBlank()) {
                                append(subtitle)
                                append(" · ")
                            }
                            append("${lines.size} lines")
                        }
                        Text(
                            text = infoText,
                            style = MaterialTheme.typography.bodySmall.tabular,
                            color = tokens.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    if (onRefresh != null) {
                        IconButton(onClick = onRefresh) {
                            Icon(
                                imageVector = Icons.Outlined.Refresh,
                                contentDescription = "Refresh logs",
                                tint = tokens.textSecondary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = "Close",
                            tint = tokens.textSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(WallRadius.control),
                    color = tokens.bg,
                    border = BorderStroke(1.dp, tokens.border),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        SelectionContainer {
                            LazyColumn(
                                state = listState,
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(12.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                itemsIndexed(
                                    items = lines,
                                    key = { index, _ -> index }
                                ) { _, line ->
                                    val isHighlight = line.startsWith("Exception:") ||
                                        line.startsWith("Caused by:") ||
                                        line.contains("FATAL EXCEPTION", ignoreCase = true)
                                    Text(
                                        text = line,
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            fontFamily = FontFamily.Monospace,
                                            fontSize = 11.sp,
                                            lineHeight = 15.5.sp,
                                            fontWeight = if (isHighlight) FontWeight.SemiBold else FontWeight.Normal
                                        ),
                                        color = if (isHighlight) tokens.danger else tokens.textPrimary
                                    )
                                }
                            }
                        }
                        VerticalLazyListScrollbar(listState = listState)
                    }
                }

                Spacer(Modifier.height(2.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    WallSecondaryPillButton(
                        text = "Copy",
                        icon = Icons.Outlined.ContentCopy,
                        onClick = {
                            val copied = CrashReporter.copyToClipboard(context, title, logText)
                            Toast.makeText(
                                context,
                                if (copied) "Copied to clipboard" else "Could not copy logs",
                                Toast.LENGTH_SHORT
                            ).show()
                        },
                        modifier = Modifier.weight(1f)
                    )
                    WallPrimaryPillButton(
                        text = "Share .txt",
                        icon = Icons.Outlined.Share,
                        onClick = {
                            val ok = CrashReporter.shareDiagnosticText(
                                context = context,
                                fileName = fileName,
                                title = title,
                                content = logText
                            )
                            if (!ok) {
                                Toast.makeText(context, "Could not share log file", Toast.LENGTH_SHORT).show()
                            }
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}
