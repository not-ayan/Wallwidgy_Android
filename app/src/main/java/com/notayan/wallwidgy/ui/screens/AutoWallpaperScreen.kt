package com.notayan.wallwidgy.ui.screens

import android.Manifest
import android.app.WallpaperManager
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.ParcelFileDescriptor
import android.provider.MediaStore
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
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
import androidx.core.graphics.drawable.toBitmap
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.size.Precision
import com.notayan.wallwidgy.data.Wallpaper as WallpaperItem
import com.notayan.wallwidgy.data.cacheUrl
import com.notayan.wallwidgy.ui.components.feedbackClick
import com.notayan.wallwidgy.ui.components.VerticalScrollStateScrollbar
import com.notayan.wallwidgy.ui.components.WallCircleIconButton
import com.notayan.wallwidgy.ui.components.WallEase
import com.notayan.wallwidgy.ui.components.WallHairlineCard
import com.notayan.wallwidgy.ui.components.WallHairlineDivider
import com.notayan.wallwidgy.ui.components.WallPrimaryPillButton
import com.notayan.wallwidgy.ui.components.WallRadius
import com.notayan.wallwidgy.ui.components.WallScreenHeader
import com.notayan.wallwidgy.ui.components.WallSecondaryPillButton
import com.notayan.wallwidgy.ui.components.WallSectionHeading
import com.notayan.wallwidgy.ui.components.WallSwitch
import com.notayan.wallwidgy.ui.components.rememberWallLayout
import com.notayan.wallwidgy.ui.icons.Casino
import com.notayan.wallwidgy.ui.icons.Category
import com.notayan.wallwidgy.ui.icons.Circle
import com.notayan.wallwidgy.ui.icons.Folder
import com.notayan.wallwidgy.ui.icons.Palette
import com.notayan.wallwidgy.ui.icons.Download
import com.notayan.wallwidgy.ui.icons.WallIcons
import com.notayan.wallwidgy.ui.icons.Wallpaper
import com.notayan.wallwidgy.ui.theme.WallTheme
import com.notayan.wallwidgy.ui.theme.tabular
import com.notayan.wallwidgy.ui.viewmodel.UiState
import com.notayan.wallwidgy.ui.viewmodel.WallpaperViewModel
import com.notayan.wallwidgy.worker.extractFolderDisplayName
import com.notayan.wallwidgy.worker.listFolderImages
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.FileDescriptor
import java.io.FileInputStream
import java.util.Locale

