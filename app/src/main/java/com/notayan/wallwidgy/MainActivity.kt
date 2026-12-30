package com.notayan.wallwidgy

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import kotlinx.coroutines.delay
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.notayan.wallwidgy.auth.AuthState
import com.notayan.wallwidgy.diagnostics.CrashLogEntry
import com.notayan.wallwidgy.diagnostics.CrashReporter
import com.notayan.wallwidgy.repository.FavoritesRepository
import com.notayan.wallwidgy.ui.components.LocalWallFeedback
import com.notayan.wallwidgy.ui.components.backdrop.backdrops.LayerBackdrop
import com.notayan.wallwidgy.ui.components.backdrop.backdrops.layerBackdrop
import com.notayan.wallwidgy.ui.components.frostedBackdrop
import com.notayan.wallwidgy.ui.components.rememberGlassBackdrop
import com.notayan.wallwidgy.ui.components.CommunitySearchModal
import com.notayan.wallwidgy.ui.components.CrashRecoveryDialog
import com.notayan.wallwidgy.ui.components.InteractiveSearchModal
import com.notayan.wallwidgy.ui.components.LogViewerDialog
import com.notayan.wallwidgy.ui.components.OpeningMotionOverlay
import com.notayan.wallwidgy.ui.icons.WallIcons
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.notayan.wallwidgy.ui.components.WallEase
import com.notayan.wallwidgy.ui.components.WallMotion
import com.notayan.wallwidgy.ui.components.WallRadius
import com.notayan.wallwidgy.ui.components.rememberWallLayout
import com.notayan.wallwidgy.ui.screens.AboutScreen
import com.notayan.wallwidgy.ui.screens.AdminModerationScreen
import com.notayan.wallwidgy.ui.screens.AutoWallpaperScreen
import com.notayan.wallwidgy.ui.screens.CommunityScreen
import com.notayan.wallwidgy.ui.screens.CommunityWallpaperDetailScreen
import com.notayan.wallwidgy.ui.screens.FavoritesScreen
import com.notayan.wallwidgy.ui.screens.HomeScreen
import com.notayan.wallwidgy.ui.screens.MatchesScreen
import com.notayan.wallwidgy.ui.screens.ProfileScreen
import com.notayan.wallwidgy.ui.screens.UpdateAvailableScreen
import com.notayan.wallwidgy.ui.screens.WallpaperDetailScreen
import com.notayan.wallwidgy.ui.theme.WallTheme
import com.notayan.wallwidgy.ui.theme.WallwidgyTheme
import com.notayan.wallwidgy.ui.viewmodel.UiState
import com.notayan.wallwidgy.ui.viewmodel.UpdateState
import com.notayan.wallwidgy.ui.viewmodel.WallpaperViewModel
import com.notayan.wallwidgy.ui.viewmodel.WallpaperViewModelFactory

private enum class WallDestination(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    Home("home", "Home", WallIcons.HomeFilled, WallIcons.HomeOutlined),
    Favorites("favorites", "Favorites", WallIcons.HeartFilled, WallIcons.HeartOutlined),
    Community("community", "Community", WallIcons.Users, WallIcons.Users),
    Rotate("rotate", "Rotate", WallIcons.RotateFilled, WallIcons.RotateOutlined)
}

class MainActivity : ComponentActivity() {
    private var currentIntentState by mutableStateOf<Intent?>(null)

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        currentIntentState = intent
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        currentIntentState = intent

        val favoritesRepository = FavoritesRepository(this)
        val factory = WallpaperViewModelFactory(favoritesRepository)

