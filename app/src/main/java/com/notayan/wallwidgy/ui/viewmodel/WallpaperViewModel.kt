package com.notayan.wallwidgy.ui.viewmodel

import android.content.Context
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.ImageBitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.notayan.wallwidgy.data.Wallpaper
import com.notayan.wallwidgy.network.DohMode
import com.notayan.wallwidgy.network.DohStatus
import com.notayan.wallwidgy.network.NetworkModule
import com.notayan.wallwidgy.network.WallpaperApi
import com.notayan.wallwidgy.network.normalizeIndexBaseUrl
import com.notayan.wallwidgy.repository.FavoritesRepository
import com.notayan.wallwidgy.search.SearchEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.withContext
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import java.io.File
import androidx.work.*
import java.util.concurrent.TimeUnit
import com.notayan.wallwidgy.worker.AutoWallpaperWorker
import java.util.concurrent.ConcurrentHashMap
import kotlin.random.Random

@Immutable
data class WallpaperFeedState(
    val filterKey: String = "all___ordered",
    val wallpapers: List<Wallpaper> = emptyList(),
    val heroWallpapers: List<Wallpaper> = emptyList()
)

internal fun pickRandomHeroWallpapers(
    wallpapers: List<Wallpaper>,
    count: Int = 6,
    random: Random = Random
): List<Wallpaper> {
    if (wallpapers.isEmpty()) return emptyList()
    if (wallpapers.size <= count) return wallpapers.shuffled(random)
    val n = wallpapers.size
    val chosenIndices = LinkedHashSet<Int>(count * 2)
    while (chosenIndices.size < count) {
        chosenIndices.add(random.nextInt(n))
    }
    return chosenIndices.map { wallpapers[it] }
}

internal fun buildFeedFilterKey(
    orientation: String?,
    categories: Set<String>,
    query: String,
    isRandomSort: Boolean = false,
    randomSeed: Long = 0L
): String {
    val sortPart = if (isRandomSort) "rand_$randomSeed" else "ordered"
    return "${orientation ?: "all"}_${categories.sorted().joinToString(",")}_${query.trim()}_$sortPart"
}

sealed class UiState {
    object Loading : UiState()
    data class Success(val wallpapers: List<Wallpaper>) : UiState()
    data class Error(val message: String) : UiState()
}

sealed class UpdateState {
    object Idle : UpdateState()
    object Checking : UpdateState()
    data class UpdateAvailable(
        val latestVersion: String,
        val currentVersion: String,
        val downloadUrl: String,
        val releaseNotes: String?,
        val releaseName: String? = null,
        val publishedAt: String? = null,
        val releaseUrl: String? = null,
        val assetName: String? = null,
        val assetSizeBytes: Long = 0L
    ) : UpdateState()
    object UpToDate : UpdateState()
    data class Downloading(
        val latestVersion: String,
        val progress: Int,
        val downloadedBytes: Long = 0L,
        val totalBytes: Long = 0L
    ) : UpdateState()
    data class ReadyToInstall(
        val latestVersion: String,
        val apkFile: File
    ) : UpdateState()
    data class Error(val message: String) : UpdateState()
}

sealed class ModelState {
    object NotDownloaded : ModelState()
    data class Downloading(val progress: Int) : ModelState()
    object Ready : ModelState()
    data class Error(val message: String) : ModelState()
}

class WallpaperViewModel(private val favoritesRepository: FavoritesRepository) : ViewModel() {
    private val _uiState = MutableStateFlow<UiState>(UiState.Loading)
    val uiState: StateFlow<UiState> = _uiState.asStateFlow()