private val PresetHourSet = setOf(1, 6, 24)
private val IntervalPresets = listOf("1h" to 1, "6h" to 6, "24h" to 24, "Custom" to 0)
private val RotationColorOptions = listOf(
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

@Composable
fun AutoWallpaperScreen(
    viewModel: WallpaperViewModel,
    hasUpdateAvailable: Boolean = false,
    onOpenSettings: () -> Unit = {}
) {
    val context = LocalContext.current
    val tokens = WallTheme.tokens
    val focusManager = LocalFocusManager.current
    val layout = rememberWallLayout()

    val enabled by viewModel.rotationEnabled.collectAsState()
    val mode by viewModel.rotationMode.collectAsState()
    val rotationVal by viewModel.rotationValue.collectAsState()
    val duration by viewModel.rotationDuration.collectAsState()
    val target by viewModel.rotationTarget.collectAsState()
    val separateScreens by viewModel.rotationSeparateScreens.collectAsState()
    val lockCategory by viewModel.rotationLockCategory.collectAsState()
    val order by viewModel.rotationOrder.collectAsState()
    val wifiOnly by viewModel.rotationWifiOnly.collectAsState()
    val chargingOnly by viewModel.rotationChargingOnly.collectAsState()
    val showNotification by viewModel.rotationShowNotification.collectAsState()
    val folderUri by viewModel.rotationFolderUri.collectAsState()
    val lockFolderUri by viewModel.rotationLockFolderUri.collectAsState()
    val lastTime by viewModel.rotationLastTime.collectAsState()
    val lastFile by viewModel.rotationLastFile.collectAsState()
    val lastLockFile by viewModel.rotationLastLockFile.collectAsState()
    val lastError by viewModel.rotationLastError.collectAsState()
    val categories by viewModel.availableCategories.collectAsState()
    val uiState by viewModel.uiState.collectAsState()
    val cachedPreviews by viewModel.systemWallpaperPreviews.collectAsState()

    var hasStoragePermission by remember {
        mutableStateOf(hasWallpaperReadPermission(context))
    }

    var pendingBackup by rememberSaveable { mutableStateOf(false) }
    var notificationGranted by remember { mutableStateOf(context.canPostNotifications()) }
    val notificationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        notificationGranted = granted
        viewModel.setRotationShowNotification(granted)
    }
    val toggleNotifications: (Boolean) -> Unit = { checked ->
        if (checked && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !context.canPostNotifications()
        ) {
            notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            viewModel.setRotationShowNotification(checked)
        }
    }

    var previewRefreshTick by remember { mutableIntStateOf(0) }
    fun refreshWallpaperAccess() {
        val permitted = hasWallpaperReadPermission(context)
        if (permitted != hasStoragePermission) {
            hasStoragePermission = permitted
            viewModel.invalidateSystemWallpaperPreviews()
            previewRefreshTick++
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                notificationGranted = context.canPostNotifications()
                refreshWallpaperAccess()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    fun finishAccessRequest() {
        refreshWallpaperAccess()
        if (!hasStoragePermission) {
            pendingBackup = false
            Toast.makeText(context, "Wallpaper access was not granted", Toast.LENGTH_SHORT).show()
        }
    }
    val allFilesLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { finishAccessRequest() }
    fun requestAllFilesIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !Environment.isExternalStorageManager()) {
            val intent = Intent(
                Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                Uri.parse("package:${context.packageName}")
            )
            runCatching { allFilesLauncher.launch(intent) }.recoverCatching {
                allFilesLauncher.launch(Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION))
            }.onFailure { finishAccessRequest() }
        } else {
            finishAccessRequest()
        }
    }
    val mediaLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        if (context.hasPermission(wallpaperMediaPermission())) requestAllFilesIfNeeded()
        else finishAccessRequest()
    }
    val requestWallpaperPreviewPermission: () -> Unit = {
        val media = wallpaperMediaPermission()
        when {
            context.hasPermission(media) -> requestAllFilesIfNeeded()
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE ->
                mediaLauncher.launch(arrayOf(media, Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED))
            else -> mediaLauncher.launch(arrayOf(media))
        }
    }

    val homeFolderLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            viewModel.setRotationFolderUri(uri.toString())
        }
    }

    val lockFolderLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            viewModel.setRotationLockFolderUri(uri.toString())
        }
    }

    var isWpLoading by remember { mutableStateOf(true) }
    var isSavingCurrentWallpapers by remember { mutableStateOf(false) }
    val withGalleryAccess = rememberGalleryWriteRequest()
    val saveCurrentWallpapers: () -> Unit = {
        withGalleryAccess {
            pendingBackup = true
            if (!hasWallpaperReadPermission(context)) requestWallpaperPreviewPermission()
        }
    }
    LaunchedEffect(pendingBackup, hasStoragePermission) {
        if (pendingBackup && hasStoragePermission) {
            isSavingCurrentWallpapers = true
            val result = withContext(Dispatchers.IO) {
                saveCurrentSystemWallpapers(context.applicationContext)
            }
            pendingBackup = false
            isSavingCurrentWallpapers = false
            Toast.makeText(context, result.message, Toast.LENGTH_SHORT).show()
        }
    }

    LaunchedEffect(hasStoragePermission, lastTime, previewRefreshTick, cachedPreviews == null) {
        if (!hasStoragePermission) {
            viewModel.invalidateSystemWallpaperPreviews()
            isWpLoading = false
            return@LaunchedEffect
        }
        if (cachedPreviews?.first != null && previewRefreshTick == 0 && lastTime == 0L) {
            isWpLoading = false
            return@LaunchedEffect
        }
        isWpLoading = true
        val pair = withContext(Dispatchers.IO) {
            loadSystemWallpaperPreviews(context.applicationContext)
        }
        viewModel.setSystemWallpaperPreviews(pair.first, pair.second)
        isWpLoading = false
    }

    val homeFolderCount by produceState(initialValue = 0, folderUri) {
        value = if (folderUri.isNotBlank()) {
            withContext(Dispatchers.IO) { listFolderImages(context.applicationContext, folderUri).size }
        } else {
            0
        }
    }
    val lockFolderCount by produceState(initialValue = 0, lockFolderUri) {
        value = if (lockFolderUri.isNotBlank()) {
            withContext(Dispatchers.IO) { listFolderImages(context.applicationContext, lockFolderUri).size }
        } else {
            0
        }
    }

    val catalogWallpapers = remember(uiState) {
        (uiState as? UiState.Success)?.wallpapers.orEmpty()
    }
    val homeFallbackModel = remember(lastFile, catalogWallpapers) {
        resolveLastPreviewModel(lastFile, catalogWallpapers)
    }
    val lockFallbackModel = remember(lastLockFile, catalogWallpapers) {
        resolveLastPreviewModel(lastLockFile, catalogWallpapers)
    }

    var isCustomMode by rememberSaveable { mutableStateOf(duration !in PresetHourSet) }
    var customHoursText by rememberSaveable {
        mutableStateOf(if (duration !in PresetHourSet) duration.toString() else "12")
    }

    LaunchedEffect(duration) {
        if (duration !in PresetHourSet) {
            isCustomMode = true
            if (customHoursText.toIntOrNull() != duration) {
                customHoursText = duration.toString()
            }
        }
    }

    // Debounce custom-hours updates so typing doesn't reschedule WorkManager per keystroke on Main
    LaunchedEffect(customHoursText, isCustomMode) {
        if (!isCustomMode) return@LaunchedEffect
        val parsed = customHoursText.toIntOrNull() ?: return@LaunchedEffect
        if (parsed <= 0 || parsed == duration) return@LaunchedEffect
        delay(350L)
        viewModel.setRotationDuration(context, parsed)
    }

    val homeSelected = target == "home" || target == "both"
    val lockSelected = target == "lock" || target == "both"

    val toggleHomeTarget: () -> Unit = {
        val newTarget = when (target) {
            "both" -> "lock"
            "home", "lock" -> "both"
            else -> "home"
        }
        viewModel.setRotationTarget(newTarget)
    }

    val toggleLockTarget: () -> Unit = {
        val newTarget = when (target) {
            "both" -> "home"
            "lock", "home" -> "both"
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

    val onSelectMode: (String, String) -> Unit = { newMode, defaultVal ->
        viewModel.setRotationMode(context, newMode)
        if (newMode != "folder") {
            viewModel.setRotationValue(defaultVal)
        }
    }

    val onCustomHoursChange: (String) -> Unit = { text ->
        customHoursText = text.filter { it.isDigit() }
    }

    val onSelectPresetHours: (Int) -> Unit = { hrs ->
        isCustomMode = false
        viewModel.setRotationDuration(context, hrs)
    }

    val onSelectCustomMode: () -> Unit = {
        isCustomMode = true
        val parsed = customHoursText.toIntOrNull()
        if (parsed != null && parsed > 0 && parsed != duration) {
            viewModel.setRotationDuration(context, parsed)
        }
    }

    val onDoneIme: () -> Unit = {
        focusManager.clearFocus()
        val parsed = customHoursText.toIntOrNull()
        if (isCustomMode && parsed != null && parsed > 0 && parsed != duration) {
            viewModel.setRotationDuration(context, parsed)
        }
    }

    val onRotateNow: () -> Unit = {
        val parsed = customHoursText.toIntOrNull()
        if (isCustomMode && parsed != null && parsed > 0 && parsed != duration) {
            viewModel.setRotationDuration(context, parsed)
        }
        viewModel.rotateNow(context)
        Toast.makeText(context, "Queued wallpaper update", Toast.LENGTH_SHORT).show()
    }

    val separateScreensActive = separateScreens && target == "both"
    val homeWallpaperBitmap = cachedPreviews?.first
    val lockWallpaperBitmap = cachedPreviews?.second

    Column(modifier = Modifier.fillMaxSize()) {
        WallScreenHeader(
            title = "Auto rotate",
            subtitle = if (enabled) "Every ${duration}h on ${target.replaceFirstChar { it.uppercase() }}" else "Automatic updates off",
            horizontalPadding = layout.horizontalPadding
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                WallSwitch(
                    animateThumb = true,
                    checked = enabled,
                    onCheckedChange = { checked ->
                        viewModel.setRotationEnabled(context, checked)
                        if (checked && showNotification && !notificationGranted) toggleNotifications(true)
                    }
                )
                if (!layout.isWide) {
                    Box(contentAlignment = Alignment.TopEnd) {
                        WallCircleIconButton(
                            icon = WallIcons.SettingsOutlined,
                            contentDescription = "Settings",
                            containerColor = tokens.control,
                            borderColor = tokens.border,
                            onClick = onOpenSettings
                        )
                        if (hasUpdateAvailable) {
                            Box(
                                modifier = Modifier
                                    .padding(top = 4.dp, end = 4.dp)
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(tokens.accent)
                            )
                        }
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.TopCenter
        ) {
            if (layout.isWide) {
                val leftScroll = rememberScrollState()
                val rightScroll = rememberScrollState()
                val navBottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
                Row(
                    modifier = Modifier
                        .widthIn(max = 1080.dp)
                        .fillMaxSize()
                        .padding(horizontal = layout.horizontalPadding, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(24.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .weight(0.44f)
                            .fillMaxHeight()
                            .verticalScroll(leftScroll)
                            .padding(bottom = 104.dp + navBottomInset),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        if (!hasStoragePermission) {
                            PermissionPromptCard(onGrant = requestWallpaperPreviewPermission)
                        }
                        TargetScreensCard(
                            homeWallpaper = homeWallpaperBitmap,
                            lockWallpaper = lockWallpaperBitmap,
                            homeFallbackModel = homeFallbackModel,
                            lockFallbackModel = lockFallbackModel,
                            homeSelected = homeSelected,
                            lockSelected = lockSelected,
                            separateScreens = separateScreensActive,
                            isLoading = isWpLoading,
                            isSavingCurrent = isSavingCurrentWallpapers,
                            onSaveCurrent = saveCurrentWallpapers,
                            onRefreshPreviews = {
                                viewModel.invalidateSystemWallpaperPreviews()
                                previewRefreshTick++
                            },
                            onToggleHome = toggleHomeTarget,
                            onToggleLock = toggleLockTarget,
                            onToggleSeparateScreens = onToggleSeparateScreens
                        )
                        if (enabled || !lastError.isNullOrBlank()) {
                            RotationStatusCard(lastTime = lastTime, duration = duration, lastError = lastError)
                        }
                    }

                    Box(
                        modifier = Modifier
                            .weight(0.56f)
                            .fillMaxHeight()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rightScroll)
                                .padding(bottom = 104.dp + navBottomInset),
                            verticalArrangement = Arrangement.spacedBy(20.dp)
                        ) {
                            RotationSourceSection(
                                mode = mode,
                                rotationVal = rotationVal,
                                lockCategory = lockCategory,
                                separateScreens = separateScreensActive,
                                categories = categories,
                                folderUri = folderUri,
                                lockFolderUri = lockFolderUri,
                                homeFolderCount = homeFolderCount,
                                lockFolderCount = lockFolderCount,
                                onSelectMode = onSelectMode,
                                onSelectValue = viewModel::setRotationValue,
                                onSelectLockCategory = viewModel::setRotationLockCategory,
                                onPickHomeFolder = { homeFolderLauncher.launch(null) },
                                onPickLockFolder = { lockFolderLauncher.launch(null) },
                                onClearLockFolder = { viewModel.setRotationLockFolderUri("") }
                            )

                            IntervalSection(
                                duration = duration,
                                isCustomMode = isCustomMode,
                                customHoursText = customHoursText,
                                onCustomHoursChange = onCustomHoursChange,
                                onSelectPresetHours = onSelectPresetHours,
                                onSelectCustomMode = onSelectCustomMode,
                                onDoneIme = onDoneIme
                            )

                            RotationPreferencesCard(
                                order = order,
                                wifiOnly = wifiOnly,
                                chargingOnly = chargingOnly,
                                showNotification = showNotification && notificationGranted,
                                isFolderMode = mode == "folder",
                                onSelectOrder = viewModel::setRotationOrder,
                                onToggleWifiOnly = { viewModel.setRotationWifiOnly(context, it) },
                                onToggleChargingOnly = { viewModel.setRotationChargingOnly(context, it) },
                                onToggleShowNotification = toggleNotifications
                            )

                            WallPrimaryPillButton(
                                text = "Rotate now",
                                icon = Icons.Outlined.Refresh,
                                enabled = enabled && (mode != "folder" || folderUri.isNotBlank()),
                                onClick = onRotateNow,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        VerticalScrollStateScrollbar(
                            scrollState = rightScroll,
                            bottomPadding = 96.dp + navBottomInset
                        )
                    }
                }
            } else {
                val compactScrollState = rememberScrollState()
                val navBottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(compactScrollState)
                        .padding(
                            start = layout.horizontalPadding,
                            end = layout.horizontalPadding,
                            top = 8.dp,
                            bottom = 96.dp + navBottomInset
                        ),
                    verticalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    if (!hasStoragePermission) {
                        PermissionPromptCard(onGrant = requestWallpaperPreviewPermission)
                    }

                    TargetScreensCard(
                        homeWallpaper = homeWallpaperBitmap,
                        lockWallpaper = lockWallpaperBitmap,
                        homeFallbackModel = homeFallbackModel,
                        lockFallbackModel = lockFallbackModel,
                        homeSelected = homeSelected,
                        lockSelected = lockSelected,
                        separateScreens = separateScreensActive,
                        isLoading = isWpLoading,
                        isSavingCurrent = isSavingCurrentWallpapers,
                        onSaveCurrent = saveCurrentWallpapers,
                        onRefreshPreviews = {
                            viewModel.invalidateSystemWallpaperPreviews()
                            previewRefreshTick++
                        },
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
                        folderUri = folderUri,
                        lockFolderUri = lockFolderUri,
                        homeFolderCount = homeFolderCount,
                        lockFolderCount = lockFolderCount,
                        onSelectMode = onSelectMode,
                        onSelectValue = viewModel::setRotationValue,
                        onSelectLockCategory = viewModel::setRotationLockCategory,
                        onPickHomeFolder = { homeFolderLauncher.launch(null) },
                        onPickLockFolder = { lockFolderLauncher.launch(null) },
                        onClearLockFolder = { viewModel.setRotationLockFolderUri("") }
                    )

                    IntervalSection(
                        duration = duration,
                        isCustomMode = isCustomMode,
                        customHoursText = customHoursText,
                        onCustomHoursChange = onCustomHoursChange,
                        onSelectPresetHours = onSelectPresetHours,
                        onSelectCustomMode = onSelectCustomMode,
                        onDoneIme = onDoneIme
                    )

                    RotationPreferencesCard(
                        order = order,
                        wifiOnly = wifiOnly,
                        chargingOnly = chargingOnly,
                        showNotification = showNotification && notificationGranted,
                        isFolderMode = mode == "folder",
                        onSelectOrder = viewModel::setRotationOrder,
                        onToggleWifiOnly = { viewModel.setRotationWifiOnly(context, it) },
                        onToggleChargingOnly = { viewModel.setRotationChargingOnly(context, it) },
                        onToggleShowNotification = toggleNotifications
                    )

                    if (enabled || !lastError.isNullOrBlank()) {
                        RotationStatusCard(lastTime = lastTime, duration = duration, lastError = lastError)
                    }

                    WallPrimaryPillButton(
                        text = "Rotate now",
                        icon = Icons.Outlined.Refresh,
                        enabled = enabled && (mode != "folder" || folderUri.isNotBlank()),
                        onClick = onRotateNow,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                VerticalScrollStateScrollbar(
                    scrollState = compactScrollState,
                    bottomPadding = 86.dp + navBottomInset
                )
            }
        }
    }
}

private fun Context.canPostNotifications() =
    Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU || hasPermission(Manifest.permission.POST_NOTIFICATIONS)

private fun wallpaperMediaPermission() =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) Manifest.permission.READ_MEDIA_IMAGES
    else Manifest.permission.READ_EXTERNAL_STORAGE

private fun hasWallpaperReadPermission(context: Context) = wallpaperAccessGranted(
    sdk = Build.VERSION.SDK_INT,
    mediaGranted = context.hasPermission(wallpaperMediaPermission()),
    allFilesGranted = Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && Environment.isExternalStorageManager()
)

internal fun wallpaperAccessGranted(sdk: Int, mediaGranted: Boolean, allFilesGranted: Boolean) =
    mediaGranted && (sdk < Build.VERSION_CODES.TIRAMISU || allFilesGranted)

private fun loadSystemWallpaperPreviews(appContext: android.content.Context): Pair<ImageBitmap?, ImageBitmap?> {
    val wm = WallpaperManager.getInstance(appContext)

    val homeBitmap = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            wm.getWallpaperFile(WallpaperManager.FLAG_SYSTEM)?.use { pfd ->
                decodeScaledWallpaper(pfd.fileDescriptor)
            }
        } else {
            null
        }
    }.getOrNull() ?: runCatching {
        val drawable = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            wm.getDrawable(WallpaperManager.FLAG_SYSTEM)
        } else {
            @Suppress("DEPRECATION")
            wm.drawable
        }
        drawableToPreviewImageBitmap(drawable)
    }.getOrNull() ?: runCatching {
        drawableToPreviewImageBitmap(wm.peekDrawable())
    }.getOrNull()

    val lockBitmap = runCatching {
        when {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.N -> {
                wm.getWallpaperFile(WallpaperManager.FLAG_LOCK)?.use { pfd ->
                    decodeScaledWallpaper(pfd.fileDescriptor)
                } ?: if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                    drawableToPreviewImageBitmap(wm.getDrawable(WallpaperManager.FLAG_LOCK))
                        ?: drawableToPreviewImageBitmap(wm.getFastDrawable(WallpaperManager.FLAG_LOCK))
                } else {
                    null
                }
            }
            else -> null
        }
    }.getOrNull() ?: homeBitmap.takeIf {
        // A negative lock ID means Android shares the home wallpaper.
        runCatching { wm.getWallpaperId(WallpaperManager.FLAG_LOCK) }.getOrNull() == -1
    }

    return homeBitmap to lockBitmap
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
                    text = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        "Allow full photo access and All files access to read your active wallpapers"
                    } else {
                        "Allow media access to preview your active wallpapers"
                    },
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

