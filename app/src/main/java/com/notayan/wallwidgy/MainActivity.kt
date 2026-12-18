package com.notayan.wallwidgy

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import kotlinx.coroutines.delay
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.notayan.wallwidgy.repository.FavoritesRepository
import com.notayan.wallwidgy.ui.icons.Autorenew
import com.notayan.wallwidgy.ui.components.OpeningMotionOverlay
import com.notayan.wallwidgy.ui.components.WallEase
import com.notayan.wallwidgy.ui.components.WallRadius
import com.notayan.wallwidgy.ui.components.rememberWallLayout
import com.notayan.wallwidgy.ui.screens.AboutScreen
import com.notayan.wallwidgy.ui.screens.AutoWallpaperScreen
import com.notayan.wallwidgy.ui.screens.FavoritesScreen
import com.notayan.wallwidgy.ui.screens.HomeScreen
import com.notayan.wallwidgy.ui.screens.UpdateAvailableScreen
import com.notayan.wallwidgy.ui.screens.WallpaperDetailScreen
import com.notayan.wallwidgy.ui.theme.WallTheme
import com.notayan.wallwidgy.ui.theme.WallwidgyTheme
import com.notayan.wallwidgy.ui.viewmodel.UiState
import com.notayan.wallwidgy.ui.viewmodel.UpdateState
import com.notayan.wallwidgy.ui.viewmodel.WallpaperViewModel
import com.notayan.wallwidgy.ui.viewmodel.WallpaperViewModelFactory
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

