package com.notayan.wallwidgy.ui.components

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.notayan.wallwidgy.ui.theme.WallTheme

val WallEase = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)

object WallRadius {
    val card = 16.dp
    val control = 10.dp
    val chip = 8.dp
    val pill = 999.dp
}

enum class WallSizeClass {
    Compact,
    Medium,
    Expanded
}

@Immutable
data class WallLayoutInfo(
    val widthDp: Dp,
    val heightDp: Dp,
    val sizeClass: WallSizeClass
) {
    val isCompact: Boolean get() = sizeClass == WallSizeClass.Compact
    val isMedium: Boolean get() = sizeClass == WallSizeClass.Medium
    val isExpanded: Boolean get() = sizeClass == WallSizeClass.Expanded
    val isWide: Boolean get() = sizeClass != WallSizeClass.Compact

    val horizontalPadding: Dp
        get() = when (sizeClass) {
            WallSizeClass.Compact -> 16.dp
            WallSizeClass.Medium -> 24.dp
            WallSizeClass.Expanded -> 28.dp
        }

    fun wallpaperColumns(isDesktopOrientation: Boolean): Int {
        return if (isDesktopOrientation) {
            when {
                widthDp >= 1000.dp -> 3
                widthDp >= 600.dp -> 2
                else -> 1
            }
        } else {
            when {
                widthDp >= 1100.dp -> 5
                widthDp >= 840.dp -> 4
                widthDp >= 600.dp -> 3
                else -> 2
            }
        }
    }
}

@Composable
fun rememberWallLayout(): WallLayoutInfo {
    val config = LocalConfiguration.current
    val w = config.screenWidthDp.dp
    val h = config.screenHeightDp.dp
    val sizeClass = when {
        w >= 840.dp -> WallSizeClass.Expanded
        w >= 600.dp -> WallSizeClass.Medium
        else -> WallSizeClass.Compact
    }
    return remember(w, h, sizeClass) {
        WallLayoutInfo(widthDp = w, heightDp = h, sizeClass = sizeClass)
    }
}

@Composable
fun ArchitecturalGridBackground(
    modifier: Modifier = Modifier,
    gridSpacing: Dp = 44.dp
) {
    val gridColor = WallTheme.tokens.gridLine
    val colorArgb = gridColor.toArgb()
    Box(
        modifier = modifier
            .fillMaxSize()
            .drawWithCache {
                val cellPx = gridSpacing.toPx().toInt().coerceAtLeast(16)
                val tile = android.graphics.Bitmap.createBitmap(
                    cellPx,
                    cellPx,
                    android.graphics.Bitmap.Config.ARGB_8888
                )
                val canvas = android.graphics.Canvas(tile)
                val paint = android.graphics.Paint().apply {
                    color = colorArgb
                    strokeWidth = 1f
                    isAntiAlias = false
                }
                canvas.drawLine(cellPx - 1f, 0f, cellPx - 1f, cellPx.toFloat(), paint)
                canvas.drawLine(0f, cellPx - 1f, cellPx.toFloat(), cellPx - 1f, paint)
                val shader = android.graphics.BitmapShader(
                    tile,
                    android.graphics.Shader.TileMode.REPEAT,
                    android.graphics.Shader.TileMode.REPEAT
                )
                val brush = ShaderBrush(shader)
                onDrawBehind {
                    drawRect(brush = brush)
                }
            }
    )
}

@Composable
fun WallScreenHeader(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    isBrandTitle: Boolean = false,
    horizontalPadding: Dp = 16.dp,
    actions: @Composable RowScope.() -> Unit = {}
) {
    val tokens = WallTheme.tokens
    Column(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 60.dp)
                .padding(horizontal = horizontalPadding, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 12.dp)
            ) {
                Text(
                    text = title,
                    style = if (isBrandTitle) {
                        MaterialTheme.typography.titleLarge.copy(
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Medium,
                            letterSpacing = 1.sp
                        )
                    } else {
                        MaterialTheme.typography.titleLarge.copy(
                            fontSize = 21.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = (-0.3).sp
                        )
                    },
                    color = tokens.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!subtitle.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                content = actions
            )
        }
    }
}