private fun resolveLastPreviewModel(
    lastFileKey: String?,
    catalog: List<WallpaperItem>
): Any? {
    val clean = lastFileKey?.trim().orEmpty()
    if (clean.isEmpty()) return null
    if (clean.startsWith("content://", ignoreCase = true) || clean.startsWith("http", ignoreCase = true)) {
        return clean
    }
    val matched = catalog.firstOrNull { it.fileName.equals(clean, ignoreCase = true) }
    return matched?.cacheUrl
}

private data class SaveWallpapersResult(
    val savedCount: Int,
    val message: String
)

private fun saveCurrentSystemWallpapers(appContext: Context): SaveWallpapersResult {
    val wm = WallpaperManager.getInstance(appContext)
    val timestamp = System.currentTimeMillis()
    val savedLabels = mutableListOf<String>()

    fun detectImageFormat(bytes: ByteArray): Pair<String, String> {
        return when {
            bytes.size >= 8 &&
                bytes[0] == 0x89.toByte() && bytes[1] == 0x50.toByte() &&
                bytes[2] == 0x4E.toByte() && bytes[3] == 0x47.toByte() -> "image/png" to "png"
            bytes.size >= 12 &&
                bytes[0] == 'R'.code.toByte() && bytes[1] == 'I'.code.toByte() &&
                bytes[2] == 'F'.code.toByte() && bytes[3] == 'F'.code.toByte() &&
                bytes[8] == 'W'.code.toByte() && bytes[9] == 'E'.code.toByte() &&
                bytes[10] == 'B'.code.toByte() && bytes[11] == 'P'.code.toByte() -> "image/webp" to "webp"
            else -> "image/jpeg" to "jpg"
        }
    }

    fun writeStreamToMediaStore(label: String, pfd: ParcelFileDescriptor): Boolean {
        val bytes = ParcelFileDescriptor.AutoCloseInputStream(pfd).use { it.readBytes() }
        if (bytes.isEmpty()) return false
        val (mime, ext) = detectImageFormat(bytes)
        val fileName = "Wallwidgy_${label}_$timestamp.$ext"
        return insertBytesToGallery(appContext, fileName, mime, bytes)
    }

    fun writeBitmapToMediaStore(label: String, bitmap: Bitmap): Boolean {
        val fileName = "Wallwidgy_${label}_$timestamp.png"
        val resolver = appContext.contentResolver
        val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        } else {
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI
        }
        val details = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
            put(MediaStore.Images.Media.MIME_TYPE, "image/png")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/Wallwidgy")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
        }
        val uri = resolver.insert(collection, details) ?: return false
        return try {
            val ok = resolver.openOutputStream(uri)?.use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            } == true
            if (ok && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                details.clear()
                details.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(uri, details, null, null)
            } else if (!ok) {
                resolver.delete(uri, null, null)
            }
            ok
        } catch (_: Exception) {
            runCatching { resolver.delete(uri, null, null) }
            false
        }
    }

    fun saveScreen(flag: Int, label: String): Boolean {
        val rawSaved = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                wm.getWallpaperFile(flag)?.use { pfd -> writeStreamToMediaStore(label, pfd) } ?: false
            } else {
                false
            }
        }.getOrDefault(false)
        if (rawSaved) return true

        val drawable = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                wm.getDrawable(flag)
            } else if (flag == WallpaperManager.FLAG_SYSTEM) {
                @Suppress("DEPRECATION")
                wm.drawable
            } else {
                null
            }
        }.getOrNull() ?: if (flag == WallpaperManager.FLAG_SYSTEM) {
            runCatching { wm.peekDrawable() }.getOrNull()
        } else {
            null
        } ?: return false

        val bitmap = runCatching {
            drawable.toBitmap(
                width = drawable.intrinsicWidth.takeIf { it > 0 } ?: 1080,
                height = drawable.intrinsicHeight.takeIf { it > 0 } ?: 1920
            )
        }.getOrNull() ?: return false

        return try {
            writeBitmapToMediaStore(label, bitmap)
        } finally {
            bitmap.recycle()
        }
    }

    return try {
        val homeId = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            runCatching { wm.getWallpaperId(WallpaperManager.FLAG_SYSTEM) }.getOrDefault(-1)
        } else -1
        val lockId = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            runCatching { wm.getWallpaperId(WallpaperManager.FLAG_LOCK) }.getOrDefault(-1)
        } else -1
        val hasDistinctLock = Build.VERSION.SDK_INT >= Build.VERSION_CODES.N &&
            lockId > 0 && lockId != homeId

        if (saveScreen(WallpaperManager.FLAG_SYSTEM, if (hasDistinctLock) "Home" else "Current")) {
            savedLabels.add(if (hasDistinctLock) "Home" else "current")
        }
        if (hasDistinctLock && saveScreen(WallpaperManager.FLAG_LOCK, "Lock")) {
            savedLabels.add("Lock")
        }

        when {
            savedLabels.size == 2 -> SaveWallpapersResult(2, "Saved Home & Lock wallpapers to Pictures/Wallwidgy")
            savedLabels.size == 1 && hasDistinctLock -> SaveWallpapersResult(1, "Saved ${savedLabels.first()} wallpaper to Pictures/Wallwidgy")
            savedLabels.size == 1 -> SaveWallpapersResult(1, "Saved current wallpaper to Pictures/Wallwidgy")
            else -> SaveWallpapersResult(
                0,
                "Couldn't save the active wallpapers."
            )
        }
    } catch (e: SecurityException) {
        SaveWallpapersResult(
            0,
            "Android denied access to the active wallpapers"
        )
    } catch (e: Exception) {
        SaveWallpapersResult(0, "Save failed: ${e.message ?: "unknown error"}")
    }
}