        setContent {
            val monetEnabled by favoritesRepository.monetEnabled.collectAsState(initial = true)
            val customAccentColor by favoritesRepository.customAccentColor.collectAsState(initial = 0xFF4C663B.toInt())
            val frostedGlassEnabled by favoritesRepository.frostedGlassEnabled.collectAsState(initial = false)
            val useSystemFont by favoritesRepository.useSystemFont.collectAsState(initial = true)

            WallwidgyTheme(
                monetEnabled = monetEnabled,
                customAccentColor = customAccentColor,
                glassEnabled = frostedGlassEnabled,
                useSystemFont = useSystemFont
            ) {
                val viewModel: WallpaperViewModel = viewModel(factory = factory)
                val tokens = WallTheme.tokens
                val layout = rememberWallLayout()

                var homeMounted by rememberSaveable { mutableStateOf(false) }
                var introCompleted by rememberSaveable { mutableStateOf(false) }
                var pendingOpenProfile by rememberSaveable { mutableStateOf(false) }
                var pendingOpenPhotoMatch by rememberSaveable { mutableStateOf(false) }
                var lastHandledAuthUri by rememberSaveable { mutableStateOf<String?>(null) }
                var lastHandledShareUri by rememberSaveable { mutableStateOf<String?>(null) }

                val latestIntent = currentIntentState ?: intent
                val callbackDataUri = latestIntent?.data
                val isAuthCallback = viewModel.isCallbackUri(callbackDataUri)
                val sharedImageUri = remember(latestIntent) { extractSharedImageUri(latestIntent) }
                val navigateToDest = latestIntent?.getStringExtra("navigate_to")
                val navigateToAbout = navigateToDest == "about"
                val navigateToUpdate = BuildConfig.ENABLE_SELF_UPDATER && navigateToDest == "update_available"
                LaunchedEffect(navigateToAbout, navigateToUpdate) {
                    if (navigateToAbout || navigateToUpdate) {
                        homeMounted = true
                        introCompleted = true
                    }
                    if (navigateToUpdate) {
                        viewModel.openUpdateScreen()
                    }
                }

                LaunchedEffect(callbackDataUri, isAuthCallback) {
                    if (isAuthCallback && callbackDataUri != null) {
                        val raw = callbackDataUri.toString()
                        if (raw != lastHandledAuthUri) {
                            lastHandledAuthUri = raw
                            homeMounted = true
                            introCompleted = true
                            latestIntent.data = null
                            viewModel.handleAuthCallback(callbackDataUri) {
                                pendingOpenProfile = true
                            }
                        }
                    }
                }

                val context = LocalContext.current
                LaunchedEffect(sharedImageUri) {
                    val uri = sharedImageUri ?: return@LaunchedEffect
                    val raw = uri.toString()
                    if (raw == lastHandledShareUri) return@LaunchedEffect
                    lastHandledShareUri = raw
                    homeMounted = true
                    introCompleted = true
                    latestIntent?.removeExtra(Intent.EXTRA_STREAM)
                    latestIntent?.clipData = null
                    val cached = com.notayan.wallwidgy.wallpaper.WallpaperMatcher
                        .cacheImageUriForMatching(context, uri)
                    if (cached != null) {
                        viewModel.setMatchSourcePhoto(cached)
                        pendingOpenPhotoMatch = true
                    } else {
                        Toast.makeText(context, "Couldn't open shared image", Toast.LENGTH_SHORT).show()
                    }
                }

                val authNotice by viewModel.authNotice.collectAsState()
                LaunchedEffect(authNotice) {
                    val notice = authNotice
                    if (!notice.isNullOrBlank()) {
                        Toast.makeText(context, notice, Toast.LENGTH_SHORT).show()
                        viewModel.clearAuthNotice()
                    }
                }

                DisposableEffect(viewModel) {
                    val observer = LifecycleEventObserver { _, event ->
                        if (event == Lifecycle.Event.ON_RESUME) {
                            val activeUri = (currentIntentState ?: this@MainActivity.intent)?.data
                            if (!viewModel.isCallbackUri(activeUri)) {
                                viewModel.onActivityResumedAfterBrowser()
                            }
                        }
                    }
                    lifecycle.addObserver(observer)
                    onDispose { lifecycle.removeObserver(observer) }
                }

                LaunchedEffect(introCompleted) {
                    if (introCompleted && BuildConfig.ENABLE_SELF_UPDATER) {
                        viewModel.checkForUpdates(context, showNotification = true)
                    }
                }

                val showUpdatePromptSheet by viewModel.showUpdatePromptSheet.collectAsState()
                var unseenCrash by remember { mutableStateOf<CrashLogEntry?>(null) }
                var viewingCrashLog by remember { mutableStateOf<CrashLogEntry?>(null) }
                LaunchedEffect(Unit) {
                    unseenCrash = withContext(Dispatchers.IO) {
                        CrashReporter.consumeUnseenCrash(context)
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(tokens.bg)
                ) {
                    if (homeMounted) {
                        val navController = rememberNavController()
                        val navBackStackEntry by navController.currentBackStackEntryAsState()
                        val currentRoute = navBackStackEntry?.destination?.route
                        val isHomeRoute = currentRoute == WallDestination.Home.route || currentRoute == null
                        val isCommunityRoute = currentRoute == COMMUNITY_ROUTE
                        val isDetailRoute = isDetailNavRoute(currentRoute)
                        val isNonHomeTopLevelRoute = currentRoute != null &&
                            currentRoute != WallDestination.Home.route &&
                            !isDetailNavRoute(currentRoute)
                        val authState by viewModel.authState.collectAsState()
                        val isCommunitySignedIn = authState is AuthState.SignedIn
                        var homeReselectSignal by rememberSaveable { mutableIntStateOf(0) }
                        var favoritesReselectSignal by rememberSaveable { mutableIntStateOf(0) }
                        var isSearchExpanded by rememberSaveable { mutableStateOf(false) }
                        var isCommunitySearchExpanded by rememberSaveable { mutableStateOf(false) }

                        LaunchedEffect(isNonHomeTopLevelRoute, isCommunityRoute) {
                            if (isNonHomeTopLevelRoute && isSearchExpanded) {
                                isSearchExpanded = false
                            }
                            if (!isCommunityRoute && isCommunitySearchExpanded) {
                                isCommunitySearchExpanded = false
                            }
                        }

                        LaunchedEffect(pendingOpenProfile) {
                            if (pendingOpenProfile) {
                                pendingOpenProfile = false
                                navController.navigate(PROFILE_ROUTE) {
                                    launchSingleTop = true
                                }
                            }
                        }

                        LaunchedEffect(pendingOpenPhotoMatch) {
                            if (pendingOpenPhotoMatch) {
                                pendingOpenPhotoMatch = false
                                isSearchExpanded = false
                                navController.navigate("matches/photo") {
                                    launchSingleTop = true
                                }
                            }
                        }

                        LaunchedEffect(latestIntent) {
                            val navigateTo = latestIntent?.getStringExtra("navigate_to")
                            if (navigateTo == "about") {
                                navController.navigate(ABOUT_ROUTE) {
                                    launchSingleTop = true
                                }
                            }
                        }

                        val navigateTopLevel: (String) -> Unit = remember(navController, currentRoute) {
                            { route ->
                                val isAlreadySelected = when (route) {
                                    WallDestination.Home.route -> currentRoute == route || currentRoute == null
                                    else -> currentRoute == route
                                }
                                if (isAlreadySelected) {
                                    when (route) {
                                        WallDestination.Home.route -> homeReselectSignal++
                                        WallDestination.Favorites.route -> favoritesReselectSignal++
                                    }
                                } else {
                                    navController.navigate(route) {
                                        popUpTo(navController.graph.startDestinationId) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                }
                            }
                        }

                        val openProfile: () -> Unit = remember(navController) {
                            {
                                navController.navigate(PROFILE_ROUTE) {
                                    launchSingleTop = true
                                }
                            }
                        }

                        val openCommunity: () -> Unit = remember(navController) {
                            {
                                navController.navigate(COMMUNITY_ROUTE) {
                                    launchSingleTop = true
                                }
                            }
                        }

                        val openAdminModeration: () -> Unit = remember(navController) {
                            {
                                navController.navigate(ADMIN_MODERATION_ROUTE) {
                                    launchSingleTop = true
                                }
                            }
                        }

                        val openSettings: () -> Unit = remember(navController) {
                            {
                                navController.navigate(ABOUT_ROUTE) {
                                    launchSingleTop = true
                                }
                            }
                        }

                        val openDetailWithSource: (com.notayan.wallwidgy.data.Wallpaper, Boolean) -> Unit = remember(navController, viewModel) {
                            { wallpaper, fromFavs ->
                                viewModel.clearCommunityDetail()
                                navController.popBackStack(COMMUNITY_DETAIL_ROUTE, inclusive = true)
                                val encodedFileName = Uri.encode(wallpaper.fileName)
                                val suffix = if (fromFavs) "?fromFavorites=true" else ""
                                navController.navigate("detail/$encodedFileName$suffix") {
                                    launchSingleTop = true
                                }
                            }
                        }
                        val openDetail: (com.notayan.wallwidgy.data.Wallpaper) -> Unit = remember(openDetailWithSource) {
                            { wallpaper -> openDetailWithSource(wallpaper, false) }
                        }
                        val openFavoriteDetail: (com.notayan.wallwidgy.data.Wallpaper) -> Unit = remember(openDetailWithSource) {
                            { wallpaper -> openDetailWithSource(wallpaper, true) }
                        }

                        val homeBackdrop = rememberGlassBackdrop(frostedGlassEnabled && isHomeRoute)
                        val routeBackdrop = rememberGlassBackdrop(frostedGlassEnabled && !isHomeRoute && !isDetailRoute)
                        val glassBackdrop = if (isHomeRoute) homeBackdrop else routeBackdrop

                        val updateState by viewModel.updateState.collectAsState()
                        val hasUpdateAvailable = updateState is UpdateState.UpdateAvailable
                        val settingsHintSeen by viewModel.settingsHintSeen.collectAsState()
                        val homeUiState by viewModel.uiState.collectAsState()
                        var showSettingsHintAfterDelay by remember { mutableStateOf(false) }

                        LaunchedEffect(introCompleted, settingsHintSeen, homeUiState) {
                            if (introCompleted && !settingsHintSeen && homeUiState is UiState.Success) {
                                delay(450)
                                showSettingsHintAfterDelay = true
                            } else {
                                showSettingsHintAfterDelay = false
                            }
                        }

                        Box(modifier = Modifier.fillMaxSize()) {
                            Scaffold(
                                modifier = Modifier.fillMaxSize(),
                                containerColor = Color.Transparent,
                                contentWindowInsets = WindowInsets(0, 0, 0, 0)
                            ) { innerPadding ->
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(innerPadding)
                                ) {
                                    val routeModifier = Modifier.fillMaxSize()
                                    NavHost(
                                        navController = navController,
                                        startDestination = WallDestination.Home.route,
                                        modifier = routeBackdrop?.let { routeModifier.layerBackdrop(it) } ?: routeModifier,
                                        enterTransition = {
                                            wallEnterTransition(
                                                fromRoute = initialState.destination.route,
                                                toRoute = targetState.destination.route,
                                                isPop = false,
                                                isWide = layout.isWide
                                            )
                                        },
                                        exitTransition = {
                                            wallExitTransition(
                                                fromRoute = initialState.destination.route,
                                                toRoute = targetState.destination.route,
                                                isPop = false,
                                                isWide = layout.isWide
                                            )
                                        },
                                        popEnterTransition = {
                                            wallEnterTransition(
                                                fromRoute = initialState.destination.route,
                                                toRoute = targetState.destination.route,
                                                isPop = true,
                                                isWide = layout.isWide
                                            )
                                        },
                                        popExitTransition = {
                                            wallExitTransition(
                                                fromRoute = initialState.destination.route,
                                                toRoute = targetState.destination.route,
                                                isPop = true,
                                                isWide = layout.isWide
                                            )
                                        }
                                    ) {
                                        composable(WallDestination.Home.route) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .background(tokens.bg)
                                            ) {
                                                HomeScreen(
                                                    backdrop = homeBackdrop,
                                                    viewModel = viewModel,
                                                    reselectSignal = homeReselectSignal,
                                                    isSearchExpanded = isSearchExpanded,
                                                    hasUpdateAvailable = hasUpdateAvailable,
                                                    onToggleSearch = { isSearchExpanded = !isSearchExpanded },
                                                    onOpenSettings = openSettings,
                                                    onOpenProfile = openProfile,
                                                    onWallpaperClick = openDetail,
                                                    onReturnToWallpaper = { fileName, fromFavorites ->
                                                        val encodedFileName = Uri.encode(fileName)
                                                        navController.navigate("detail/$encodedFileName?fromFavorites=$fromFavorites")
                                                    }
                                                )
                                            }
                                        }
                                        composable(WallDestination.Favorites.route) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .background(tokens.bg)
                                            ) {
                                                FavoritesScreen(
                                                    viewModel = viewModel,
                                                    reselectSignal = favoritesReselectSignal,
                                                    onBrowseWallpapers = { navigateTopLevel(WallDestination.Home.route) },
                                                    onOpenProfile = openProfile,
                                                    onWallpaperClick = openFavoriteDetail
                                                )
                                            }
                                        }
                                        composable(WallDestination.Rotate.route) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .background(tokens.bg)
                                            ) {
                                                AutoWallpaperScreen(
                                                    viewModel = viewModel,
                                                    hasUpdateAvailable = hasUpdateAvailable,
                                                    onOpenSettings = openSettings
                                                )
                                            }
                                        }
                                        composable(ABOUT_ROUTE) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .background(tokens.bg)
                                            ) {
                                                AboutScreen(
                                                    viewModel = viewModel,
                                                    onBack = { navController.popBackStack() }
                                                )
                                            }
                                        }
                                        composable(PROFILE_ROUTE) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .background(tokens.bg)
                                            ) {
                                                ProfileScreen(
                                                    viewModel = viewModel,
                                                    onBack = { navController.popBackStack() },
                                                    onOpenCommunity = openCommunity,
                                                    onOpenAdminModeration = openAdminModeration,
                                                    onWallpaperClick = openDetail
                                                )
                                            }
                                        }
                                        composable(COMMUNITY_ROUTE) {
                                            val fromProfile = navController.previousBackStackEntry?.destination?.route == PROFILE_ROUTE
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .background(tokens.bg)
                                            ) {
                                                CommunityScreen(
                                                    viewModel = viewModel,
                                                    onBack = if (fromProfile) {
                                                        { navController.popBackStack() }
                                                    } else null,
                                                    onOpenDetail = {
                                                        navController.navigate(COMMUNITY_DETAIL_ROUTE)
                                                    }
                                                )
                                            }
                                        }
                                        composable(COMMUNITY_DETAIL_ROUTE) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .background(Color.Black)
                                            ) {
                                                CommunityWallpaperDetailScreen(
                                                    viewModel = viewModel,
                                                    onBack = {
                                                        navController.popBackStack(COMMUNITY_DETAIL_ROUTE, inclusive = true)
                                                    }
                                                )
                                            }
                                        }
                                        composable(ADMIN_MODERATION_ROUTE) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .background(tokens.bg)
                                            ) {
                                                AdminModerationScreen(
                                                    viewModel = viewModel,
                                                    onBack = { navController.popBackStack() },
                                                    onOpenDetail = {
                                                        navController.navigate(COMMUNITY_DETAIL_ROUTE)
                                                    }
                                                )
                                            }
                                        }
                                        composable(
                                            route = MATCHES_ROUTE,
                                            arguments = listOf(
                                                navArgument("screen") {
                                                    type = NavType.StringType
                                                    defaultValue = "home"
                                                }
                                            )
                                        ) { backStackEntry ->
                                            val targetScreen = backStackEntry.arguments?.getString("screen") ?: "home"
                                            MatchesScreen(
                                                initialScreen = targetScreen,
                                                viewModel = viewModel,
                                                onBack = { navController.popBackStack() },
                                                onWallpaperClick = openDetail
                                            )
                                        }
                                        composable(
                                            route = "detail/{fileName}?fromFavorites={fromFavorites}",
                                            arguments = listOf(
                                                navArgument("fileName") { type = NavType.StringType },
                                                navArgument("fromFavorites") {
                                                    type = NavType.BoolType
                                                    defaultValue = false
                                                }
                                            )
                                        ) { backStackEntry ->
                                            val rawFileName = backStackEntry.arguments?.getString("fileName")
                                            val fromFavorites = backStackEntry.arguments?.getBoolean("fromFavorites") ?: false
                                            val decodedFileName = remember(rawFileName) {
                                                rawFileName?.let { Uri.decode(it) }
                                            }
                                            val uiState by viewModel.uiState.collectAsState()
                                            val allWallpapers by viewModel.allWallpapers.collectAsState()
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .background(tokens.bg)
                                            ) {
                                                val lookupList = allWallpapers.ifEmpty {
                                                    (uiState as? UiState.Success)?.wallpapers ?: emptyList()
                                                }
                                                if (lookupList.isNotEmpty() && decodedFileName != null) {
                                                    val wallpaper = lookupList.find {
                                                        it.fileName == decodedFileName || it.fileName == rawFileName
                                                    }
                                                    if (wallpaper != null) {
                                                        key(wallpaper.fileName, fromFavorites) {
                                                            WallpaperDetailScreen(
                                                                wallpaper = wallpaper,
                                                                viewModel = viewModel,
                                                                fromFavorites = fromFavorites,
                                                                onBack = { navController.popBackStack() },
                                                                onNavigateToWallpaper = { similar ->
                                                                    val encodedFileName = Uri.encode(similar.fileName)
                                                                    navController.navigate("detail/$encodedFileName")
                                                                }
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    InteractiveSearchModal(
                                        backdrop = glassBackdrop,
                                        visible = isSearchExpanded && isHomeRoute && !isDetailRoute,
                                        viewModel = viewModel,
                                        onDismiss = { isSearchExpanded = false },
                                        onSelectWallpaper = openDetail,
                                        onMatchScreen = { screen ->
                                            isSearchExpanded = false
                                            navController.navigate("matches/$screen") {
                                                launchSingleTop = true
                                            }
                                        }
                                    )

                                    CommunitySearchModal(
                                        backdrop = glassBackdrop,
                                        visible = isCommunitySearchExpanded && isCommunityRoute && !isDetailRoute && isCommunitySignedIn,
                                        viewModel = viewModel,
                                        onDismiss = { isCommunitySearchExpanded = false },
                                        onSelectSubmission = { item, list ->
                                            isCommunitySearchExpanded = false
                                            viewModel.openCommunityDetail(list, item.id)
                                            navController.navigate(COMMUNITY_DETAIL_ROUTE)
                                        }
                                    )

                                    val showSearchFab = isHomeRoute || (isCommunityRoute && isCommunitySignedIn)

                                    // Unified floating translucent pill navigation dock + contextual search FAB (phone & tablet)
                                    androidx.compose.animation.AnimatedVisibility(
                                        visible = !isDetailRoute && !isSearchExpanded && !isCommunitySearchExpanded,
                                        enter = fadeIn(tween(190, easing = WallEase)) +
                                            slideInVertically(WallMotion.SheetSpring) { it },
                                        exit = fadeOut(tween(140, easing = WallMotion.ExitEase)) +
                                            slideOutVertically(tween(180, easing = WallMotion.ExitEase)) { it },
                                        modifier = Modifier.align(Alignment.BottomCenter)
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .navigationBarsPadding()
                                                .padding(
                                                    horizontal = 14.dp,
                                                    vertical = if (layout.isWide) 16.dp else 10.dp
                                                ),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.Center
                                        ) {
                                            FloatingBottomPillNav(
                                                frostedGlass = frostedGlassEnabled,
                                                backdrop = glassBackdrop,
                                                currentRoute = currentRoute,
                                                onDestinationClick = { dest -> navigateTopLevel(dest.route) },
                                                modifier = Modifier.weight(1f, fill = false)
                                            )
                                            androidx.compose.animation.AnimatedVisibility(
                                                visible = showSearchFab,
                                                enter = fadeIn(tween(200, easing = WallEase)) +
                                                    scaleIn(WallMotion.PopSpring, initialScale = 0.72f) +
                                                    expandHorizontally(
                                                        animationSpec = spring(dampingRatio = 0.78f, stiffness = 360f),
                                                        expandFrom = Alignment.Start
                                                    ),
                                                exit = fadeOut(tween(140, easing = WallMotion.ExitEase)) +
                                                    scaleOut(tween(150, easing = WallMotion.ExitEase), targetScale = 0.72f) +
                                                    shrinkHorizontally(
                                                        animationSpec = tween(180, easing = WallMotion.ExitEase),
                                                        shrinkTowards = Alignment.Start
                                                    )
                                            ) {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Spacer(Modifier.width(10.dp))
                                                    FloatingBottomSearchButton(
                                                        frostedGlass = frostedGlassEnabled,
                                                        backdrop = glassBackdrop,
                                                        onClick = {
                                                            if (isCommunityRoute) {
                                                                isCommunitySearchExpanded = true
                                                            } else {
                                                                isSearchExpanded = true
                                                            }
                                                        }
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    val showSettingsHint =
                                        showSettingsHintAfterDelay &&
                                            !isDetailRoute &&
                                            (currentRoute == WallDestination.Home.route || currentRoute == null)
                                    androidx.compose.animation.AnimatedVisibility(
                                        visible = showSettingsHint,
                                        enter = fadeIn(tween(200, easing = WallEase)) +
                                            slideInVertically(WallMotion.SheetSpring) { it / 2 },
                                        exit = fadeOut(tween(140, easing = WallMotion.ExitEase)) +
                                            slideOutVertically(tween(180, easing = WallMotion.ExitEase)) { it / 2 },
                                        modifier = Modifier
                                            .align(Alignment.BottomCenter)
                                            .navigationBarsPadding()
                                            .padding(horizontal = 16.dp)
                                            .padding(bottom = if (layout.isWide) 88.dp else 82.dp)
                                    ) {
                                        SettingsDiscoveryHintBanner(
                                            onOpenSettings = {
                                                viewModel.dismissSettingsHint()
                                                openSettings()
                                            },
                                            onDismiss = viewModel::dismissSettingsHint
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (!introCompleted) {
                        OpeningMotionOverlay(
                            backgroundColor = tokens.bg,
                            wordmarkColor = tokens.textPrimary,
                            accentColor = tokens.accent,
                            onPrepareHome = { homeMounted = true },
                            onFinished = {
                                homeMounted = true
                                introCompleted = true
                            }
                        )
                    }

                    if (BuildConfig.ENABLE_SELF_UPDATER) {
                        androidx.compose.animation.AnimatedVisibility(
                            visible = showUpdatePromptSheet,
                            enter = fadeIn(tween(200, easing = WallEase)) +
                                slideInVertically(WallMotion.SheetSpring) { it / 6 },
                            exit = fadeOut(tween(160, easing = WallMotion.ExitEase)) +
                                slideOutVertically(tween(200, easing = WallMotion.ExitEase)) { it / 6 }
                        ) {
                            UpdateAvailableScreen(
                                viewModel = viewModel,
                                onDismiss = { viewModel.dismissUpdatePrompt() }
                            )
                        }
                    }

                    val activeCrash = unseenCrash
                    if (introCompleted && activeCrash != null) {
                        CrashRecoveryDialog(
                            crashEntry = activeCrash,
                            onViewLog = {
                                viewingCrashLog = activeCrash
                                unseenCrash = null
                            },
                            onShare = {
                                val shared = CrashReporter.shareDiagnosticText(
                                    context = context,
                                    fileName = activeCrash.fileName,
                                    title = "Wallwidgy Crash Report",
                                    content = activeCrash.content
                                )
                                if (!shared) {
                                    Toast.makeText(context, "Could not share crash log", Toast.LENGTH_SHORT).show()
                                }
                                unseenCrash = null
                            },
                            onDismiss = { unseenCrash = null }
                        )
                    }

                    val inspectedCrash = viewingCrashLog
                    if (inspectedCrash != null) {
                        LogViewerDialog(
                            title = "Crash report",
                            subtitle = inspectedCrash.fileName,
                            logText = inspectedCrash.content,
                            fileName = inspectedCrash.fileName,
                            onDismiss = { viewingCrashLog = null }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsDiscoveryHintBanner(
    onOpenSettings: () -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = WallTheme.tokens
    Surface(
        shape = RoundedCornerShape(WallRadius.card),
        color = tokens.card.copy(alpha = 0.96f),
        border = BorderStroke(1.dp, tokens.borderStrong),
        shadowElevation = 0.dp,
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 460.dp)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(WallRadius.control),
                color = tokens.control,
                border = BorderStroke(1.dp, tokens.border),
                modifier = Modifier.size(36.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Outlined.Info,
                        contentDescription = null,
                        tint = tokens.textSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "Customize Home and previews",
                    style = MaterialTheme.typography.labelLarge,
                    color = tokens.textPrimary
                )
                Text(
                    text = "Toggle the hero banner or auto HD downloads in Settings",
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.textSecondary
                )
            }
            Surface(
                onClick = onOpenSettings,
                shape = RoundedCornerShape(WallRadius.control),
                color = tokens.highContrastCta
            ) {
                Text(
                    text = "Settings",
                    style = MaterialTheme.typography.labelMedium,
                    color = tokens.onHighContrastCta,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }
            IconButton(
                onClick = onDismiss,
                modifier = Modifier.size(32.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Close,
                    contentDescription = "Dismiss hint",
                    tint = tokens.textSecondary,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

private fun navigationSurfaceColor(
    card: Color,
    frostedGlass: Boolean,
    backdrop: LayerBackdrop?
): Color = when {
    backdrop != null -> Color.Transparent
    frostedGlass -> card.copy(alpha = 0.92f)
    else -> card.copy(alpha = 0.94f)
}

@Composable
private fun navigationSurfaceBorder(frostedGlass: Boolean): BorderStroke {
    val border = WallTheme.tokens.borderStrong
    return if (frostedGlass) {
        BorderStroke(
            1.dp,
            Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.60f), border))
        )
    } else {
        BorderStroke(1.dp, border)
    }
}

@Composable
private fun FloatingBottomSearchButton(
    frostedGlass: Boolean,
    backdrop: LayerBackdrop?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val feedback = LocalWallFeedback.current
    val tokens = WallTheme.tokens
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.90f else 1f,
        animationSpec = WallMotion.PressSpring,
        label = "search_fab_press"
    )
    Surface(
        onClick = {
            feedback?.tap()
            onClick()
        },
        interactionSource = interactionSource,
        modifier = modifier
            .size(50.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .frostedBackdrop(backdrop, CircleShape, tokens.card),
        shape = CircleShape,
        color = navigationSurfaceColor(tokens.card, tokens.frostedGlass, backdrop),
        border = if (backdrop == null) navigationSurfaceBorder(frostedGlass) else null,
        shadowElevation = 0.dp
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = WallIcons.Search,
                contentDescription = "Search wallpapers",
                tint = if (tokens.frostedGlass) tokens.accent else tokens.textPrimary,
                modifier = Modifier.size(21.dp)
            )
        }
    }
}

@Composable
private fun FloatingBottomPillNav(
    frostedGlass: Boolean,
    backdrop: LayerBackdrop?,
    currentRoute: String?,
    onDestinationClick: (WallDestination) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = WallTheme.tokens
    val destinations = WallDestination.entries
    val selectedIndex = destinations.indexOfFirst { dest ->
        if (dest == WallDestination.Home) {
            currentRoute == dest.route || currentRoute == null
        } else {
            currentRoute == dest.route
        }
    }.coerceAtLeast(0)

    val expandStates = destinations.indices.map { index ->
        animateFloatAsState(
            targetValue = if (index == selectedIndex) 1f else 0f,
            animationSpec = WallMotion.NavSpring,
            label = "navTabExpand_$index"
        )
    }
    val indicatorProgressState = animateFloatAsState(
        targetValue = selectedIndex.toFloat(),
        animationSpec = WallMotion.NavSpring,
        label = "navIndicatorSlide"
    )

    val shape = RoundedCornerShape(WallRadius.pill)
    Surface(
        modifier = modifier
            .widthIn(min = 264.dp, max = 312.dp)
            .fillMaxWidth()
            .height(56.dp)
            .frostedBackdrop(backdrop, shape, tokens.card),
        shape = shape,
        color = navigationSurfaceColor(tokens.card, tokens.frostedGlass, backdrop),
        border = if (backdrop == null) navigationSurfaceBorder(frostedGlass) else null,
        shadowElevation = 0.dp
    ) {
        Layout(
            modifier = Modifier
                .fillMaxSize()
                .padding(5.dp),
            content = {
                // Child 0: single gliding colored active indicator capsule
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(WallRadius.pill))
                        .background(if (tokens.frostedGlass) tokens.accent else tokens.accent.copy(alpha = 0.22f))
                        .border(
                            width = 1.dp,
                            color = if (tokens.frostedGlass) tokens.accent else tokens.accent.copy(alpha = 0.42f),
                            shape = RoundedCornerShape(WallRadius.pill)
                        )
                )
                // Children 1..count: zero-recomposition animated tab slots
                destinations.forEachIndexed { index, dest ->
                    AnimatedNavTabItem(
                        dest = dest,
                        selected = index == selectedIndex,
                        expandState = expandStates[index],
                        accentColor = if (tokens.frostedGlass) tokens.onAccent else tokens.accent,
                        inactiveColor = tokens.textSecondary,
                        onClick = { onDestinationClick(dest) }
                    )
                }
            }
        ) { measurables, constraints ->
            val count = destinations.size
            val gapPx = 4.dp.roundToPx()
            val usableWidth = (constraints.maxWidth - gapPx * (count - 1)).coerceAtLeast(count)
            val heightPx = constraints.maxHeight

            val weights = FloatArray(count) { i ->
                1f + 1.45f * expandStates[i].value.coerceIn(0f, 1f)
            }
            val weightSum = weights.sum().coerceAtLeast(1f)

            val tabWidths = IntArray(count)
            val tabOffsets = IntArray(count)
            var used = 0
            for (i in 0 until count) {
                tabOffsets[i] = used + gapPx * i
                val w = if (i == count - 1) {
                    (usableWidth - used).coerceAtLeast(1)
                } else {
                    (usableWidth * (weights[i] / weightSum)).roundToInt().coerceAtLeast(1)
                }
                tabWidths[i] = w
                used += w
            }

            val p = indicatorProgressState.value.coerceIn(0f, (count - 1).toFloat())
            val lo = p.toInt().coerceIn(0, count - 1)
            val hi = (lo + 1).coerceIn(0, count - 1)
            val t = p - lo
            val indX = (tabOffsets[lo] + (tabOffsets[hi] - tabOffsets[lo]) * t).roundToInt()
            val indW = (tabWidths[lo] + (tabWidths[hi] - tabWidths[lo]) * t).roundToInt().coerceAtLeast(1)

            val indicatorPlaceable = measurables[0].measure(Constraints.fixed(indW, heightPx))
            val tabPlaceables = (0 until count).map { i ->
                measurables[i + 1].measure(Constraints.fixed(tabWidths[i], heightPx))
            }

            layout(constraints.maxWidth, heightPx) {
                indicatorPlaceable.placeRelative(indX, 0)
                for (i in 0 until count) {
                    tabPlaceables[i].placeRelative(tabOffsets[i], 0)
                }
            }
        }
    }
}

@Composable
private fun AnimatedNavTabItem(
    dest: WallDestination,
    selected: Boolean,
    expandState: State<Float>,
    accentColor: Color,
    inactiveColor: Color,
    onClick: () -> Unit
) {
    val feedback = LocalWallFeedback.current
    val iconTint by animateColorAsState(
        targetValue = if (selected) accentColor else inactiveColor,
        animationSpec = WallMotion.ColorSpring,
        label = "navIconTint"
    )
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (pressed) 0.90f else 1f,
        animationSpec = WallMotion.PressSpring,
        label = "navTabPress"
    )

    Layout(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .clip(RoundedCornerShape(WallRadius.pill))
            .clipToBounds()
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = {
                    feedback?.select()
                    onClick()
                }
            ),
        content = {
            Icon(
                imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                contentDescription = dest.label,
                tint = iconTint,
                modifier = Modifier
                    .size(20.dp)
                    .graphicsLayer {
                        val f = expandState.value.coerceIn(0f, 1f)
                        val s = 0.96f + 0.08f * f
                        scaleX = s
                        scaleY = s
                    }
            )
            Text(
                text = dest.label,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 12.sp
                ),
                color = accentColor,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Clip,
                modifier = Modifier.graphicsLayer {
                    val f = expandState.value.coerceIn(0f, 1f)
                    val a = ((f - 0.12f) / 0.88f).coerceIn(0f, 1f)
                    alpha = a
                    val s = 0.88f + 0.12f * a
                    scaleX = s
                    scaleY = s
                }
            )
        }
    ) { measurables, constraints ->
        val gapPx = 6.dp.roundToPx()
        val looseConstraints = Constraints(maxWidth = Int.MAX_VALUE, maxHeight = constraints.maxHeight)
        val iconPlaceable = measurables[0].measure(looseConstraints)
        val labelPlaceable = measurables[1].measure(looseConstraints)

        val f = expandState.value.coerceIn(0f, 1f)
        val contentWidth = iconPlaceable.width + (gapPx + labelPlaceable.width) * f
        val iconX = ((constraints.maxWidth - contentWidth) / 2f).roundToInt()
        val iconY = ((constraints.maxHeight - iconPlaceable.height) / 2f).roundToInt()
        val labelX = iconX + iconPlaceable.width + gapPx
        val labelY = ((constraints.maxHeight - labelPlaceable.height) / 2f).roundToInt()

        layout(constraints.maxWidth, constraints.maxHeight) {
            iconPlaceable.placeRelative(iconX, iconY)
            if (f > 0.01f) {
                labelPlaceable.placeRelative(labelX, labelY)
            }
        }
    }
}

private fun extractSharedImageUri(intent: Intent?): Uri? {
    if (intent?.action != Intent.ACTION_SEND) return null
    val type = intent.type
    if (type != null && !type.startsWith("image/", ignoreCase = true)) return null
    val streamUri = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
        intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
    } else {
        @Suppress("DEPRECATION")
        intent.getParcelableExtra<Uri>(Intent.EXTRA_STREAM)
    }
    return streamUri ?: intent.clipData?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.uri
}

private const val DETAIL_ROUTE_PREFIX = "detail/"
private const val MATCHES_ROUTE_PREFIX = "matches/"
private const val MATCHES_ROUTE = "matches/{screen}"
private const val PROFILE_ROUTE = "profile"
private const val ABOUT_ROUTE = "about"
private const val COMMUNITY_ROUTE = "community"
private const val COMMUNITY_DETAIL_ROUTE = "community_detail"
private const val ADMIN_MODERATION_ROUTE = "admin_moderation"

private fun tabOrdinal(route: String?): Int = when (route) {
    WallDestination.Home.route -> 0
    WallDestination.Favorites.route -> 1
    WallDestination.Community.route -> 2
    WallDestination.Rotate.route -> 3
    ABOUT_ROUTE -> 4
    else -> -1
}

private fun isDetailNavRoute(route: String?): Boolean =
    route?.startsWith(DETAIL_ROUTE_PREFIX) == true ||
        route?.startsWith(MATCHES_ROUTE_PREFIX) == true ||
        route == PROFILE_ROUTE ||
        route == ABOUT_ROUTE ||
        route == COMMUNITY_DETAIL_ROUTE ||
        route == ADMIN_MODERATION_ROUTE

private fun wallEnterTransition(
    fromRoute: String?,
    toRoute: String?,
    isPop: Boolean,
    isWide: Boolean
): EnterTransition {
    val fromDetail = isDetailNavRoute(fromRoute)
    val toDetail = isDetailNavRoute(toRoute)
    if (toDetail && !fromDetail) {
        return fadeIn(tween(240, easing = WallEase)) +
            slideInVertically(WallMotion.SheetSpring) { it / 12 }
    }
    if (!toDetail && fromDetail) {
        return fadeIn(tween(220, easing = WallEase)) +
            slideInVertically(WallMotion.SpatialSpring) { -it / 24 }
    }
    if (toDetail && fromDetail) {
        val dir = if (isPop) -1 else 1
        return fadeIn(tween(220, easing = WallEase)) +
            slideInHorizontally(WallMotion.SpatialSpring) { dir * (it / 7) }
    }
    val fromTab = tabOrdinal(fromRoute)
    val toTab = tabOrdinal(toRoute)
    if (fromTab >= 0 && toTab >= 0 && fromTab != toTab) {
        val dir = if (toTab > fromTab) 1 else -1
        return fadeIn(tween(220, easing = WallEase)) +
            slideInHorizontally(WallMotion.SpatialSpring) { dir * (it / 9) }
    }
    return fadeIn(tween(200, easing = WallEase))
}

private fun wallExitTransition(
    fromRoute: String?,
    toRoute: String?,
    isPop: Boolean,
    isWide: Boolean
): ExitTransition {
    val fromDetail = isDetailNavRoute(fromRoute)
    val toDetail = isDetailNavRoute(toRoute)
    if (toDetail && !fromDetail) {
        return fadeOut(tween(170, easing = WallMotion.ExitEase)) +
            slideOutVertically(tween(200, easing = WallMotion.MoveEase)) { -it / 24 }
    }
    if (!toDetail && fromDetail) {
        return fadeOut(tween(160, easing = WallMotion.ExitEase)) +
            slideOutVertically(tween(210, easing = WallMotion.ExitEase)) { it / 10 }
    }
    if (toDetail && fromDetail) {
        val dir = if (isPop) -1 else 1
        return fadeOut(tween(160, easing = WallMotion.ExitEase)) +
            slideOutHorizontally(tween(200, easing = WallMotion.ExitEase)) { -dir * (it / 7) }
    }
    val fromTab = tabOrdinal(fromRoute)
    val toTab = tabOrdinal(toRoute)
    if (fromTab >= 0 && toTab >= 0 && fromTab != toTab) {
        val dir = if (toTab > fromTab) 1 else -1
        return fadeOut(tween(140, easing = WallMotion.ExitEase)) +
            slideOutHorizontally(tween(180, easing = WallMotion.ExitEase)) { -dir * (it / 9) }
    }
    return fadeOut(tween(150, easing = WallMotion.ExitEase))
}
