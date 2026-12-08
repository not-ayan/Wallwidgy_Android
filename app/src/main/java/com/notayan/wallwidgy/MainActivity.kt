package com.notayan.wallwidgy

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Autorenew
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.outlined.Autorenew
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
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
import coil.Coil
import coil.ImageLoader
import coil.disk.DiskCache
import coil.memory.MemoryCache
import com.notayan.wallwidgy.network.NetworkModule
import com.notayan.wallwidgy.repository.FavoritesRepository
import com.notayan.wallwidgy.ui.components.OpeningMotionOverlay
import com.notayan.wallwidgy.ui.components.WallHairlineDivider
import com.notayan.wallwidgy.ui.components.rememberWallLayout
import com.notayan.wallwidgy.ui.screens.AboutScreen
import com.notayan.wallwidgy.ui.screens.AutoWallpaperScreen
import com.notayan.wallwidgy.ui.screens.FavoritesScreen
import com.notayan.wallwidgy.ui.screens.HomeScreen
import com.notayan.wallwidgy.ui.screens.WallpaperDetailScreen
import com.notayan.wallwidgy.ui.theme.WallTheme
import com.notayan.wallwidgy.ui.theme.WallwidgyTheme
import com.notayan.wallwidgy.ui.viewmodel.UiState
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
        configureCoilIfNeeded()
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
                val navigateToAbout = latestIntent?.getStringExtra("navigate_to") == "about"
                LaunchedEffect(navigateToAbout) {
                    if (navigateToAbout) {
                        homeMounted = true
                        introCompleted = true
                    }
                }

                val context = LocalContext.current
                LaunchedEffect(introCompleted) {
                    if (introCompleted) {
                        viewModel.checkForUpdates(context, showNotification = true)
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
                        val isDetailRoute = currentRoute == "detail/{fileName}"

                        LaunchedEffect(latestIntent) {
                            val navigateTo = latestIntent?.getStringExtra("navigate_to")
                            if (navigateTo == "about") {
                                navController.navigate(WallDestination.About.route) {
                                    launchSingleTop = true
                                }
                            }
                        }

                        val navigateTopLevel: (String) -> Unit = { route ->
                            navController.navigate(route) {
                                popUpTo(navController.graph.startDestinationId) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }

                        val openDetail: (com.notayan.wallwidgy.data.Wallpaper) -> Unit = { wallpaper ->
                            val encodedFileName = URLEncoder.encode(
                                wallpaper.fileName,
                                StandardCharsets.UTF_8.toString()
                            )
                            navController.navigate("detail/$encodedFileName")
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

                            Scaffold(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight(),
                                containerColor = Color.Transparent,
                                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                                bottomBar = {
                                    if (!layout.isWide && !isDetailRoute) {
                                        val bottomInset = WindowInsets.navigationBars
                                            .asPaddingValues()
                                            .calculateBottomPadding()
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .background(tokens.bg)
                                        ) {
                                            WallHairlineDivider()
                                            NavigationBar(
                                                containerColor = tokens.bg,
                                                tonalElevation = 0.dp,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .defaultMinSize(minHeight = 68.dp + bottomInset)
                                                    .windowInsetsPadding(WindowInsets.navigationBars)
                                            ) {
                                                WallDestination.entries.forEach { dest ->
                                                    val selected = if (dest == WallDestination.Home) {
                                                        currentRoute == dest.route || currentRoute == null
                                                    } else {
                                                        currentRoute == dest.route
                                                    }
                                                    NavigationBarItem(
                                                        selected = selected,
                                                        onClick = { navigateTopLevel(dest.route) },
                                                        icon = {
                                                            Icon(
                                                                imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                                                contentDescription = dest.label,
                                                                modifier = Modifier.size(21.dp)
                                                            )
                                                        },
                                                        label = {
                                                            Text(
                                                                text = dest.label,
                                                                style = MaterialTheme.typography.labelSmall.copy(
                                                                    fontSize = 11.sp,
                                                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                                                                ),
                                                                maxLines = 1,
                                                                softWrap = false,
                                                                overflow = TextOverflow.Ellipsis
                                                            )
                                                        },
                                                        colors = NavigationBarItemDefaults.colors(
                                                            selectedIconColor = tokens.accent,
                                                            selectedTextColor = tokens.accent,
                                                            unselectedIconColor = tokens.textSecondary,
                                                            unselectedTextColor = tokens.textSecondary,
                                                            indicatorColor = Color.Transparent
                                                        )
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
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
                                        enterTransition = { EnterTransition.None },
                                        exitTransition = { ExitTransition.None },
                                        popEnterTransition = { EnterTransition.None },
                                        popExitTransition = { ExitTransition.None }
                                    ) {
                                        composable(WallDestination.Home.route) {
                                            HomeScreen(
                                                viewModel = viewModel,
                                                onWallpaperClick = openDetail
                                            )
                                        }
                                        composable(WallDestination.Favorites.route) {
                                            FavoritesScreen(
                                                viewModel = viewModel,
                                                onBrowseWallpapers = { navigateTopLevel(WallDestination.Home.route) },
                                                onWallpaperClick = openDetail
                                            )
                                        }
                                        composable(WallDestination.Rotate.route) {
                                            AutoWallpaperScreen(viewModel = viewModel)
                                        }
                                        composable(WallDestination.About.route) {
                                            AboutScreen(
                                                viewModel = viewModel,
                                                onNavigateHome = { navigateTopLevel(WallDestination.Home.route) },
                                                onNavigateBack = { navController.popBackStack() }
                                            )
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
                }
            }
        }
    }

    private fun configureCoilIfNeeded() {
        if (coilConfigured) return
        synchronized(Companion) {
            if (coilConfigured) return
            val appCtx = applicationContext
            Coil.setImageLoader(
                ImageLoader.Builder(appCtx)
                    .okHttpClient(NetworkModule.okHttpClient)
                    .memoryCache {
                        MemoryCache.Builder(appCtx)
                            .maxSizePercent(0.28)
                            .build()
                    }
                    .diskCache {
                        DiskCache.Builder()
                            .directory(appCtx.cacheDir.resolve("coil_cache"))
                            .maxSizeBytes(150L * 1024L * 1024L)
                            .build()
                    }
                    .bitmapFactoryMaxParallelism(2)
                    .respectCacheHeaders(false)
                    .allowRgb565(true)
                    .crossfade(false)
                    .build()
            )
            coilConfigured = true
        }
    }

    companion object {
        @Volatile
        private var coilConfigured = false
    }
}