private fun insertBytesToGallery(
    context: Context,
    fileName: String,
    mimeType: String,
    bytes: ByteArray
): Boolean {
    val resolver = context.contentResolver
    val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
    } else {
        MediaStore.Images.Media.EXTERNAL_CONTENT_URI
    }
    val details = ContentValues().apply {
        put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
        put(MediaStore.Images.Media.MIME_TYPE, mimeType)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/Wallwidgy")
            put(MediaStore.Images.Media.IS_PENDING, 1)
        }
    }
    val uri = resolver.insert(collection, details) ?: return false
    return try {
        resolver.openOutputStream(uri)?.use { out ->
            out.write(bytes)
        } ?: run {
            resolver.delete(uri, null, null)
            return false
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            details.clear()
            details.put(MediaStore.Images.Media.IS_PENDING, 0)
            resolver.update(uri, details, null, null)
        }
        true
    } catch (_: Exception) {
        runCatching { resolver.delete(uri, null, null) }
        false
    }
}

@Composable
private fun TargetScreensCard(
    homeWallpaper: ImageBitmap?,
    lockWallpaper: ImageBitmap?,
    homeFallbackModel: Any?,
    lockFallbackModel: Any?,
    homeSelected: Boolean,
    lockSelected: Boolean,
    separateScreens: Boolean,
    isLoading: Boolean,
    isSavingCurrent: Boolean,
    onSaveCurrent: () -> Unit,
    onRefreshPreviews: () -> Unit,
    onToggleHome: () -> Unit,
    onToggleLock: () -> Unit,
    onToggleSeparateScreens: (Boolean) -> Unit
) {
    val tokens = WallTheme.tokens
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            WallSectionHeading(
                title = "Target screens",
                modifier = Modifier.weight(1f)
            )
            IconButton(
                onClick = onRefreshPreviews,
                modifier = Modifier.size(28.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Refresh,
                    contentDescription = "Refresh screen previews",
                    tint = tokens.textSecondary,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
        WallHairlineCard(contentPadding = PaddingValues(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                ScreenTargetPreviewItem(
                    label = "Home screen",
                    wallpaper = homeWallpaper,
                    fallbackModel = homeFallbackModel,
                    selected = homeSelected,
                    isLoading = isLoading,
                    onClick = onToggleHome,
                    modifier = Modifier.weight(1f)
                )
                ScreenTargetPreviewItem(
                    label = "Lock screen",
                    wallpaper = lockWallpaper,
                    fallbackModel = lockFallbackModel,
                    selected = lockSelected,
                    isLoading = isLoading,
                    onClick = onToggleLock,
                    modifier = Modifier.weight(1f)
                )
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                Spacer(Modifier.height(14.dp))
                WallHairlineDivider()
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
                    WallSwitch(
                        animateThumb = true,
                        checked = separateScreens,
                        onCheckedChange = onToggleSeparateScreens
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            WallHairlineDivider()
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
                        text = "Backup current",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = tokens.textPrimary
                    )
                    Text(
                        text = "Save active home & lock wallpapers to gallery",
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.textSecondary
                    )
                }
                WallSecondaryPillButton(
                    text = if (isSavingCurrent) "Saving..." else "Save",
                    icon = if (isSavingCurrent) null else Icons.Outlined.Download,
                    enabled = !isSavingCurrent,
                    onClick = onSaveCurrent
                )
            }
        }
    }
}

