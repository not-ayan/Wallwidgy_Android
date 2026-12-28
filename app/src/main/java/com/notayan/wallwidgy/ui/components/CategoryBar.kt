package com.notayan.wallwidgy.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.notayan.wallwidgy.ui.components.backdrop.backdrops.LayerBackdrop
import com.notayan.wallwidgy.ui.theme.WallTheme
import java.util.Locale

private val PillShape = RoundedCornerShape(WallRadius.pill)
private val HeroPillBg = Color(0x6E000000)
private val HeroPillBorder = Color(0x2EFFFFFF)
private val HeroPillSelectedBg = Color(0xFFF6F6F4)
private val HeroPillSelectedFg = Color(0xFF10120E)

@Composable
fun CategoryBar(
    categories: List<String>,
    selectedCategories: Set<String>,
    onCategoryClick: (String) -> Unit,
    onAllClick: () -> Unit,
    horizontalPadding: Dp = 16.dp,
    overHero: Boolean = false,
    modifier: Modifier = Modifier,
    backdrop: LayerBackdrop? = null
) {
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = horizontalPadding),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        item(key = "__all__", contentType = "pill") {
            CategoryPill(
                label = "All",
                selected = selectedCategories.isEmpty(),
                overHero = overHero && backdrop == null,
                backdrop = backdrop.takeUnless { selectedCategories.isEmpty() },
                onClick = onAllClick
            )
        }

        items(
            items = categories,
            key = { it },
            contentType = { "pill" }
        ) { category ->
            val isSelected = selectedCategories.any {
                it.removePrefix("#").equals(category.removePrefix("#"), ignoreCase = true)
            }
            val label = remember(category) {
                category.removePrefix("#").trim().replaceFirstChar { ch ->
                    if (ch.isLowerCase()) ch.titlecase(Locale.getDefault()) else ch.toString()
                }
            }
            CategoryPill(
                label = label,
                selected = isSelected,
                overHero = overHero && backdrop == null,
                backdrop = backdrop.takeUnless { isSelected },
                onClick = { onCategoryClick(category) }
            )
        }
    }
}

@Composable
private fun CategoryPill(
    label: String,
    selected: Boolean,
    overHero: Boolean,
    backdrop: LayerBackdrop?,
    onClick: () -> Unit
) {
    val tokens = WallTheme.tokens
    val feedback = LocalWallFeedback.current
    val targetBg = when {
        overHero && selected -> HeroPillSelectedBg
        overHero -> HeroPillBg
        selected -> tokens.accent
        tokens.frostedGlass -> tokens.card.copy(alpha = 0.38f)
        else -> tokens.card
    }
    val targetBorder = when {
        overHero && selected -> HeroPillSelectedBg
        overHero -> HeroPillBorder
        selected -> tokens.accent
        else -> tokens.border
    }
    val targetText = when {
        overHero && selected -> HeroPillSelectedFg
        overHero -> Color.White
        selected -> tokens.onAccent
        else -> tokens.textSecondary
    }
    val bgColor by animateColorAsState(
        targetValue = targetBg,
        animationSpec = WallMotion.ColorSpring,
        label = "cat_bg"
    )
    val borderColor by animateColorAsState(
        targetValue = targetBorder,
        animationSpec = WallMotion.ColorSpring,
        label = "cat_border"
    )
    val textColor by animateColorAsState(
        targetValue = targetText,
        animationSpec = WallMotion.ColorSpring,
        label = "cat_text"
    )
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.93f else 1f,
        animationSpec = WallMotion.PressSpring,
        label = "cat_press"
    )
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .defaultMinSize(minHeight = 34.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .artworkGlass(backdrop, PillShape, castShadow = false)
            .clip(PillShape)
            .then(
                if (backdrop == null) Modifier.background(bgColor).border(1.dp, borderColor, PillShape)
                else Modifier
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = {
                    feedback?.select()
                    onClick()
                }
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