    val favorites: StateFlow<Set<String>> = favoritesRepository.favorites
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptySet())

    private val _systemWallpaperPreviews = MutableStateFlow<Pair<ImageBitmap?, ImageBitmap?>?>(null)
    val systemWallpaperPreviews: StateFlow<Pair<ImageBitmap?, ImageBitmap?>?> = _systemWallpaperPreviews.asStateFlow()

    fun setSystemWallpaperPreviews(home: ImageBitmap?, lock: ImageBitmap?) {
        _systemWallpaperPreviews.value = home to lock
    }

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedCategories = MutableStateFlow<Set<String>>(emptySet())
    val selectedCategories: StateFlow<Set<String>> = _selectedCategories.asStateFlow()

    private val _selectedOrientation = MutableStateFlow<String?>(null)
    val selectedOrientation: StateFlow<String?> = _selectedOrientation.asStateFlow()

    private val _isRandomSort = MutableStateFlow(false)
    val isRandomSort: StateFlow<Boolean> = _isRandomSort.asStateFlow()

    private val _randomSeed = MutableStateFlow(0L)
    private val _heroSeed = MutableStateFlow(System.nanoTime())

    val defaultIndexEnabled = favoritesRepository.defaultIndexEnabled
        .stateIn(viewModelScope, SharingStarted.Eagerly, true)

    val customIndices = favoritesRepository.customIndices
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptySet())

    val enabledCustomIndices = favoritesRepository.enabledCustomIndices
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptySet())

    val monetEnabled = favoritesRepository.monetEnabled
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    val customAccentColor = favoritesRepository.customAccentColor
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0xFF4C663B.toInt())

    val recentColors = favoritesRepository.recentColors
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), listOf(0xFF4C663B.toInt(), 0xFF2196F3.toInt(), 0xFFE91E63.toInt(), 0xFF9C27B0.toInt(), 0xFFFF9800.toInt()))

    val rotationEnabled = favoritesRepository.rotationEnabled
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val rotationMode = favoritesRepository.rotationMode
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "random")

    val rotationValue = favoritesRepository.rotationValue
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "")

    val rotationDuration = favoritesRepository.rotationDuration
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 24)

    val rotationTarget = favoritesRepository.rotationTarget
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "both")

    val rotationSeparateScreens = favoritesRepository.rotationSeparateScreens
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val rotationLockCategory = favoritesRepository.rotationLockCategory
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "")

    val rotationLastTime = favoritesRepository.rotationLastTime
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0L)

    val semanticSearchEnabled = favoritesRepository.semanticSearchEnabled
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val heroHeaderEnabled = favoritesRepository.heroHeaderEnabled
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    val autoHdLoadEnabled = favoritesRepository.autoHdLoadEnabled
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    // Initial true prevents brief flash while DataStore loads for existing users
    val settingsHintSeen = favoritesRepository.settingsHintSeen
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    val dohMode = favoritesRepository.dohMode
        .map { DohMode.fromPref(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DohMode.AUTO)

    val dohStatus: StateFlow<DohStatus> = NetworkModule.dohStatus

    private val _dohTestMessage = MutableStateFlow<String?>(null)
    val dohTestMessage: StateFlow<String?> = _dohTestMessage.asStateFlow()

    private val _isTestingDoh = MutableStateFlow(false)
    val isTestingDoh: StateFlow<Boolean> = _isTestingDoh.asStateFlow()

    private val _semanticModelState = MutableStateFlow<ModelState>(ModelState.NotDownloaded)
    val semanticModelState: StateFlow<ModelState> = _semanticModelState.asStateFlow()

    private var searchEngine: SearchEngine? = null
    private val wallpaperEmbeddings = ConcurrentHashMap<String, FloatArray>()
    private val isEmbeddingGenerationInProgress = MutableStateFlow(false)

    private val _allWallpapers = MutableStateFlow<List<Wallpaper>>(emptyList())
    val allWallpapers: StateFlow<List<Wallpaper>> = _allWallpapers.asStateFlow()

    val wallpaperCount = _allWallpapers
        .map { it.size }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val availableCategories: StateFlow<List<String>> = _allWallpapers.map { wallpapers ->
        wallpapers.map { it.category.removePrefix("#").trim() }
            .filter { it.isNotBlank() }
            .distinct()
            .sortedWith(String.CASE_INSENSITIVE_ORDER)
    }.flowOn(Dispatchers.Default)
     .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val sortStateFlow = combine(_isRandomSort, _randomSeed, _heroSeed) { enabled, seed, heroSeed ->
        Triple(enabled, seed, heroSeed)
    }

    @OptIn(FlowPreview::class)
    val feedState: StateFlow<WallpaperFeedState> = combine(
        _allWallpapers,
        _searchQuery.debounce { query -> if (query.isEmpty()) 0L else 120L },
        _selectedCategories,
        _selectedOrientation,
        combine(favoritesRepository.semanticSearchEnabled, sortStateFlow) { useSemantic, sortState ->
            useSemantic to sortState
        }
    ) { all, query, categories, orientation, flags ->
        val useSemantic = flags.first
        val (randomEnabled, randomSeed, heroSeed) = flags.second
        val filtered = all.filter { wallpaper ->
            val matchesCategory = if (categories.isEmpty()) true else {
                val cleanWallpaperCategory = wallpaper.category.removePrefix("#").trim().lowercase()
                categories.any { selected ->
                    selected.removePrefix("#").trim().lowercase() == cleanWallpaperCategory
                }
            }
            val matchesOrientation = if (orientation == null) true else {
                wallpaper.orientation.equals(orientation, ignoreCase = true)
            }
            matchesCategory && matchesOrientation
        }

        val queried = if (query.isEmpty()) {
            filtered
        } else {
            val engine = searchEngine
            if (useSemantic && engine != null) {
                val queryEmbedding = engine.embed(query)
                if (queryEmbedding != null) {
                    filtered.map { wallpaper ->
                        val embedding = wallpaperEmbeddings[wallpaper.fileName]
                        val keywordScore = getKeywordMatchScore(wallpaper, query)
                        val semanticScore = if (embedding != null) {
                            SearchEngine.cosineSimilarity(queryEmbedding, embedding)
                        } else {
                            if (keywordScore > 0.0) 0.3 else 0.0
                        }
                        wallpaper to (semanticScore + keywordScore)
                    }
                    .filter { it.second >= 0.20 }
                    .sortedByDescending { it.second }
                    .map { it.first }
                } else {
                    keywordFilterWallpapers(filtered, query)
                }
            } else {
                keywordFilterWallpapers(filtered, query)
            }
        }

        val finalWallpapers = if (randomEnabled && queried.size > 1) {
            queried.shuffled(Random(randomSeed))
        } else {
            queried
        }

        val heroSlides = if (query.isEmpty() && finalWallpapers.size >= 5) {
            pickRandomHeroWallpapers(finalWallpapers, count = 6, random = Random(heroSeed))
        } else {
            emptyList()
        }

        WallpaperFeedState(
            filterKey = buildFeedFilterKey(orientation, categories, query, randomEnabled, randomSeed),
            wallpapers = finalWallpapers,
            heroWallpapers = heroSlides
        )
    }.flowOn(Dispatchers.Default)
     .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), WallpaperFeedState())

    init {
        observeIndicesAndFetch()
        initSearchEngineFromPreferences()
    }

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    private var fetchJob: kotlinx.coroutines.Job? = null
    private var activeFetchToken: Long = 0L

    fun refreshWallpapers() {
        _heroSeed.value = System.nanoTime()
        _isRefreshing.value = true
        NetworkModule.resetDohSessionFallback()
        fetchWallpapers(
            defaultEnabled = defaultIndexEnabled.value,
            custom = customIndices.value,
            enabledCustom = enabledCustomIndices.value,
            skipCacheEarlyReturn = true
        )
    }

    private fun observeIndicesAndFetch() {
        viewModelScope.launch {
            NetworkModule.setDohMode(DohMode.fromPref(favoritesRepository.dohMode.first()))
            combine(
                favoritesRepository.defaultIndexEnabled,
                favoritesRepository.customIndices,
                favoritesRepository.enabledCustomIndices
            ) { defaultEnabled, custom, enabledCustom ->
                Triple(defaultEnabled, custom, enabledCustom)
            }.collectLatest { (defaultEnabled, custom, enabledCustom) ->
                fetchWallpapers(defaultEnabled, custom, enabledCustom)
            }
        }
    }

    private fun fetchWallpapers(
        defaultEnabled: Boolean,
        custom: Set<String>,
        enabledCustom: Set<String>,
        skipCacheEarlyReturn: Boolean = false
    ) {
        val token = ++activeFetchToken
        fetchJob?.cancel()
        fetchJob = viewModelScope.launch {
            try {
                if (!skipCacheEarlyReturn) {
                    val cached = NetworkModule.fetchIndices(
                        defaultEnabled = defaultEnabled,
                        custom = custom,
                        enabledCustom = enabledCustom,
                        cacheControl = "only-if-cached, max-stale=2592000"
                    )
                    if (cached.wallpapers.isNotEmpty()) {
                        _allWallpapers.value = cached.wallpapers
                        _uiState.value = UiState.Success(cached.wallpapers)
                        if (!cached.hasStaleOrMissing) return@launch
                    } else {
                        _uiState.value = UiState.Loading
                    }
                } else if (_uiState.value !is UiState.Success) {
                    _uiState.value = UiState.Loading
                }

                val fresh = NetworkModule.fetchIndices(
                    defaultEnabled = defaultEnabled,
                    custom = custom,
                    enabledCustom = enabledCustom,
                    cacheControl = if (skipCacheEarlyReturn) "no-cache" else null
                )
                if (fresh.wallpapers.isNotEmpty()) {
                    if (_allWallpapers.value != fresh.wallpapers || _uiState.value !is UiState.Success) {
                        _allWallpapers.value = fresh.wallpapers
                        _uiState.value = UiState.Success(fresh.wallpapers)
                    }
                } else if (_uiState.value !is UiState.Success) {
                    _uiState.value = if (fresh.hasStaleOrMissing) {
                        val reasonSuffix = fresh.errorMessage?.let { " ($it)" } ?: ""
                        UiState.Error("Could not reach wallpaper feeds. Check your connection.$reasonSuffix")
                    } else {
                        UiState.Success(emptyList())
                    }
                }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                if (_uiState.value !is UiState.Success) {
                    _uiState.value = UiState.Error(e.message ?: "Unknown error")
                }
            } finally {
                if (activeFetchToken == token) {
                    _isRefreshing.value = false
                }
            }
        }
    }

    fun toggleFavorite(wallpaper: Wallpaper) {
        viewModelScope.launch {
            favoritesRepository.toggleFavorite(wallpaper.fileName)
        }
    }

    suspend fun saveIndexSettings(defaultEnabled: Boolean, custom: Set<String>, enabledCustom: Set<String>) {
        withContext(Dispatchers.Default) {
            val currentFavorites = favorites.value
            val allWallpapersSnapshot = _allWallpapers.value
            val toRemove = mutableSetOf<String>()

            if (!defaultEnabled && defaultIndexEnabled.value) {
                val defaultBaseUrl = WallpaperApi.BASE_URL
                for (wp in allWallpapersSnapshot) {
                    if (wp.baseUrl == defaultBaseUrl && wp.fileName in currentFavorites) {
                        toRemove.add(wp.fileName)
                    }
                }
            }

            val prevCustom = customIndices.value
            val prevEnabledCustom = enabledCustomIndices.value
            val disabledCustomBaseUrls = buildSet {
                for (url in prevCustom) {
                    val wasEnabled = prevEnabledCustom.contains(url)
                    val isNowEnabled = custom.contains(url) && enabledCustom.contains(url)
                    if (wasEnabled && !isNowEnabled) {
                        add(normalizeIndexBaseUrl(url).second)
                    }
                }
            }

            if (disabledCustomBaseUrls.isNotEmpty()) {
                for (wp in allWallpapersSnapshot) {
                    if (wp.baseUrl in disabledCustomBaseUrls && wp.fileName in currentFavorites) {
                        toRemove.add(wp.fileName)
                    }
                }
            }

            if (toRemove.isNotEmpty()) {
                favoritesRepository.removeFavorites(toRemove)
            }

            favoritesRepository.saveIndexSettings(defaultEnabled, custom, enabledCustom)
        }
    }

    fun setSearchQuery(query: String) {
        if (_searchQuery.value != query) {
            scrollPositions.clear()
        }
        _searchQuery.value = query
    }

    fun toggleCategory(category: String) {
        scrollPositions.clear()
        _heroSeed.value = System.nanoTime()
        val target = if (category.startsWith("#")) category else "#$category"
        val current = _selectedCategories.value.toMutableSet()
        if (current.contains(target)) {
            current.remove(target)
        } else {
            current.add(target)
        }
        _selectedCategories.value = current
    }

    fun clearCategories() {
        if (_selectedCategories.value.isNotEmpty()) {
            scrollPositions.clear()
            _heroSeed.value = System.nanoTime()
            _selectedCategories.value = emptySet()
        }
    }

    fun setOrientation(orientation: String?) {
        if (_selectedOrientation.value != orientation) {
            scrollPositions.clear()
            _heroSeed.value = System.nanoTime()
            _selectedOrientation.value = orientation
        }
    }

    fun toggleRandomSort() {
        scrollPositions.clear()
        _heroSeed.value = System.nanoTime()
        if (_isRandomSort.value) {
            _isRandomSort.value = false
        } else {
            _randomSeed.value = System.nanoTime()
            _isRandomSort.value = true
        }
    }

    fun reshuffleRandomSort() {
        scrollPositions.clear()
        _heroSeed.value = System.nanoTime()
        _randomSeed.value = System.nanoTime()
        _isRandomSort.value = true
    }

    private fun keywordFilterWallpapers(wallpapers: List<Wallpaper>, query: String): List<Wallpaper> {
        return wallpapers.filter { wallpaper ->
            wallpaper.category.contains(query, ignoreCase = true) ||
                wallpaper.data?.tags?.any { it.contains(query, ignoreCase = true) } == true ||
                wallpaper.data?.title?.contains(query, ignoreCase = true) == true
        }
    }

    fun getSimilarWallpapers(wallpaper: Wallpaper): List<Wallpaper> {
        val curData = wallpaper.data ?: return emptyList()
        val curCharSet = curData.characterNames?.toHashSet()
        val curColorSet = curData.primaryColors?.toHashSet()

        val scored = ArrayList<Pair<Wallpaper, Int>>(32)
        for (other in _allWallpapers.value) {
            if (other.fileName == wallpaper.fileName) continue
            val otherData = other.data ?: continue
            var score = 0

            if (curData.artStyle == otherData.artStyle) score += 5
            if (curData.series != null && curData.series == otherData.series) score += 10

            if (!curCharSet.isNullOrEmpty() && !otherData.characterNames.isNullOrEmpty()) {
                var commonChars = 0
                for (c in otherData.characterNames) {
                    if (c in curCharSet) commonChars++
                }
                score += commonChars * 3
            }

            if (!curColorSet.isNullOrEmpty() && !otherData.primaryColors.isNullOrEmpty()) {
                var commonCols = 0
                for (col in otherData.primaryColors) {
                    if (col in curColorSet) commonCols++
                }
                score += (commonCols * 1.5).toInt()
            }

            if (curData.colorPalette == otherData.colorPalette) score += 2
            if (curData.mood == otherData.mood) score += 2
            if (curData.category == otherData.category) score += 4

            if (score > 0) {
                scored.add(other to score)
            }
        }
        if (scored.isEmpty()) return emptyList()
        scored.sortByDescending { it.second }
        val limit = minOf(10, scored.size)
        return List(limit) { scored[it].first }
    }

    // Scroll positions storage
    private val scrollPositions = mutableMapOf<String, Pair<Int, Int>>()

    fun saveScrollPosition(key: String, index: Int, offset: Int) {
        scrollPositions[key] = Pair(index, offset)
    }

    fun getScrollPosition(key: String): Pair<Int, Int>? {
        return scrollPositions[key]
    }

    suspend fun saveThemeSettings(monetEnabled: Boolean, accentColor: Int) {
        favoritesRepository.setMonetEnabled(monetEnabled)
        favoritesRepository.setCustomAccentColor(accentColor)
    }

    fun setRotationEnabled(context: Context, enabled: Boolean) {
        viewModelScope.launch {
            favoritesRepository.setRotationEnabled(enabled)
            val duration = rotationDuration.value
            scheduleAutoWallpaper(context, enabled, duration)
        }
    }

    fun setRotationMode(mode: String) {
        viewModelScope.launch {
            favoritesRepository.setRotationMode(mode)
        }
    }

    fun setRotationValue(value: String) {
        viewModelScope.launch {
            favoritesRepository.setRotationValue(value)
        }
    }

    fun setRotationDuration(context: Context, durationHours: Int) {
        viewModelScope.launch {
            favoritesRepository.setRotationDuration(durationHours)
            val enabled = rotationEnabled.value
            scheduleAutoWallpaper(context, enabled, durationHours)
        }
    }

    fun setRotationTarget(target: String) {
        viewModelScope.launch {
            favoritesRepository.setRotationTarget(target)
        }
    }

    fun setRotationSeparateScreens(separate: Boolean) {
        viewModelScope.launch {
            favoritesRepository.setRotationSeparateScreens(separate)
            if (separate && rotationTarget.value != "both") {
                favoritesRepository.setRotationTarget("both")
            }
        }
    }

    fun setRotationLockCategory(category: String) {
        viewModelScope.launch {
            favoritesRepository.setRotationLockCategory(category)
        }
    }

    fun setHeroHeaderEnabled(enabled: Boolean) {
        viewModelScope.launch {
            favoritesRepository.setHeroHeaderEnabled(enabled)
        }
    }

    fun setAutoHdLoadEnabled(enabled: Boolean) {
        viewModelScope.launch {
            favoritesRepository.setAutoHdLoadEnabled(enabled)
        }
    }

    fun dismissSettingsHint() {
        viewModelScope.launch(Dispatchers.IO) {
            if (!favoritesRepository.settingsHintSeen.first()) {
                favoritesRepository.setSettingsHintSeen(true)
            }
        }
    }

    fun setDohMode(mode: DohMode) {
        _dohTestMessage.value = null
        NetworkModule.setDohMode(mode)
        viewModelScope.launch {
            favoritesRepository.setDohMode(mode.prefValue)
            if (_uiState.value is UiState.Error && mode != DohMode.OFF) {
                refreshWallpapers()
            }
        }
    }

    fun testDohConnection() {
        if (_isTestingDoh.value) return
        viewModelScope.launch {
            _isTestingDoh.value = true
            _dohTestMessage.value = "Testing 1.1.1.1 DoH..."
            val result = NetworkModule.testCloudflareDoh()
            _dohTestMessage.value = result.fold(
                onSuccess = { ms -> "Connected to 1.1.1.1 ($ms ms)" },
                onFailure = { err -> "1.1.1.1 unreachable: ${err.message ?: "error"}" }
            )
            _isTestingDoh.value = false
        }
    }

    fun scheduleAutoWallpaper(context: Context, enabled: Boolean, durationHours: Int) {
        val workManager = WorkManager.getInstance(context)
        workManager.cancelUniqueWork("AutoWallpaperRotation")
        if (enabled) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()
            val workRequest = PeriodicWorkRequestBuilder<AutoWallpaperWorker>(
                durationHours.toLong(), TimeUnit.HOURS
            )
                .setConstraints(constraints)
                .build()
            workManager.enqueueUniquePeriodicWork(
                "AutoWallpaperRotation",
                ExistingPeriodicWorkPolicy.UPDATE,
                workRequest
            )
        }
    }

    fun rotateNow(context: Context) {
        val workManager = WorkManager.getInstance(context)
        val workRequest = OneTimeWorkRequestBuilder<AutoWallpaperWorker>()
            .build()
        workManager.enqueue(workRequest)
    }

    private val _updateState = MutableStateFlow<UpdateState>(UpdateState.Idle)
    val updateState: StateFlow<UpdateState> = _updateState.asStateFlow()

    private val _showUpdatePromptSheet = MutableStateFlow(false)
    val showUpdatePromptSheet: StateFlow<Boolean> = _showUpdatePromptSheet.asStateFlow()

    private val _latestUpdateInfo = MutableStateFlow<UpdateState.UpdateAvailable?>(null)
    val latestUpdateInfo: StateFlow<UpdateState.UpdateAvailable?> = _latestUpdateInfo.asStateFlow()

    private var updateDownloadJob: kotlinx.coroutines.Job? = null
    private var autoCheckedThisSession = false

    fun checkForUpdates(context: Context, showNotification: Boolean = false) {
        if (showNotification && autoCheckedThisSession) return
        if (showNotification) autoCheckedThisSession = true

        viewModelScope.launch {
            _updateState.value = UpdateState.Checking
            try {
                if (!showNotification) delay(350)
                val appContext = context.applicationContext
                val skippedVersion = favoritesRepository.skippedUpdateVersion.first()
                val nextState = withContext(Dispatchers.IO) {
                    val release = NetworkModule.fetchLatestRelease(
                        "https://api.github.com/repos/not-ayan/Wallwidgy_Android/releases/latest"
                    )
                    val currentVersion = com.notayan.wallwidgy.update.UpdateManager.getCurrentVersion(appContext)
                    val targetVersion = release.tagName

                    val isNew = com.notayan.wallwidgy.update.UpdateManager.isNewerVersion(currentVersion, targetVersion)
                    if (isNew) {
                        val apkAsset = com.notayan.wallwidgy.update.UpdateManager.selectBestApkAsset(release.assets)
                        val downloadUrl = apkAsset?.browserDownloadUrl ?: release.assets.firstOrNull()?.browserDownloadUrl

                        if (downloadUrl != null) {
                            val isSkipped = skippedVersion != null &&
                                skippedVersion.equals(targetVersion, ignoreCase = true)
                            if (showNotification && !isSkipped) {
                                com.notayan.wallwidgy.update.UpdateManager.showUpdateNotification(
                                    appContext,
                                    targetVersion,
                                    downloadUrl
                                )
                            }
                            UpdateState.UpdateAvailable(
                                latestVersion = targetVersion,
                                currentVersion = currentVersion,
                                downloadUrl = downloadUrl,
                                releaseNotes = release.body,
                                releaseName = release.name,
                                publishedAt = com.notayan.wallwidgy.update.UpdateManager.formatReleaseDate(release.publishedAt),
                                releaseUrl = release.htmlUrl,
                                assetName = apkAsset?.name,
                                assetSizeBytes = apkAsset?.size ?: 0L
                            )
                        } else {
                            UpdateState.Error("No APK file found in the latest release assets.")
                        }
                    } else {
                        UpdateState.UpToDate
                    }
                }
                if (nextState is UpdateState.UpdateAvailable) {
                    _latestUpdateInfo.value = nextState
                    val isSkipped = skippedVersion != null &&
                        skippedVersion.equals(nextState.latestVersion, ignoreCase = true)
                    if (showNotification && !isSkipped) {
                        _showUpdatePromptSheet.value = true
                    }
                } else if (nextState is UpdateState.UpToDate && !skippedVersion.isNullOrBlank()) {
                    favoritesRepository.setSkippedUpdateVersion(null)
                }
                _updateState.value = nextState
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                _updateState.value = UpdateState.Error(e.message ?: "Failed to check for updates")
            }
        }
    }

    fun openUpdateScreen() {
        _showUpdatePromptSheet.value = true
    }

    fun dismissUpdatePrompt() {
        _showUpdatePromptSheet.value = false
    }

    fun skipUpdateVersion(version: String) {
        _showUpdatePromptSheet.value = false
        viewModelScope.launch {
            favoritesRepository.setSkippedUpdateVersion(version)
        }
    }

    fun startDownload(context: Context, downloadUrl: String) {
        val info = (_updateState.value as? UpdateState.UpdateAvailable) ?: _latestUpdateInfo.value
        val latestVer = info?.latestVersion ?: ""
        val totalExpected = info?.assetSizeBytes ?: 0L
        updateDownloadJob?.cancel()
        val appContext = context.applicationContext
        updateDownloadJob = viewModelScope.launch(Dispatchers.IO) {
            _updateState.value = UpdateState.Downloading(
                latestVersion = latestVer,
                progress = 0,
                downloadedBytes = 0L,
                totalBytes = totalExpected
            )
            try {
                val file = com.notayan.wallwidgy.update.UpdateManager.downloadApk(
                    appContext,
                    downloadUrl
                ) { downloaded, total, progress ->
                    val effectiveTotal = if (total > 0L) total else totalExpected
                    _updateState.value = UpdateState.Downloading(
                        latestVersion = latestVer,
                        progress = progress,
                        downloadedBytes = downloaded,
                        totalBytes = effectiveTotal
                    )
                }
                _updateState.value = UpdateState.ReadyToInstall(latestVersion = latestVer, apkFile = file)
            } catch (e: kotlinx.coroutines.CancellationException) {
                _latestUpdateInfo.value?.let { _updateState.value = it } ?: run { _updateState.value = UpdateState.Idle }
                throw e
            } catch (e: Exception) {
                _updateState.value = UpdateState.Error(e.message ?: "Download failed")
            }
        }
    }

    fun cancelUpdateDownload() {
        updateDownloadJob?.cancel()
        updateDownloadJob = null
        _latestUpdateInfo.value?.let { _updateState.value = it } ?: run { _updateState.value = UpdateState.Idle }
    }

    fun retryFromUpdateError(context: Context) {
        val info = _latestUpdateInfo.value
        if (info != null) {
            startDownload(context, info.downloadUrl)
        } else {
            checkForUpdates(context)
        }
    }

    fun installUpdate(context: Context, file: File) {
        try {
            com.notayan.wallwidgy.update.UpdateManager.installApk(context, file)
        } catch (e: Exception) {
            _updateState.value = UpdateState.Error(e.message ?: "Failed to start installation")
        }
    }

    fun resetUpdateState() {
        _showUpdatePromptSheet.value = false
        _updateState.value = UpdateState.Idle
    }

    private fun initSearchEngineFromPreferences() {
        viewModelScope.launch {
            favoritesRepository.semanticSearchEnabled.collectLatest { enabled ->
                if (enabled) {
                    initSearchEngineAndGenerateEmbeddings(favoritesRepository.context)
                } else {
                    searchEngine?.close()
                    searchEngine = null
                    _semanticModelState.value = ModelState.NotDownloaded
                    wallpaperEmbeddings.clear()
                }
            }
        }
        
        viewModelScope.launch {
            _allWallpapers.collectLatest { wallpapers ->
                val engine = searchEngine
                if (engine != null && wallpapers.isNotEmpty()) {
                    generateEmbeddingsForAllWallpapers(engine)
                }
            }
        }
    }

    private fun initSearchEngineAndGenerateEmbeddings(context: Context) {
        val modelFile = File(context.filesDir, "universal_sentence_encoder.tflite")
        if (modelFile.exists()) {
            viewModelScope.launch(kotlinx.coroutines.Dispatchers.Default) {
                val engine = synchronized(this@WallpaperViewModel) {
                    if (searchEngine == null) {
                        searchEngine = SearchEngine.create(context, modelFile)
                    }
                    searchEngine
                }
                if (engine != null) {
                    _semanticModelState.value = ModelState.Ready
                    generateEmbeddingsForAllWallpapers(engine)
                } else {
                    _semanticModelState.value = ModelState.Error("Failed to initialize search engine.")
                }
            }
        } else {
            _semanticModelState.value = ModelState.NotDownloaded
        }
    }

    private suspend fun generateEmbeddingsForAllWallpapers(engine: SearchEngine) = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
        if (isEmbeddingGenerationInProgress.value) return@withContext
        isEmbeddingGenerationInProgress.value = true
        try {
            val wallpapers = _allWallpapers.value
            var processed = 0
            for (wallpaper in wallpapers) {
                if (!wallpaperEmbeddings.containsKey(wallpaper.fileName)) {
                    val text = getSearchTextForWallpaper(wallpaper)
                    val embedding = engine.embed(text)
                    if (embedding != null) {
                        wallpaperEmbeddings[wallpaper.fileName] = embedding
                    }
                    if (++processed % 16 == 0) {
                        kotlinx.coroutines.yield()
                    }
                }
            }
        } finally {
            isEmbeddingGenerationInProgress.value = false
        }
    }

    private fun getSearchTextForWallpaper(wallpaper: Wallpaper): String {
        val sb = StringBuilder()
        wallpaper.data?.title?.let { sb.append(it).append(" ") }
        sb.append(wallpaper.category.removePrefix("#")).append(" ")
        wallpaper.data?.series?.let { sb.append(it).append(" ") }
        wallpaper.data?.artStyle?.let { sb.append(it).append(" ") }
        wallpaper.data?.mood?.let { sb.append(it).append(" ") }
        wallpaper.data?.characterNames?.forEach { sb.append(it).append(" ") }
        wallpaper.data?.primaryColors?.forEach { sb.append(it).append(" ") }
        wallpaper.data?.tags?.forEach { sb.append(it).append(" ") }
        wallpaper.data?.sceneDescription?.let { sb.append(it).append(" ") }
        return sb.toString().trim()
    }

    private fun getKeywordMatchScore(wallpaper: Wallpaper, query: String): Double {
        val cleanQuery = query.lowercase().trim()
        if (cleanQuery.isEmpty()) return 0.0
        
        val title = wallpaper.data?.title?.lowercase() ?: ""
        val category = wallpaper.category.lowercase()
        val tags = wallpaper.data?.tags?.map { it.lowercase() } ?: emptyList()
        
        // Exact full match boost
        if (title.contains(cleanQuery) || category.contains(cleanQuery) || tags.any { it.contains(cleanQuery) }) {
            return 0.5
        }
        
        // Individual word match boosts
        val words = cleanQuery.split("\\s+".toRegex()).filter { it.length > 2 }
        if (words.isEmpty()) return 0.0
        var matchCount = 0
        for (word in words) {
            if (title.contains(word) || category.contains(word) || tags.any { it.contains(word) }) {
                matchCount++
            }
        }
        return (matchCount.toDouble() / words.size) * 0.3
    }

    fun downloadSemanticModel(context: Context) {
        val appContext = context.applicationContext
        viewModelScope.launch(Dispatchers.IO) {
            _semanticModelState.value = ModelState.Downloading(0)
            try {
                val urlString = "https://storage.googleapis.com/mediapipe-models/text_embedder/universal_sentence_encoder/float32/1/universal_sentence_encoder.tflite"
                val request = okhttp3.Request.Builder().url(urlString).build()
                val client = NetworkModule.okHttpClient.newBuilder()
                    .connectTimeout(30, TimeUnit.SECONDS)
                    .readTimeout(30, TimeUnit.SECONDS)
                    .build()

                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) throw java.io.IOException("Failed to download model: $response")
                    val body = response.body ?: throw java.io.IOException("Response body is null")

                    val localFile = File(appContext.filesDir, "universal_sentence_encoder.tflite")
                    val tempFile = File(appContext.filesDir, "universal_sentence_encoder.tflite.tmp")
                    if (tempFile.exists()) tempFile.delete()

                    val totalBytes = body.contentLength()
                    var bytesDownloaded = 0L

                    body.byteStream().use { input ->
                        tempFile.outputStream().use { output ->
                            val buffer = ByteArray(16384)
                            var bytesRead = input.read(buffer)
                            var lastProgress = -2
                            while (bytesRead != -1) {
                                output.write(buffer, 0, bytesRead)
                                bytesDownloaded += bytesRead
                                val progress = if (totalBytes > 0) (bytesDownloaded * 100 / totalBytes).toInt() else -1
                                if (progress != lastProgress) {
                                    lastProgress = progress
                                    _semanticModelState.value = ModelState.Downloading(progress)
                                }
                                bytesRead = input.read(buffer)
                            }
                        }
                    }

                    if (localFile.exists()) localFile.delete()
                    if (!tempFile.renameTo(localFile)) {
                        throw java.io.IOException("Failed to rename temp file to destination")
                    }

                    initSearchEngineAndGenerateEmbeddings(appContext)
                }
            } catch (e: Exception) {
                e.printStackTrace()
                _semanticModelState.value = ModelState.Error(e.message ?: "Download failed")
            }
        }
    }

    fun deleteSemanticModel(context: Context) {
        val appContext = context.applicationContext
        viewModelScope.launch {
            favoritesRepository.setSemanticSearchEnabled(false)
            searchEngine?.close()
            searchEngine = null
            _semanticModelState.value = ModelState.NotDownloaded
            wallpaperEmbeddings.clear()

            withContext(Dispatchers.IO) {
                val localFile = File(appContext.filesDir, "universal_sentence_encoder.tflite")
                if (localFile.exists()) {
                    localFile.delete()
                }
            }
        }
    }

    fun setSemanticSearchEnabled(context: Context, enabled: Boolean) {
        val appContext = context.applicationContext
        viewModelScope.launch {
            favoritesRepository.setSemanticSearchEnabled(enabled)
            if (enabled) {
                val hasModel = withContext(Dispatchers.IO) {
                    File(appContext.filesDir, "universal_sentence_encoder.tflite").exists()
                }
                if (hasModel) {
                    initSearchEngineAndGenerateEmbeddings(appContext)
                } else {
                    downloadSemanticModel(appContext)
                }
            } else {
                searchEngine?.close()
                searchEngine = null
                _semanticModelState.value = ModelState.NotDownloaded
                wallpaperEmbeddings.clear()
            }
        }
    }
}