@Composable
private fun ScreenTargetPreviewItem(
    label: String,
    wallpaper: ImageBitmap?,
    fallbackModel: Any?,
    selected: Boolean,
    isLoading: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = WallTheme.tokens
    Column(
        modifier = modifier.clickable(
            interactionSource = null,
            indication = null,
            onClick = feedbackClick(onClick)
        ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        PhoneMockup(
            wallpaper = wallpaper,
            fallbackModel = fallbackModel,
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

@Composable
private fun RotationSourceSection(
    mode: String,
    rotationVal: String,
    lockCategory: String,
    separateScreens: Boolean,
    categories: List<String>,
    folderUri: String,
    lockFolderUri: String,
    homeFolderCount: Int,
    lockFolderCount: Int,
    onSelectMode: (String, String) -> Unit,
    onSelectValue: (String) -> Unit,
    onSelectLockCategory: (String) -> Unit,
    onPickHomeFolder: () -> Unit,
    onPickLockFolder: () -> Unit,
    onClearLockFolder: () -> Unit
) {
    val tokens = WallTheme.tokens
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        WallSectionHeading(title = "Rotation source")

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Max),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SourceCard(
                    title = "Random",
                    description = "All wallpapers",
                    selected = mode == "random",
                    icon = Icons.Outlined.Casino,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    onClick = feedbackClick { onSelectMode("random", "") }
                )
                SourceCard(
                    title = "Favorites",
                    description = "Saved favorites",
                    selected = mode == "favorites",
                    icon = Icons.Outlined.FavoriteBorder,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    onClick = feedbackClick { onSelectMode("favorites", "") }
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Max),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SourceCard(
                    title = "Category",
                    description = "Match category",
                    selected = mode == "category",
                    icon = Icons.Outlined.Category,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    onClick = feedbackClick { onSelectMode("category", categories.firstOrNull() ?: "") }
                )
                SourceCard(
                    title = "Color",
                    description = "Match tone",
                    selected = mode == "color",
                    icon = Icons.Outlined.Palette,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    onClick = feedbackClick { onSelectMode("color", "blue") }
                )
            }

            CompactSourceRowCard(
                title = "Device folder",
                description = if (folderUri.isBlank()) {
                    "Rotate photos from a local folder"
                } else {
                    "${extractFolderDisplayName(folderUri)} · $homeFolderCount images"
                },
                selected = mode == "folder",
                icon = Icons.Outlined.Folder,
                onClick = feedbackClick { onSelectMode("folder", "") }
            )
        }

        AnimatedVisibility(
            visible = mode == "folder",
            enter = fadeIn(tween(180, easing = WallEase)) + expandVertically(tween(200, easing = WallEase)),
            exit = fadeOut(tween(150, easing = WallEase)) + shrinkVertically(tween(180, easing = WallEase))
        ) {
            WallHairlineCard(contentPadding = PaddingValues(16.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = if (separateScreens) "Home screen folder" else "Selected folder",
                                style = MaterialTheme.typography.titleSmall,
                                color = tokens.textPrimary
                            )
                            Text(
                                text = if (folderUri.isBlank()) {
                                    "Choose any image folder on your device"
                                } else {
                                    "${extractFolderDisplayName(folderUri)} ($homeFolderCount images)"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        WallSecondaryPillButton(
                            text = if (folderUri.isBlank()) "Choose" else "Change",
                            onClick = onPickHomeFolder
                        )
                    }

                    if (separateScreens) {
                        WallHairlineDivider()
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = "Lock screen folder",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = tokens.textPrimary
                                )
                                Text(
                                    text = if (lockFolderUri.isBlank()) {
                                        "Using main folder (picks a separate image)"
                                    } else {
                                        "${extractFolderDisplayName(lockFolderUri)} ($lockFolderCount images)"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = tokens.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (lockFolderUri.isNotBlank()) {
                                    WallSecondaryPillButton(
                                        text = "Reset",
                                        onClick = onClearLockFolder
                                    )
                                }
                                WallSecondaryPillButton(
                                    text = if (lockFolderUri.isBlank()) "Pick" else "Change",
                                    onClick = onPickLockFolder
                                )
                            }
                        }
                    }
                }
            }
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
                    RotationColorOptions.forEach { (name, color) ->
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
    val displayCategories = remember(categories) {
        categories.map { cat ->
            cat to cat.removePrefix("#").trim().replaceFirstChar {
                if (it.isLowerCase()) it.titlecase(Locale.getDefault()) else it.toString()
            }
        }
    }
    val displayCurrent = remember(selectedValue) {
        selectedValue.removePrefix("#").trim().replaceFirstChar {
            if (it.isLowerCase()) it.titlecase(Locale.getDefault()) else it.toString()
        }.ifEmpty { "Select category" }
    }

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
                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
        )

        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.background(tokens.card)
        ) {
            displayCategories.forEach { (rawCat, displayCat) ->
                DropdownMenuItem(
                    text = { Text(displayCat, color = tokens.textPrimary) },
                    onClick = {
                        onSelect(rawCat)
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
    isCustomMode: Boolean,
    customHoursText: String,
    onCustomHoursChange: (String) -> Unit,
    onSelectPresetHours: (Int) -> Unit,
    onSelectCustomMode: () -> Unit,
    onDoneIme: () -> Unit
) {
    val tokens = WallTheme.tokens
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        WallSectionHeading(title = "Rotation interval")

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            IntervalPresets.forEach { (label, hrs) ->
                val isSelected = if (label == "Custom") {
                    isCustomMode
                } else {
                    !isCustomMode && duration == hrs
                }

                Surface(
                    onClick = {
                        if (label != "Custom") {
                            onSelectPresetHours(hrs)
                        } else {
                            onSelectCustomMode()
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
            visible = isCustomMode,
            enter = fadeIn(tween(180, easing = WallEase)) + expandVertically(tween(200, easing = WallEase)),
            exit = fadeOut(tween(150, easing = WallEase)) + shrinkVertically(tween(180, easing = WallEase))
        ) {
            OutlinedTextField(
                value = customHoursText,
                onValueChange = onCustomHoursChange,
                label = { Text("Hours interval") },
                placeholder = { Text("12") },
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
private fun RotationStatusCard(
    lastTime: Long,
    duration: Int,
    lastError: String? = null
) {
    val tokens = WallTheme.tokens
    val (lastRotatedText, nextRotationText) = remember(lastTime, duration) {
        if (lastTime == 0L) {
            "Never" to "Pending first run"
        } else {
            val now = System.currentTimeMillis()
            val diff = now - lastTime
            val diffMins = diff / (60 * 1000)
            val diffHours = diffMins / 60
            val lastLabel = when {
                diffMins < 1 -> "Just now"
                diffHours < 1 -> "${diffMins}m ago"
                else -> "${diffHours}h ago"
            }
            val limit = duration.toLong() * 60 * 60 * 1000
            val remaining = limit - diff
            val nextLabel = if (remaining <= 0) {
                "Any moment"
            } else {
                val remHours = remaining / (60 * 60 * 1000)
                val remMins = (remaining % (60 * 60 * 1000)) / (60 * 1000)
                if (remHours > 0) "${remHours}h ${remMins}m" else "${remMins}m"
            }
            lastLabel to nextLabel
        }
    }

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
                    text = lastRotatedText,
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
                    text = nextRotationText,
                    style = MaterialTheme.typography.bodySmall.tabular.copy(fontWeight = FontWeight.Medium),
                    color = tokens.textPrimary
                )
            }

            if (!lastError.isNullOrBlank()) {
                WallHairlineDivider()
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Last issue",
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.textSecondary
                    )
                    Text(
                        text = lastError,
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(start = 12.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun RotationPreferencesCard(
    order: String,
    wifiOnly: Boolean,
    chargingOnly: Boolean,
    showNotification: Boolean,
    isFolderMode: Boolean,
    onSelectOrder: (String) -> Unit,
    onToggleWifiOnly: (Boolean) -> Unit,
    onToggleChargingOnly: (Boolean) -> Unit,
    onToggleShowNotification: (Boolean) -> Unit
) {
    val tokens = WallTheme.tokens
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        WallSectionHeading(title = "Rotation options")

        WallHairlineCard(contentPadding = PaddingValues(16.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Playback order",
                        style = MaterialTheme.typography.titleSmall,
                        color = tokens.textPrimary
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("shuffle" to "Shuffle", "sequential" to "In order").forEach { (key, label) ->
                            val selected = order == key
                            Surface(
                                onClick = feedbackClick { onSelectOrder(key) },
                                shape = RoundedCornerShape(WallRadius.control),
                                color = if (selected) tokens.accent else tokens.control,
                                border = BorderStroke(1.dp, if (selected) tokens.accent else tokens.border),
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 40.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                                        ),
                                        color = if (selected) tokens.onAccent else tokens.textPrimary
                                    )
                                }
                            }
                        }
                    }
                }

                WallHairlineDivider()

                RotationSwitchRow(
                    title = "Wi-Fi only",
                    subtitle = if (isFolderMode) {
                        "Local folder runs offline"
                    } else {
                        "Wait for unmetered Wi-Fi before downloading"
                    },
                    checked = wifiOnly && !isFolderMode,
                    enabled = !isFolderMode,
                    onCheckedChange = onToggleWifiOnly
                )

                WallHairlineDivider()

                RotationSwitchRow(
                    title = "While charging",
                    subtitle = "Rotate wallpapers only while plugged in",
                    checked = chargingOnly,
                    enabled = true,
                    onCheckedChange = onToggleChargingOnly
                )

                WallHairlineDivider()

                RotationSwitchRow(
                    title = "Update notifications",
                    subtitle = "Show an alert whenever the wallpaper changes",
                    checked = showNotification,
                    enabled = true,
                    onCheckedChange = onToggleShowNotification
                )
            }
        }
    }
}

@Composable
private fun RotationSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    enabled: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val tokens = WallTheme.tokens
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
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = if (enabled) tokens.textPrimary else tokens.textSecondary
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = tokens.textSecondary
            )
        }
        WallSwitch(
            animateThumb = true,
            checked = checked,
            enabled = enabled,
            onCheckedChange = onCheckedChange
        )
    }
}

@Composable
private fun PhoneMockup(
    wallpaper: ImageBitmap?,
    fallbackModel: Any?,
    selected: Boolean,
    accentColor: Color,
    isLoading: Boolean
) {
    val tokens = WallTheme.tokens
    val context = LocalContext.current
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
            .aspectRatio(0.62f)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            if (wallpaper != null) {
                Image(
                    bitmap = wallpaper,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else if (fallbackModel != null) {
                val req = remember(fallbackModel, context) {
                    ImageRequest.Builder(context)
                        .data(fallbackModel)
                        .size(360, 700)
                        .precision(Precision.INEXACT)
                        .bitmapConfig(Bitmap.Config.RGB_565)
                        .crossfade(140)
                        .build()
                }
                AsyncImage(
                    model = req,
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
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            if (isLoading) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.25f)),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(22.dp),
                        color = accentColor,
                        strokeWidth = 2.dp
                    )
                }
            }
        }
    }
}

