package com.notayan.wallwidgy.ui.screens

import android.Manifest
import android.app.WallpaperManager
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import android.widget.Toast
import androidx.core.graphics.drawable.toBitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.notayan.wallwidgy.ui.icons.Casino
import com.notayan.wallwidgy.ui.icons.Category
import com.notayan.wallwidgy.ui.icons.Circle
import com.notayan.wallwidgy.ui.icons.Palette
import com.notayan.wallwidgy.ui.icons.Wallpaper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.notayan.wallwidgy.ui.components.WallEase
import com.notayan.wallwidgy.ui.components.WallHairlineCard
import com.notayan.wallwidgy.ui.components.WallHairlineDivider
import com.notayan.wallwidgy.ui.components.WallPrimaryPillButton
import com.notayan.wallwidgy.ui.components.WallRadius
import com.notayan.wallwidgy.ui.components.WallScreenHeader
import com.notayan.wallwidgy.ui.components.WallSecondaryPillButton
import com.notayan.wallwidgy.ui.components.WallSectionHeading
import com.notayan.wallwidgy.ui.components.rememberWallLayout
import com.notayan.wallwidgy.ui.theme.WallTheme
import com.notayan.wallwidgy.ui.theme.tabular
import com.notayan.wallwidgy.ui.viewmodel.WallpaperViewModel
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AutoWallpaperScreen(
    viewModel: WallpaperViewModel
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val tokens = WallTheme.tokens
    val layout = rememberWallLayout()

    val enabled by viewModel.rotationEnabled.collectAsState()
    val mode by viewModel.rotationMode.collectAsState()
    val rotationVal by viewModel.rotationValue.collectAsState()
    val duration by viewModel.rotationDuration.collectAsState()
    val target by viewModel.rotationTarget.collectAsState()
    val separateScreens by viewModel.rotationSeparateScreens.collectAsState()
    val lockCategory by viewModel.rotationLockCategory.collectAsState()
    val lastTime by viewModel.rotationLastTime.collectAsState()
    val categories by viewModel.availableCategories.collectAsState()

    val requiredPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        Manifest.permission.READ_MEDIA_IMAGES
    } else {
        Manifest.permission.READ_EXTERNAL_STORAGE
    }

    var hasStoragePermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, requiredPermission) == PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasStoragePermission = granted
    }

    var homeWallpaperBitmap by remember { mutableStateOf<ImageBitmap?>(null) }
    var lockWallpaperBitmap by remember { mutableStateOf<ImageBitmap?>(null) }
    var isWpLoading by remember { mutableStateOf(true) }

    LaunchedEffect(hasStoragePermission) {
        isWpLoading = true
        val (homeBmp, lockBmp) = withContext(Dispatchers.IO) {
            val appContext = context.applicationContext
            val wm = WallpaperManager.getInstance(appContext)
            val homeDrawable = try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                    wm.getDrawable(WallpaperManager.FLAG_SYSTEM)
                } else {
                    @Suppress("DEPRECATION")
                    wm.drawable
                }
            } catch (_: Throwable) {
                null
            }
            val lockDrawable = try {
                when {
                    Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE ->
                        wm.getFastDrawable(WallpaperManager.FLAG_LOCK)
                    Build.VERSION.SDK_INT >= Build.VERSION_CODES.N ->
                        wm.getWallpaperFile(WallpaperManager.FLAG_LOCK)?.use { pfd ->
                            decodeScaledWallpaper(appContext, pfd.fileDescriptor)
                        }
                    else -> null
                }
            } catch (_: Throwable) {
                null
            } ?: homeDrawable

            val homeScaled = drawableToPreviewImageBitmap(homeDrawable)
            val lockScaled = if (lockDrawable === homeDrawable) {
                homeScaled
            } else {
                drawableToPreviewImageBitmap(lockDrawable) ?: homeScaled
            }
            homeScaled to lockScaled
        }
        homeWallpaperBitmap = homeBmp
        lockWallpaperBitmap = lockBmp
        isWpLoading = false
    }

    val durationPreset = remember(duration) {
        when (duration) {
            12 -> "12h"
            24 -> "24h"
            48 -> "48h"
            else -> "custom"
        }
    }
    var customHoursText by remember(duration) {
        mutableStateOf(if (duration !in listOf(12, 24, 48)) duration.toString() else "6")
    }

    val colorOptions = remember {
        listOf(
            "red" to Color(0xFFE53935),
            "blue" to Color(0xFF1E88E5),
            "green" to Color(0xFF43A047),
            "yellow" to Color(0xFFFFEB3B),
            "orange" to Color(0xFFFF9800),
            "purple" to Color(0xFF8E24AA),
            "pink" to Color(0xFFE91E63),
            "teal" to Color(0xFF008080),
            "cyan" to Color(0xFF00ACC1),
            "black" to Color(0xFF1A1A1A),
            "white" to Color(0xFFFFFFFF)
        )
    }

    val homeSelected = target == "home" || target == "both"
    val lockSelected = target == "lock" || target == "both"

    val toggleHomeTarget: () -> Unit = {
        val newTarget = when (target) {
            "both" -> "lock"
            "home" -> "both"
            "lock" -> "both"
            else -> "home"
        }
        viewModel.setRotationTarget(newTarget)
    }

    val toggleLockTarget: () -> Unit = {
        val newTarget = when (target) {
            "both" -> "home"
            "lock" -> "both"
            "home" -> "both"
            else -> "lock"
        }
        viewModel.setRotationTarget(newTarget)
    }

    val onToggleSeparateScreens: (Boolean) -> Unit = { separate ->
        viewModel.setRotationSeparateScreens(separate)
        if (separate && lockCategory.isEmpty() && categories.isNotEmpty()) {
            val defaultLock = categories.firstOrNull { it != rotationVal } ?: categories.first()
            viewModel.setRotationLockCategory(defaultLock)
        }
    }

    val separateScreensActive = separateScreens && target == "both"

    Column(modifier = Modifier.fillMaxSize()) {
        WallScreenHeader(
            title = "Auto rotate",
            subtitle = if (enabled) "Every ${duration}h on ${target.replaceFirstChar { it.uppercase() }}" else "Automatic updates off",
            horizontalPadding = layout.horizontalPadding
        ) {
            Switch(
                checked = enabled,
                onCheckedChange = { viewModel.setRotationEnabled(context, it) },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = tokens.onAccent,
                    checkedTrackColor = tokens.accent,
                    uncheckedThumbColor = tokens.textSecondary,
                    uncheckedTrackColor = tokens.control,
                    uncheckedBorderColor = tokens.borderStrong
                )
            )
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.TopCenter
        ) {
            if (layout.isWide) {
                Row(
                    modifier = Modifier
                        .widthIn(max = 1080.dp)
                        .fillMaxSize()
                        .padding(horizontal = layout.horizontalPadding, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(24.dp)
                ) {
                    // Left pane: Target device previews + status
                    Column(
                        modifier = Modifier
                            .weight(0.44f)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        if (!hasStoragePermission) {
                            PermissionPromptCard(
                                onGrant = { permissionLauncher.launch(requiredPermission) }
                            )
                        }
                        TargetScreensCard(
                            homeWallpaper = homeWallpaperBitmap,
                            lockWallpaper = lockWallpaperBitmap,
                            homeSelected = homeSelected,
                            lockSelected = lockSelected,
                            separateScreens = separateScreensActive,
                            isLoading = isWpLoading,
                            onToggleHome = toggleHomeTarget,
                            onToggleLock = toggleLockTarget,
                            onToggleSeparateScreens = onToggleSeparateScreens
                        )
                        if (enabled) {
                            RotationStatusCard(lastTime = lastTime, duration = duration)
                        }
                    }

                    // Right pane: Source, interval, and Rotate Now
                    Column(
                        modifier = Modifier
                            .weight(0.56f)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState())
                            .padding(bottom = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(20.dp)
                    ) {
                        RotationSourceSection(
                            mode = mode,
                            rotationVal = rotationVal,
                            lockCategory = lockCategory,
                            separateScreens = separateScreensActive,
                            categories = categories,
                            colorOptions = colorOptions,
                            onSelectMode = { newMode, defaultVal ->
                                viewModel.setRotationMode(newMode)
                                viewModel.setRotationValue(defaultVal)
                            },
                            onSelectValue = viewModel::setRotationValue,
                            onSelectLockCategory = viewModel::setRotationLockCategory
                        )

                        IntervalSection(
                            duration = duration,
                            durationPreset = durationPreset,
                            customHoursText = customHoursText,
                            onCustomHoursChange = { text ->
                                val cleanText = text.filter { it.isDigit() }
                                customHoursText = cleanText
                                val hoursVal = cleanText.toIntOrNull()
                                if (hoursVal != null && hoursVal > 0) {
                                    viewModel.setRotationDuration(context, hoursVal)
                                }
                            },
                            onSelectPresetHours = { hrs ->
                                viewModel.setRotationDuration(context, hrs)
                            },
                            onDoneIme = { focusManager.clearFocus() }
                        )

                        WallPrimaryPillButton(
                            text = "Rotate now",
                            icon = Icons.Outlined.Refresh,
                            enabled = enabled,
                            onClick = {
                                viewModel.rotateNow(context)
                                Toast.makeText(context, "Queued wallpaper update", Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(
                            start = layout.horizontalPadding,
                            end = layout.horizontalPadding,
                            top = 8.dp,
                            bottom = 24.dp
                        ),
                    verticalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    if (!hasStoragePermission) {
                        PermissionPromptCard(
                            onGrant = { permissionLauncher.launch(requiredPermission) }
                        )
                    }

                    TargetScreensCard(
                        homeWallpaper = homeWallpaperBitmap,
                        lockWallpaper = lockWallpaperBitmap,
                        homeSelected = homeSelected,
                        lockSelected = lockSelected,
                        separateScreens = separateScreensActive,
                        isLoading = isWpLoading,
                        onToggleHome = toggleHomeTarget,
                        onToggleLock = toggleLockTarget,
                        onToggleSeparateScreens = onToggleSeparateScreens
                    )

                    RotationSourceSection(
                        mode = mode,
                        rotationVal = rotationVal,
                        lockCategory = lockCategory,
                        separateScreens = separateScreensActive,
                        categories = categories,
                        colorOptions = colorOptions,
                        onSelectMode = { newMode, defaultVal ->
                            viewModel.setRotationMode(newMode)
                            viewModel.setRotationValue(defaultVal)
                        },
                        onSelectValue = viewModel::setRotationValue,
                        onSelectLockCategory = viewModel::setRotationLockCategory
                    )

                    IntervalSection(
                        duration = duration,
                        durationPreset = durationPreset,
                        customHoursText = customHoursText,
                        onCustomHoursChange = { text ->
                            val cleanText = text.filter { it.isDigit() }
                            customHoursText = cleanText
                            val hoursVal = cleanText.toIntOrNull()
                            if (hoursVal != null && hoursVal > 0) {
                                viewModel.setRotationDuration(context, hoursVal)
                            }
                        },
                        onSelectPresetHours = { hrs ->
                            viewModel.setRotationDuration(context, hrs)
                        },
                        onDoneIme = { focusManager.clearFocus() }
                    )

                    if (enabled) {
                        RotationStatusCard(lastTime = lastTime, duration = duration)
                    }

                    WallPrimaryPillButton(
                        text = "Rotate now",
                        icon = Icons.Outlined.Refresh,
                        enabled = enabled,
                        onClick = {
                            viewModel.rotateNow(context)
                            Toast.makeText(context, "Queued wallpaper update", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

@Composable
private fun PermissionPromptCard(onGrant: () -> Unit) {
    val tokens = WallTheme.tokens
    WallHairlineCard(contentPadding = PaddingValues(16.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 12.dp)
            ) {
                Text(
                    text = "Live screen preview",
                    style = MaterialTheme.typography.titleSmall,
                    color = tokens.textPrimary
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "Allow media permission to preview your active wallpaper.",
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.textSecondary
                )
            }
            WallSecondaryPillButton(
                text = "Allow",
                onClick = onGrant
            )
        }
    }
}

@Composable
private fun TargetScreensCard(
    homeWallpaper: ImageBitmap?,
    lockWallpaper: ImageBitmap?,
    homeSelected: Boolean,
    lockSelected: Boolean,
    separateScreens: Boolean,
    isLoading: Boolean,
    onToggleHome: () -> Unit,
    onToggleLock: () -> Unit,
    onToggleSeparateScreens: (Boolean) -> Unit
) {
    val tokens = WallTheme.tokens
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        WallSectionHeading(title = "Target screens")
        WallHairlineCard(contentPadding = PaddingValues(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                ScreenTargetPreviewItem(
                    label = "Home screen",
                    wallpaper = homeWallpaper,
                    selected = homeSelected,
                    isLoading = isLoading,
                    onClick = onToggleHome,
                    modifier = Modifier.weight(1f)
                )
                ScreenTargetPreviewItem(
                    label = "Lock screen",
                    wallpaper = lockWallpaper,
                    selected = lockSelected,
                    isLoading = isLoading,
                    onClick = onToggleLock,
                    modifier = Modifier.weight(1f)
                )
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                Spacer(Modifier.height(14.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(tokens.border)
                )
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "Separate wallpapers",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = tokens.textPrimary
                        )
                        Text(
                            text = "Use different wallpapers for home and lock screens",
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.textSecondary
                        )
                    }
                    Switch(
                        checked = separateScreens,
                        onCheckedChange = onToggleSeparateScreens,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = tokens.onAccent,
                            checkedTrackColor = tokens.accent,
                            uncheckedThumbColor = tokens.textSecondary,
                            uncheckedTrackColor = tokens.control,
                            uncheckedBorderColor = tokens.borderStrong
                        )
                    )
                }
            }
        }
    }
}

@Composable
private fun ScreenTargetPreviewItem(
    label: String,
    wallpaper: ImageBitmap?,
    selected: Boolean,
    isLoading: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = WallTheme.tokens
    Column(
        modifier = modifier.clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            onClick = onClick
        ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        PhoneMockup(
            wallpaper = wallpaper,
            selected = selected,
            accentColor = tokens.accent,
            isLoading = isLoading
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = if (selected) Icons.Default.CheckCircle else Icons.Outlined.Circle,
                contentDescription = null,
                tint = if (selected) tokens.accent else tokens.textSecondary,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                ),
                color = if (selected) tokens.textPrimary else tokens.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun RotationSourceSection(
    mode: String,
    rotationVal: String,
    lockCategory: String,
    separateScreens: Boolean,
    categories: List<String>,
    colorOptions: List<Pair<String, Color>>,
    onSelectMode: (String, String) -> Unit,
    onSelectValue: (String) -> Unit,
    onSelectLockCategory: (String) -> Unit
) {
    val tokens = WallTheme.tokens
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        WallSectionHeading(title = "Rotation source")

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            maxItemsInEachRow = 2,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            SourceCard(
                title = "Random",
                description = "Pick across all wallpapers",
                selected = mode == "random",
                icon = Icons.Outlined.Casino,
                modifier = Modifier.weight(1f),
                onClick = { onSelectMode("random", "") }
            )
            SourceCard(
                title = "Favorites",
                description = "Only saved wallpapers",
                selected = mode == "favorites",
                icon = Icons.Outlined.FavoriteBorder,
                modifier = Modifier.weight(1f),
                onClick = { onSelectMode("favorites", "") }
            )
            SourceCard(
                title = "Category",
                description = "Match a chosen category",
                selected = mode == "category",
                icon = Icons.Outlined.Category,
                modifier = Modifier.weight(1f),
                onClick = { onSelectMode("category", categories.firstOrNull() ?: "") }
            )
            SourceCard(
                title = "Color",
                description = "Filter by primary tone",
                selected = mode == "color",
                icon = Icons.Outlined.Palette,
                modifier = Modifier.weight(1f),
                onClick = { onSelectMode("color", "blue") }
            )
        }

        AnimatedVisibility(
            visible = mode == "category",
            enter = fadeIn(tween(180, easing = WallEase)) + expandVertically(tween(200, easing = WallEase)),
            exit = fadeOut(tween(150, easing = WallEase)) + shrinkVertically(tween(180, easing = WallEase))
        ) {
            WallHairlineCard(contentPadding = PaddingValues(14.dp)) {
                if (separateScreens) {
                    CategoryDropdownField(
                        label = "Home screen category",
                        selectedValue = rotationVal,
                        categories = categories,
                        onSelect = onSelectValue
                    )
                    Spacer(Modifier.height(14.dp))
                    CategoryDropdownField(
                        label = "Lock screen category",
                        selectedValue = lockCategory.ifEmpty { rotationVal },
                        categories = categories,
                        onSelect = onSelectLockCategory
                    )
                } else {
                    CategoryDropdownField(
                        label = "Selected category",
                        selectedValue = rotationVal,
                        categories = categories,
                        onSelect = onSelectValue
                    )
                }
            }
        }

        AnimatedVisibility(
            visible = mode == "color",
            enter = fadeIn(tween(180, easing = WallEase)) + expandVertically(tween(200, easing = WallEase)),
            exit = fadeOut(tween(150, easing = WallEase)) + shrinkVertically(tween(180, easing = WallEase))
        ) {
            WallHairlineCard(contentPadding = PaddingValues(14.dp)) {
                Text(
                    text = "Primary tone",
                    style = MaterialTheme.typography.labelMedium,
                    color = tokens.textSecondary
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    colorOptions.forEach { (name, color) ->
                        val isColorSelected = rotationVal.equals(name, ignoreCase = true)
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(color)
                                .border(
                                    width = if (isColorSelected) 2.5.dp else 1.dp,
                                    color = if (isColorSelected) tokens.accent else tokens.borderStrong,
                                    shape = CircleShape
                                )
                                .clickable { onSelectValue(name) },
                            contentAlignment = Alignment.Center
                        ) {
                            if (isColorSelected) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = null,
                                    tint = if (color == Color.White || color == Color(0xFFFFEB3B)) Color.Black else Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CategoryDropdownField(
    label: String,
    selectedValue: String,
    categories: List<String>,
    onSelect: (String) -> Unit
) {
    val tokens = WallTheme.tokens
    Text(
        text = label,
        style = MaterialTheme.typography.labelMedium,
        color = tokens.textSecondary
    )
    Spacer(Modifier.height(8.dp))
    var expanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = !expanded }
    ) {
        val displayCurrent = selectedValue.removePrefix("#").trim().replaceFirstChar {
            if (it.isLowerCase()) it.titlecase(Locale.getDefault()) else it.toString()
        }.ifEmpty { "Select category" }

        OutlinedTextField(
            value = displayCurrent,
            onValueChange = {},
            readOnly = true,
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            shape = RoundedCornerShape(WallRadius.control),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = tokens.control,
                unfocusedContainerColor = tokens.control,
                focusedTextColor = tokens.textPrimary,
                unfocusedTextColor = tokens.textPrimary,
                focusedBorderColor = tokens.accent,
                unfocusedBorderColor = tokens.border
            ),
            modifier = Modifier
                .fillMaxWidth()
                .menuAnchor()
        )

        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.background(tokens.card)
        ) {
            categories.forEach { cat ->
                val displayCat = cat.removePrefix("#").trim().replaceFirstChar {
                    if (it.isLowerCase()) it.titlecase(Locale.getDefault()) else it.toString()
                }
                DropdownMenuItem(
                    text = { Text(displayCat, color = tokens.textPrimary) },
                    onClick = {
                        onSelect(cat)
                        expanded = false
                    }
                )
            }
        }
    }
}

@Composable
private fun IntervalSection(
    duration: Int,
    durationPreset: String,
    customHoursText: String,
    onCustomHoursChange: (String) -> Unit,
    onSelectPresetHours: (Int) -> Unit,
    onDoneIme: () -> Unit
) {
    val tokens = WallTheme.tokens
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        WallSectionHeading(title = "Rotation interval")

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("12h" to 12, "24h" to 24, "48h" to 48, "Custom" to 0).forEach { (label, hrs) ->
                val isSelected = (label == "Custom" && durationPreset == "custom") ||
                    (label != "Custom" && durationPreset != "custom" && duration == hrs)

                Surface(
                    onClick = {
                        if (label != "Custom") {
                            onSelectPresetHours(hrs)
                        } else {
                            onSelectPresetHours(customHoursText.toIntOrNull() ?: 6)
                        }
                    },
                    shape = RoundedCornerShape(WallRadius.control),
                    color = if (isSelected) tokens.accent else tokens.card,
                    border = BorderStroke(1.dp, if (isSelected) tokens.accent else tokens.border),
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 44.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge.tabular.copy(
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                            ),
                            color = if (isSelected) tokens.onAccent else tokens.textPrimary,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = durationPreset == "custom",
            enter = fadeIn(tween(180, easing = WallEase)) + expandVertically(tween(200, easing = WallEase)),
            exit = fadeOut(tween(150, easing = WallEase)) + shrinkVertically(tween(180, easing = WallEase))
        ) {
            OutlinedTextField(
                value = customHoursText,
                onValueChange = onCustomHoursChange,
                label = { Text("Hours interval") },
                placeholder = { Text("6") },
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Number,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(onDone = { onDoneIme() }),
                suffix = { Text("hours") },
                shape = RoundedCornerShape(WallRadius.control),
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = tokens.card,
                    unfocusedContainerColor = tokens.card,
                    focusedTextColor = tokens.textPrimary,
                    unfocusedTextColor = tokens.textPrimary,
                    focusedBorderColor = tokens.accent,
                    unfocusedBorderColor = tokens.border
                )
            )
        }
    }
}

@Composable
private fun RotationStatusCard(lastTime: Long, duration: Int) {
    val tokens = WallTheme.tokens
    WallHairlineCard(contentPadding = PaddingValues(16.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Last rotated",
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.textSecondary
                )
                Text(
                    text = if (lastTime == 0L) "Never" else {
                        val diff = System.currentTimeMillis() - lastTime
                        val diffMins = diff / (60 * 1000)
                        val diffHours = diffMins / 60
                        when {
                            diffMins < 1 -> "Just now"
                            diffHours < 1 -> "${diffMins}m ago"
                            else -> "${diffHours}h ago"
                        }
                    },
                    style = MaterialTheme.typography.bodySmall.tabular.copy(fontWeight = FontWeight.Medium),
                    color = tokens.textPrimary
                )
            }

            WallHairlineDivider()

            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Next rotation",
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.textSecondary
                )
                Text(
                    text = if (lastTime == 0L) "Pending first run" else {
                        val elapsed = System.currentTimeMillis() - lastTime
                        val limit = duration.toLong() * 60 * 60 * 1000
                        val remaining = limit - elapsed
                        if (remaining <= 0) "Any moment" else {
                            val remHours = remaining / (60 * 60 * 1000)
                            val remMins = (remaining % (60 * 60 * 1000)) / (60 * 1000)
                            if (remHours > 0) "${remHours}h ${remMins}m" else "${remMins}m"
                        }
                    },
                    style = MaterialTheme.typography.bodySmall.tabular.copy(fontWeight = FontWeight.Medium),
                    color = tokens.textPrimary
                )
            }
        }
    }
}

@Composable
fun PhoneMockup(
    wallpaper: ImageBitmap?,
    selected: Boolean,
    accentColor: Color,
    isLoading: Boolean
) {
    val tokens = WallTheme.tokens
    Surface(
        shape = RoundedCornerShape(WallRadius.card),
        color = tokens.control,
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) accentColor else tokens.border
        ),
        shadowElevation = 0.dp,
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(0.58f)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            if (wallpaper != null) {
                Image(
                    bitmap = wallpaper,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(tokens.control),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Wallpaper,
                        contentDescription = null,
                        tint = tokens.textSecondary,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }

            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(22.dp),
                    color = accentColor,
                    strokeWidth = 2.dp
                )
            }
        }
    }
}