private enum class WallDestination(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    Home("home", "Home", Icons.Default.Home, Icons.Outlined.Home),
    Favorites("favorites", "Favorites", Icons.Default.Favorite, Icons.Outlined.FavoriteBorder),
    Rotate("rotate", "Rotate", Icons.Default.Autorenew, Icons.Outlined.Autorenew),
    About("about", "About", Icons.Default.Info, Icons.Outlined.Info)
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

            WallwidgyTheme(
                monetEnabled = monetEnabled,
                customAccentColor = customAccentColor
            ) {
                val viewModel: WallpaperViewModel = viewModel(factory = factory)
                val tokens = WallTheme.tokens
                val layout = rememberWallLayout()

                var homeMounted by rememberSaveable { mutableStateOf(false) }
                var introCompleted by rememberSaveable { mutableStateOf(false) }

                val latestIntent = currentIntentState ?: intent
                val navigateToDest = latestIntent?.getStringExtra("navigate_to")
                val navigateToAbout = navigateToDest == "about"
                val navigateToUpdate = navigateToDest == "update_available"
                LaunchedEffect(navigateToAbout, navigateToUpdate) {
                    if (navigateToAbout || navigateToUpdate) {
                        homeMounted = true
                        introCompleted = true
                    }
                    if (navigateToUpdate) {
                        viewModel.openUpdateScreen()
                    }
                }

                val context = LocalContext.current
                LaunchedEffect(introCompleted) {
                    if (introCompleted) {
                        viewModel.checkForUpdates(context, showNotification = true)
                    }
                }

                val showUpdatePromptSheet by viewModel.showUpdatePromptSheet.collectAsState()

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(tokens.bg)
                ) {
                    if (homeMounted) {
                        val navController = rememberNavController()
                        val navBackStackEntry by navController.currentBackStackEntryAsState()
                        val currentRoute = navBackStackEntry?.destination?.route
                        val isDetailRoute = currentRoute == "detail/{fileName}"
                        var homeReselectSignal by rememberSaveable { mutableIntStateOf(0) }
                        var favoritesReselectSignal by rememberSaveable { mutableIntStateOf(0) }

                        LaunchedEffect(latestIntent) {
                            val navigateTo = latestIntent?.getStringExtra("navigate_to")
                            if (navigateTo == "about") {
                                navController.navigate(WallDestination.About.route) {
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

                        val openDetail: (com.notayan.wallwidgy.data.Wallpaper) -> Unit = remember(navController) {
                            { wallpaper ->
                                val encodedFileName = URLEncoder.encode(
                                    wallpaper.fileName,
                                    StandardCharsets.UTF_8.toString()
                                )
                                navController.navigate("detail/$encodedFileName")
                            }
                        }

                        Row(modifier = Modifier.fillMaxSize()) {
                            // Tablet / Foldable / Landscape navigation rail
                            if (layout.isWide && !isDetailRoute) {
                                Surface(
                                    color = tokens.bg,
                                    modifier = Modifier.fillMaxHeight()
                                ) {
                                    Row(modifier = Modifier.fillMaxHeight()) {
                                        NavigationRail(
                                            containerColor = tokens.bg,
                                            contentColor = tokens.textPrimary,
                                            modifier = Modifier
                                                .statusBarsPadding()
                                                .padding(vertical = 12.dp)
                                        ) {
                                            WallDestination.entries.forEach { dest ->
                                                val selected = if (dest == WallDestination.Home) {
                                                    currentRoute == dest.route || currentRoute == null
                                                } else {
                                                    currentRoute == dest.route
                                                }
                                                NavigationRailItem(
                                                    selected = selected,
                                                    onClick = { navigateTopLevel(dest.route) },
                                                    icon = {
                                                        Icon(
                                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                                            contentDescription = dest.label,
                                                            modifier = Modifier.size(20.dp)
                                                        )
                                                    },
                                                    label = {
                                                        Text(
                                                            text = dest.label,
                                                            style = MaterialTheme.typography.labelSmall,
                                                            maxLines = 1,
                                                            softWrap = false,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    },
                                                    alwaysShowLabel = true,
                                                    colors = NavigationRailItemDefaults.colors(
                                                        selectedIconColor = tokens.accent,
                                                        selectedTextColor = tokens.accent,
                                                        unselectedIconColor = tokens.textSecondary,
                                                        unselectedTextColor = tokens.textSecondary,
                                                        indicatorColor = tokens.accent.copy(alpha = 0.14f)
                                                    )
                                                )
                                                Spacer(Modifier.height(4.dp))
                                            }
                                        }
                                        Box(
                                            modifier = Modifier
                                                .width(1.dp)
                                                .fillMaxHeight()
                                                .background(tokens.border)
                                        )
                                    }
                                }
                            }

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

                            Scaffold(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight(),
                                containerColor = Color.Transparent,
                                contentWindowInsets = WindowInsets(0, 0, 0, 0)
                            ) { innerPadding ->
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(innerPadding)
                                ) {
                                    NavHost(
                                        navController = navController,
                                        startDestination = WallDestination.Home.route,
                                        modifier = Modifier.fillMaxSize(),
                                        enterTransition = {
                                            wallEnterTransition(
                                                fromRoute = initialState.destination.route,
                                                toRoute = targetState.destination.route,
                                                isPop = false
                                            )
                                        },
                                        exitTransition = {
                                            wallExitTransition(
                                                fromRoute = initialState.destination.route,
                                                toRoute = targetState.destination.route,
                                                isPop = false
                                            )
                                        },
                                        popEnterTransition = {
                                            wallEnterTransition(
                                                fromRoute = initialState.destination.route,
                                                toRoute = targetState.destination.route,
                                                isPop = true
                                            )
                                        },
                                        popExitTransition = {
                                            wallExitTransition(
                                                fromRoute = initialState.destination.route,
                                                toRoute = targetState.destination.route,
                                                isPop = true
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
                                                    viewModel = viewModel,
                                                    reselectSignal = homeReselectSignal,
                                                    onWallpaperClick = openDetail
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
                                                    onWallpaperClick = openDetail
                                                )
                                            }
                                        }
                                        composable(WallDestination.Rotate.route) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .background(tokens.bg)
                                            ) {
                                                AutoWallpaperScreen(viewModel = viewModel)
                                            }
                                        }
                                        composable(WallDestination.About.route) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .background(tokens.bg)
                                            ) {
                                                AboutScreen(viewModel = viewModel)
                                            }
                                        }
                                        composable(
                                            route = "detail/{fileName}",
                                            arguments = listOf(navArgument("fileName") { type = NavType.StringType })
                                        ) { backStackEntry ->
                                            val fileName = backStackEntry.arguments?.getString("fileName")
                                            val uiState by viewModel.uiState.collectAsState()
                                            if (uiState is UiState.Success && fileName != null) {
                                                val wallpapers = (uiState as UiState.Success).wallpapers
                                                val wallpaper = wallpapers.find { it.fileName == fileName }
                                                if (wallpaper != null) {
                                                    WallpaperDetailScreen(
                                                        wallpaper = wallpaper,
                                                        viewModel = viewModel,
                                                        onBack = { navController.popBackStack() },
                                                        onNavigateToWallpaper = { similar ->
                                                            val encodedFileName = URLEncoder.encode(
                                                                similar.fileName,
                                                                StandardCharsets.UTF_8.toString()
                                                            )
                                                            navController.navigate("detail/$encodedFileName") {
                                                                popUpTo("detail/{fileName}") { inclusive = true }
                                                            }
                                                        }
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    // Floating translucent pill navigation dock on compact screens
                                    androidx.compose.animation.AnimatedVisibility(
                                        visible = !layout.isWide && !isDetailRoute,
                                        enter = fadeIn(tween(200, easing = WallEase)) +
                                            slideInVertically(tween(240, easing = WallEase)) { it },
                                        exit = fadeOut(tween(150, easing = WallEase)) +
                                            slideOutVertically(tween(190, easing = WallEase)) { it },
                                        modifier = Modifier.align(Alignment.BottomCenter)
                                    ) {
                                        FloatingBottomPillNav(
                                            currentRoute = currentRoute,
                                            hasUpdateAvailable = hasUpdateAvailable,
                                            onDestinationClick = { dest -> navigateTopLevel(dest.route) },
                                            modifier = Modifier
                                                .navigationBarsPadding()
                                                .padding(horizontal = 24.dp, vertical = 10.dp)
                                        )
                                    }

                                    val showSettingsHint =
                                        showSettingsHintAfterDelay &&
                                            !isDetailRoute &&
                                            (currentRoute == WallDestination.Home.route || currentRoute == null)
                                    androidx.compose.animation.AnimatedVisibility(
                                        visible = showSettingsHint,
                                        enter = fadeIn(tween(220, easing = WallEase)) +
                                            slideInVertically(tween(250, easing = WallEase)) { it / 2 },
                                        exit = fadeOut(tween(160, easing = WallEase)) +
                                            slideOutVertically(tween(190, easing = WallEase)) { it / 2 },
                                        modifier = Modifier
                                            .align(Alignment.BottomCenter)
                                            .navigationBarsPadding()
                                            .padding(horizontal = 16.dp)
                                            .padding(bottom = if (layout.isWide) 18.dp else 82.dp)
                                    ) {
                                        SettingsDiscoveryHintBanner(
                                            onOpenSettings = {
                                                viewModel.dismissSettingsHint()
                                                navigateTopLevel(WallDestination.About.route)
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
                            onPrepareHome = { homeMounted = true },
                            onFinished = {
                                homeMounted = true
                                introCompleted = true
                            }
                        )
                    }

                    androidx.compose.animation.AnimatedVisibility(
                        visible = showUpdatePromptSheet,
                        enter = fadeIn(tween(220, easing = WallEase)) +
                            slideInVertically(tween(260, easing = WallEase)) { it / 6 },
                        exit = fadeOut(tween(170, easing = WallEase)) +
                            slideOutVertically(tween(200, easing = WallEase)) { it / 6 }
                    ) {
                        UpdateAvailableScreen(
                            viewModel = viewModel,
                            onDismiss = { viewModel.dismissUpdatePrompt() }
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

@Composable
private fun FloatingBottomPillNav(
    currentRoute: String?,
    hasUpdateAvailable: Boolean,
    onDestinationClick: (WallDestination) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = WallTheme.tokens
    Surface(
        modifier = modifier
            .widthIn(max = 360.dp)
            .fillMaxWidth()
            .height(60.dp),
        shape = RoundedCornerShape(WallRadius.pill),
        color = tokens.card.copy(alpha = 0.94f),
        border = BorderStroke(1.dp, tokens.borderStrong),
        shadowElevation = 0.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            WallDestination.entries.forEach { dest ->
                val selected = if (dest == WallDestination.Home) {
                    currentRoute == dest.route || currentRoute == null
                } else {
                    currentRoute == dest.route
                }
                val pillColor by animateColorAsState(
                    targetValue = if (selected) tokens.accent.copy(alpha = 0.16f) else Color.Transparent,
                    animationSpec = tween(180, easing = WallEase),
                    label = "pillSelection"
                )
                val iconTint by animateColorAsState(
                    targetValue = if (selected) tokens.accent else tokens.textSecondary,
                    animationSpec = tween(180, easing = WallEase),
                    label = "pillIconTint"
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(WallRadius.pill))
                        .background(pillColor)
                        .clickable(
                            interactionSource = null,
                            indication = null,
                            onClick = { onDestinationClick(dest) }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Box(contentAlignment = Alignment.TopEnd) {
                        Icon(
                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                            contentDescription = dest.label,
                            tint = iconTint,
                            modifier = Modifier.size(22.dp)
                        )
                        if (dest == WallDestination.About && hasUpdateAvailable) {
                            Box(
                                modifier = Modifier
                                    .offset(x = 3.dp, y = (-2).dp)
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(tokens.accent)
                            )
                        }
                    }
                }
            }
        }
    }
}

private const val DETAIL_ROUTE_PREFIX = "detail/"

private fun tabOrdinal(route: String?): Int = when (route) {
    WallDestination.Home.route -> 0
    WallDestination.Favorites.route -> 1
    WallDestination.Rotate.route -> 2
    WallDestination.About.route -> 3
    else -> -1
}

private fun isDetailNavRoute(route: String?): Boolean =
    route?.startsWith(DETAIL_ROUTE_PREFIX) == true

private fun wallEnterTransition(
    fromRoute: String?,
    toRoute: String?,
    isPop: Boolean
): EnterTransition {
    val fromDetail = isDetailNavRoute(fromRoute)
    val toDetail = isDetailNavRoute(toRoute)
    if (toDetail && !fromDetail) {
        return fadeIn(tween(220, easing = WallEase)) +
            slideInVertically(tween(260, easing = WallEase)) { it / 18 } +
            scaleIn(tween(260, easing = WallEase), initialScale = 0.96f)
    }
    if (!toDetail && fromDetail) {
        return fadeIn(tween(200, easing = WallEase)) +
            scaleIn(tween(240, easing = WallEase), initialScale = 0.97f)
    }
    if (toDetail && fromDetail) {
        val dir = if (isPop) -1 else 1
        return fadeIn(tween(200, easing = WallEase)) +
            slideInHorizontally(tween(240, easing = WallEase)) { dir * (it / 8) }
    }
    val fromTab = tabOrdinal(fromRoute)
    val toTab = tabOrdinal(toRoute)
    if (fromTab >= 0 && toTab >= 0 && fromTab != toTab) {
        val dir = if (toTab > fromTab) 1 else -1
        return fadeIn(tween(200, easing = WallEase)) +
            slideInHorizontally(tween(220, easing = WallEase)) { dir * (it / 22) }
    }
    return fadeIn(tween(200, easing = WallEase))
}

private fun wallExitTransition(
    fromRoute: String?,
    toRoute: String?,
    isPop: Boolean
): ExitTransition {
    val fromDetail = isDetailNavRoute(fromRoute)
    val toDetail = isDetailNavRoute(toRoute)
    if (toDetail && !fromDetail) {
        return fadeOut(tween(180, easing = WallEase)) +
            scaleOut(tween(220, easing = WallEase), targetScale = 0.97f)
    }
    if (!toDetail && fromDetail) {
        return fadeOut(tween(180, easing = WallEase)) +
            slideOutVertically(tween(220, easing = WallEase)) { it / 16 } +
            scaleOut(tween(200, easing = WallEase), targetScale = 0.96f)
    }
    if (toDetail && fromDetail) {
        val dir = if (isPop) -1 else 1
        return fadeOut(tween(160, easing = WallEase)) +
            slideOutHorizontally(tween(220, easing = WallEase)) { -dir * (it / 8) }
    }
    val fromTab = tabOrdinal(fromRoute)
    val toTab = tabOrdinal(toRoute)
    if (fromTab >= 0 && toTab >= 0 && fromTab != toTab) {
        val dir = if (toTab > fromTab) 1 else -1
        return fadeOut(tween(140, easing = WallEase)) +
            slideOutHorizontally(tween(180, easing = WallEase)) { -dir * (it / 22) }
    }
    return fadeOut(tween(160, easing = WallEase))
}