private fun decodeScaledWallpaper(fd: FileDescriptor, maxSidePx: Int = 540): ImageBitmap? {
    val bytes = runCatching {
        runCatching { android.system.Os.lseek(fd, 0L, android.system.OsConstants.SEEK_SET) }
        FileInputStream(fd).readBytes()
    }.getOrNull()?.takeIf { it.isNotEmpty() } ?: return null

    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

    var sampleSize = 1
    while (bounds.outWidth / (sampleSize * 2) >= maxSidePx && bounds.outHeight / (sampleSize * 2) >= maxSidePx) {
        sampleSize *= 2
    }
    val decodeOpts = BitmapFactory.Options().apply {
        inSampleSize = sampleSize
        inPreferredConfig = Bitmap.Config.RGB_565
    }
    val decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, decodeOpts) ?: return null
    val maxDim = maxOf(decoded.width, decoded.height)
    if (maxDim <= maxSidePx) {
        return decoded.asImageBitmap()
    }
    val scale = maxSidePx.toFloat() / maxDim.toFloat()
    val targetW = (decoded.width * scale).toInt().coerceAtLeast(1)
    val targetH = (decoded.height * scale).toInt().coerceAtLeast(1)
    val scaled = Bitmap.createScaledBitmap(decoded, targetW, targetH, true)
    if (scaled !== decoded) {
        decoded.recycle()
    }
    return scaled.asImageBitmap()
}