private fun decodeScaledWallpaper(context: android.content.Context, fd: java.io.FileDescriptor): Drawable? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFileDescriptor(fd, null, bounds)
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

    var sampleSize = 1
    while (bounds.outWidth / (sampleSize * 2) >= 720 && bounds.outHeight / (sampleSize * 2) >= 720) {
        sampleSize *= 2
    }
    try {
        android.system.Os.lseek(fd, 0L, android.system.OsConstants.SEEK_SET)
    } catch (_: Throwable) {
        return null
    }
    val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
    return BitmapFactory.decodeFileDescriptor(fd, null, decodeOpts)?.let { bmp ->
        BitmapDrawable(context.resources, bmp)
    }
}

private fun drawableToPreviewImageBitmap(drawable: Drawable?, maxSidePx: Int = 420): ImageBitmap? {
    if (drawable == null) return null
    val intrinsicW = drawable.intrinsicWidth.takeIf { it > 0 } ?: maxSidePx
    val intrinsicH = drawable.intrinsicHeight.takeIf { it > 0 } ?: maxSidePx
    val scale = minOf(1f, maxSidePx.toFloat() / maxOf(intrinsicW, intrinsicH).toFloat())
    val targetW = (intrinsicW * scale).toInt().coerceAtLeast(1)
    val targetH = (intrinsicH * scale).toInt().coerceAtLeast(1)
    return drawable.toBitmap(width = targetW, height = targetH, config = Bitmap.Config.RGB_565).asImageBitmap()
}

@Composable
fun SourceCard(
    title: String,
    description: String,
    selected: Boolean,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val tokens = WallTheme.tokens
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.97f else 1f,
        animationSpec = tween(durationMillis = 160, easing = WallEase),
        label = "source_scale"
    )

    val cardBg = if (selected) tokens.accent.copy(alpha = 0.12f) else tokens.card
    val cardBorder = if (selected) tokens.accent else tokens.border

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(WallRadius.card),
        color = cardBg,
        border = BorderStroke(1.dp, cardBorder),
        interactionSource = interactionSource,
        shadowElevation = 0.dp,
        modifier = modifier
            .defaultMinSize(minHeight = 112.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.Start
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .background(
                        color = if (selected) tokens.accent.copy(alpha = 0.18f) else tokens.control,
                        shape = RoundedCornerShape(WallRadius.control)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (selected) tokens.accent else tokens.textSecondary,
                    modifier = Modifier.size(18.dp)
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium),
                    color = if (selected) tokens.accent else tokens.textPrimary,
                    maxLines = 1
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                    color = tokens.textSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