@Composable
fun WallHairlineCard(
    modifier: Modifier = Modifier,
    containerColor: Color = WallTheme.tokens.card,
    borderColor: Color = WallTheme.tokens.border,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(WallRadius.card),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        shadowElevation = 0.dp
    ) {
        Column(
            modifier = Modifier.padding(contentPadding),
            content = content
        )
    }
}

@Composable
fun WallDashedActionCard(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    borderColor: Color = WallTheme.tokens.borderStrong,
    content: @Composable () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.97f else 1f,
        animationSpec = tween(durationMillis = 160, easing = WallEase),
        label = "dashed_press"
    )
    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .drawBehind {
                val stroke = Stroke(
                    width = 1.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                )
                drawRoundRect(
                    color = borderColor,
                    cornerRadius = CornerRadius(WallRadius.control.toPx(), WallRadius.control.toPx()),
                    style = stroke
                )
            }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

@Composable
fun WallSectionHeading(
    title: String,
    modifier: Modifier = Modifier,
    trailing: String? = null
) {
    val tokens = WallTheme.tokens
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
            color = tokens.textSecondary
        )
        if (!trailing.isNullOrBlank()) {
            Text(
                text = trailing,
                style = MaterialTheme.typography.labelMedium,
                color = tokens.textSecondary
            )
        }
    }
}

@Composable
fun WallHairlineDivider(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(WallTheme.tokens.border)
    )
}

@Composable
fun WallCircleIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    containerColor: Color = WallTheme.tokens.control,
    iconTint: Color = WallTheme.tokens.textPrimary,
    borderColor: Color = WallTheme.tokens.border
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.92f else 1f,
        animationSpec = tween(durationMillis = 160, easing = WallEase),
        label = "circle_press"
    )
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        interactionSource = interactionSource,
        modifier = modifier
            .size(size)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = iconTint,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
fun WallPrimaryPillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    useAccentFill: Boolean = false
) {
    val tokens = WallTheme.tokens
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.96f else 1f,
        animationSpec = tween(durationMillis = 160, easing = WallEase),
        label = "primary_press"
    )
    val bg = if (useAccentFill) tokens.accent else tokens.highContrastCta
    val fg = if (useAccentFill) tokens.onAccent else tokens.onHighContrastCta

    Button(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(WallRadius.pill),
        colors = ButtonDefaults.buttonColors(
            containerColor = bg,
            contentColor = fg,
            disabledContainerColor = tokens.control,
            disabledContentColor = tokens.textSecondary
        ),
        elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp),
        interactionSource = interactionSource,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
        modifier = modifier
            .defaultMinSize(minHeight = 46.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun WallSecondaryPillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true
) {
    val tokens = WallTheme.tokens
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(WallRadius.pill),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = tokens.control,
            contentColor = tokens.textPrimary
        ),
        border = BorderStroke(1.dp, tokens.border),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
        modifier = modifier.defaultMinSize(minHeight = 46.dp)
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun WallEmptyState(
    icon: ImageVector,
    title: String,
    message: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    val tokens = WallTheme.tokens
    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(WallRadius.card),
                color = tokens.card,
                border = BorderStroke(1.dp, tokens.border),
                modifier = Modifier.size(56.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = tokens.textSecondary,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = tokens.textPrimary,
                textAlign = TextAlign.Center
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = tokens.textSecondary,
                textAlign = TextAlign.Center
            )
            if (actionLabel != null && onAction != null) {
                Spacer(modifier = Modifier.height(6.dp))
                WallSecondaryPillButton(
                    text = actionLabel,
                    onClick = onAction
                )
            }
        }
    }
}
