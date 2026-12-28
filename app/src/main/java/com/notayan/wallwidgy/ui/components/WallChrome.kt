package com.notayan.wallwidgy.ui.components

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.ui.unit.IntOffset
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.notayan.wallwidgy.ui.components.backdrop.backdrops.LayerBackdrop
import com.notayan.wallwidgy.ui.theme.WallTheme

val WallEase = CubicBezierEasing(0.16f, 1f, 0.3f, 1f)

object WallMotion {
    val EnterEase = CubicBezierEasing(0.16f, 1f, 0.3f, 1f)
    val ExitEase = CubicBezierEasing(0.32f, 0f, 0.67f, 0f)
    val MoveEase = CubicBezierEasing(0.65f, 0f, 0.35f, 1f)

    val PressSpring = spring<Float>(
        dampingRatio = 0.64f,
        stiffness = 580f
    )
    val PopSpring = spring<Float>(
        dampingRatio = 0.52f,
        stiffness = 460f
    )
    val NavSpring = spring<Float>(
        dampingRatio = 0.78f,
        stiffness = 380f
    )
    val ScaleSpring = spring<Float>(
        dampingRatio = 0.80f,
        stiffness = 360f
    )
    val SheetSpring = spring<IntOffset>(
        dampingRatio = 0.84f,
        stiffness = 360f
    )
    val SpatialSpring = spring<IntOffset>(
        dampingRatio = 0.86f,
        stiffness = 340f
    )
    val ColorSpring = spring<Color>(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = 420f
    )
}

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
fun WallScreenHeader(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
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
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontSize = 21.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = (-0.3).sp
                    ),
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
internal fun wallSurfaceBorder(
    border: Color,
    container: Color,
    enabled: Boolean = true
): BorderStroke {
    if (!WallTheme.tokens.frostedGlass || !enabled) return BorderStroke(1.dp, border)

    val highlight = Color.White.copy(alpha = if (container.luminance() > 0.5f) 0.85f else 0.28f)
    return BorderStroke(1.dp, Brush.verticalGradient(listOf(highlight, border)))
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
        border = wallSurfaceBorder(borderColor, containerColor),
        shadowElevation = 0.dp
    ) {
        Column(
            modifier = Modifier.padding(contentPadding),
            content = content
        )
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

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun WallCircleIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onLongClick: (() -> Unit)? = null,
    size: Dp = 40.dp,
    containerColor: Color = WallTheme.tokens.control,
    iconTint: Color = WallTheme.tokens.textPrimary,
    borderColor: Color = WallTheme.tokens.border,
    backdrop: LayerBackdrop? = null
) {
    val tokens = WallTheme.tokens
    val feedback = LocalWallFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.90f else 1f,
        animationSpec = WallMotion.PressSpring,
        label = "circle_press"
    )
    Surface(
        shape = CircleShape,
        color = if (backdrop != null) Color.Transparent else if (tokens.frostedGlass && (containerColor == tokens.card || containerColor == tokens.control)) {
            containerColor.copy(alpha = 0.58f)
        } else containerColor,
        border = if (backdrop == null) wallSurfaceBorder(borderColor, containerColor) else null,
        modifier = modifier
            .size(size)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .artworkGlass(backdrop, CircleShape, castShadow = false)
            .clip(CircleShape)
            .combinedClickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = {
                    feedback?.tap()
                    onClick()
                },
                onLongClick = onLongClick
            )
    ) {
        Box(
            modifier = Modifier.fillMaxSize().then(
                if (backdrop == null) Modifier.glassControlSheen(CircleShape) else Modifier
            ),
            contentAlignment = Alignment.Center
        ) {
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
    enabled: Boolean = true
) {
    val tokens = WallTheme.tokens
    val feedback = LocalWallFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.95f else 1f,
        animationSpec = WallMotion.PressSpring,
        label = "primary_press"
    )

    Button(
        onClick = {
            feedback?.tap()
            onClick()
        },
        enabled = enabled,
        shape = RoundedCornerShape(WallRadius.pill),
        colors = ButtonDefaults.buttonColors(
            containerColor = tokens.highContrastCta,
            contentColor = tokens.onHighContrastCta,
            disabledContainerColor = tokens.control,
            disabledContentColor = tokens.textSecondary
        ),
        border = if (tokens.frostedGlass && enabled) {
            wallSurfaceBorder(tokens.borderStrong, tokens.highContrastCta)
        } else null,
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
    val feedback = LocalWallFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.95f else 1f,
        animationSpec = WallMotion.PressSpring,
        label = "secondary_press"
    )
    OutlinedButton(
        onClick = {
            feedback?.tap()
            onClick()
        },
        enabled = enabled,
        shape = RoundedCornerShape(WallRadius.pill),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = tokens.control,
            contentColor = tokens.textPrimary
        ),
        border = wallSurfaceBorder(tokens.border, tokens.control, enabled),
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

@Composable
fun WallSwitch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    animateThumb: Boolean = false
) {
    val tokens = WallTheme.tokens
    val feedback = LocalWallFeedback.current
    Switch(
        checked = checked,
        onCheckedChange = onCheckedChange?.let { change ->
            { checked ->
                feedback?.select()
                change(checked)
            }
        },
        modifier = modifier,
        enabled = enabled,
        thumbContent = {
            Crossfade(
                targetState = checked,
                animationSpec = tween(durationMillis = if (animateThumb) 180 else 0),
                label = "Switch thumb"
            ) { isChecked ->
                Icon(
                    imageVector = if (isChecked) Icons.Filled.Check else Icons.Filled.Close,
                    contentDescription = null,
                    modifier = Modifier.size(SwitchDefaults.IconSize)
                )
            }
        },
        colors = SwitchDefaults.colors(
            checkedThumbColor = tokens.onAccent,
            checkedTrackColor = tokens.accent,
            checkedIconColor = tokens.accent,
            uncheckedThumbColor = tokens.textSecondary,
            uncheckedTrackColor = tokens.control,
            uncheckedBorderColor = tokens.borderStrong,
            uncheckedIconColor = tokens.card,
            disabledCheckedThumbColor = tokens.onAccent.copy(alpha = 0.6f),
            disabledCheckedTrackColor = tokens.accent.copy(alpha = 0.45f),
            disabledCheckedIconColor = tokens.accent.copy(alpha = 0.6f),
            disabledUncheckedThumbColor = tokens.textSecondary.copy(alpha = 0.5f),
            disabledUncheckedTrackColor = tokens.control.copy(alpha = 0.6f),
            disabledUncheckedIconColor = tokens.card,
            disabledUncheckedBorderColor = tokens.border
        )
    )
}