private fun drawableToPreviewImageBitmap(drawable: Drawable?, maxSidePx: Int = 420): ImageBitmap? {
    if (drawable == null) return null
    val intrinsicW = drawable.intrinsicWidth.takeIf { it > 0 } ?: maxSidePx
    val intrinsicH = drawable.intrinsicHeight.takeIf { it > 0 } ?: maxSidePx
    val scale = minOf(1f, maxSidePx.toFloat() / maxOf(intrinsicW, intrinsicH).toFloat())
    val targetW = (intrinsicW * scale).toInt().coerceAtLeast(1)
    val targetH = (intrinsicH * scale).toInt().coerceAtLeast(1)
    val result = drawable.toBitmap(width = targetW, height = targetH, config = Bitmap.Config.RGB_565)
    return result.asImageBitmap()
}

@Composable
private fun SourceCard(
    title: String,
    description: String,
    selected: Boolean,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val tokens = WallTheme.tokens
    val cardBg = if (selected) tokens.accent.copy(alpha = 0.12f) else tokens.card
    val cardBorder = if (selected) tokens.accent else tokens.border

    Surface(
        onClick = feedbackClick(onClick),
        shape = RoundedCornerShape(WallRadius.card),
        color = cardBg,
        border = BorderStroke(1.dp, cardBorder),
        shadowElevation = 0.dp,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.Start
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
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
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun CompactSourceRowCard(
    title: String,
    description: String,
    selected: Boolean,
    icon: ImageVector,
    onClick: () -> Unit
) {
    val tokens = WallTheme.tokens
    val cardBg = if (selected) tokens.accent.copy(alpha = 0.12f) else tokens.card
    val cardBorder = if (selected) tokens.accent else tokens.border

    Surface(
        onClick = feedbackClick(onClick),
        shape = RoundedCornerShape(WallRadius.card),
        color = cardBg,
        border = BorderStroke(1.dp, cardBorder),
        shadowElevation = 0.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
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

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium),
                    color = if (selected) tokens.accent else tokens.textPrimary,
                    maxLines = 1
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
