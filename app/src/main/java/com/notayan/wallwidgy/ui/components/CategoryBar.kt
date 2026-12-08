package com.notayan.wallwidgy.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.notayan.wallwidgy.ui.theme.WallTheme
import java.util.Locale

private val PillShape = RoundedCornerShape(WallRadius.pill)

@Composable
fun CategoryBar(
    categories: List<String>,
    selectedCategories: Set<String>,
    onCategoryClick: (String) -> Unit,
    onAllClick: () -> Unit,
    horizontalPadding: Dp = 16.dp,
    modifier: Modifier = Modifier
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
                onClick = { onCategoryClick(category) }
            )
        }
    }
}

@Composable
private fun CategoryPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val tokens = WallTheme.tokens
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .defaultMinSize(minHeight = 34.dp)
            .clip(PillShape)
            .background(if (selected) tokens.accent else tokens.card)
            .border(1.dp, if (selected) tokens.accent else tokens.border, PillShape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = 14.dp, vertical = 7.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
            ),
            color = if (selected) tokens.onAccent else tokens.textSecondary,
            maxLines = 1
        )
    }
}
