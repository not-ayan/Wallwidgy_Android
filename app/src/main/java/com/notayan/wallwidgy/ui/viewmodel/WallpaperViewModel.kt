package com.notayan.wallwidgy.ui.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import coil.imageLoader
import com.notayan.wallwidgy.data.Wallpaper
import com.notayan.wallwidgy.network.NetworkModule
import com.notayan.wallwidgy.repository.FavoritesRepository
import com.notayan.wallwidgy.search.SearchEngine
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.File
import androidx.work.*
import java.util.concurrent.TimeUnit
import com.notayan.wallwidgy.worker.AutoWallpaperWorker
import java.util.concurrent.ConcurrentHashMap

sealed class UiState {
    object Loading : UiState()
    data class Success(val wallpapers: List<Wallpaper>) : UiState()
    data class Error(val message: String) : UiState()
}

sealed class UpdateState {
    object Idle : UpdateState()
    object Checking : UpdateState()
    data class UpdateAvailable(val latestVersion: String, val downloadUrl: String, val releaseNotes: String?) : UpdateState()
    object UpToDate : UpdateState()
    data class Downloading(val progress: Int) : UpdateState()
    data class ReadyToInstall(val apkFile: File) : UpdateState()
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

    private val _favorites = MutableStateFlow<Set<String>>(emptySet())
    val favorites: StateFlow<Set<String>> = _favorites.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedCategories = MutableStateFlow<Set<String>>(emptySet())
    val selectedCategories: StateFlow<Set<String>> = _selectedCategories.asStateFlow()

    private val _selectedOrientation = MutableStateFlow<String?>(null)
    val selectedOrientation: StateFlow<String?> = _selectedOrientation.asStateFlow()

    val defaultIndexEnabled = favoritesRepository.defaultIndexEnabled
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    val customIndices = favoritesRepository.customIndices
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

    val enabledCustomIndices = favoritesRepository.enabledCustomIndices
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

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

    val rotationLastTime = favoritesRepository.rotationLastTime
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0L)

    val semanticSearchEnabled = favoritesRepository.semanticSearchEnabled
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    private val _semanticModelState = MutableStateFlow<ModelState>(ModelState.NotDownloaded)
    val semanticModelState: StateFlow<ModelState> = _semanticModelState.asStateFlow()

    private var searchEngine: SearchEngine? = null
    private val wallpaperEmbeddings = ConcurrentHashMap<String, FloatArray>()
    private val isEmbeddingGenerationInProgress = MutableStateFlow(false)

    private val _allWallpapers = MutableStateFlow<List<Wallpaper>>(emptyList())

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

    val favoriteWallpapers: StateFlow<List<Wallpaper>> = combine(
        _allWallpapers,
        _favorites
    ) { all, favs ->
        if (favs.isEmpty()) emptyList() else all.filter { favs.contains(it.fileName) }
    }.flowOn(Dispatchers.Default)
     .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val filteredWallpapers: StateFlow<List<Wallpaper>> = combine(
        _allWallpapers,
        _searchQuery,
        _selectedCategories,
        _selectedOrientation,
        favoritesRepository.semanticSearchEnabled
    ) { all, query, categories, orientation, useSemantic ->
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

        if (query.isEmpty()) {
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
                    filtered.filter { wallpaper ->
                        wallpaper.category.contains(query, ignoreCase = true) ||
                        wallpaper.data?.tags?.any { it.contains(query, ignoreCase = true) } == true ||
                        wallpaper.data?.title?.contains(query, ignoreCase = true) == true
                    }
                }
            } else {
                filtered.filter { wallpaper ->
                    wallpaper.category.contains(query, ignoreCase = true) ||
                    wallpaper.data?.tags?.any { it.contains(query, ignoreCase = true) } == true ||
                    wallpaper.data?.title?.contains(query, ignoreCase = true) == true
                }
            }
        }
    }.flowOn(kotlinx.coroutines.Dispatchers.Default)
     .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        viewModelScope.launch(Dispatchers.IO) {
            favoritesRepository.context.applicationContext.imageLoader
        }
        observeIndicesAndFetch()
        observeFavorites()
        initSearchEngineFromPreferences()
    }

    private fun observeIndicesAndFetch() {
        viewModelScope.launch {
            combine(
                favoritesRepository.defaultIndexEnabled,
                favoritesRepository.customIndices,
                favoritesRepository.enabledCustomIndices
            ) { defaultEnabled, custom, enabledCustom ->
                Triple(defaultEnabled, custom, enabledCustom)
            }.distinctUntilChanged().collectLatest { (defaultEnabled, custom, enabledCustom) ->
                fetchWallpapers(defaultEnabled, custom, enabledCustom)
            }
        }
    }

    private data class IndexFetchResult(
        val wallpapers: List<Wallpaper>,
        val hasStaleOrMissing: Boolean
    )

    private suspend fun fetchFromIndices(
        defaultEnabled: Boolean,
        custom: Set<String>,
        enabledCustom: Set<String>,
        cacheControl: String?
    ): IndexFetchResult = withContext(Dispatchers.IO) {
        val defaultBase = com.notayan.wallwidgy.network.WallpaperApi.BASE_URL
        val targets = buildList {
            if (defaultEnabled) {
                add("${defaultBase}index.json" to null)
            }
            for (url in custom) {
                if (enabledCustom.contains(url)) {
                    val indexUrl = if (url.endsWith("index.json")) url else {
                        if (url.endsWith("/")) "${url}index.json" else "$url/index.json"
                    }
                    val baseUrl = indexUrl.substringBeforeLast("index.json")
                    add(indexUrl to baseUrl)
                }
            }
        }
        if (targets.isEmpty()) return@withContext IndexFetchResult(emptyList(), hasStaleOrMissing = false)

        val results = coroutineScope {
            targets.map { (indexUrl, baseUrl) ->
                async {
                    try {
                        val response = NetworkModule.api.getWallpapersResponse(indexUrl, cacheControl)
                        if (!response.isSuccessful) {
                            return@async emptyList<Wallpaper>() to true
                        }
                        val body = response.body().orEmpty()
                        val list = if (baseUrl == null) body else body.map { it.copy(baseUrl = baseUrl) }
                        val raw = response.raw()
                        val ageMs = System.currentTimeMillis() - raw.receivedResponseAtMillis
                        var isStale = ageMs >= 300_000L
                        if (cacheControl != null && isStale) {
                            val etag = raw.header("ETag")
                            if (etag != null && isRemoteUnchanged(indexUrl, etag)) {
                                isStale = false
                            }
                        }
                        list to isStale
                    } catch (e: CancellationException) {
                        throw e
                    } catch (_: Exception) {
                        emptyList<Wallpaper>() to true
                    }
                }
            }.awaitAll()
        }
        val combined = results.flatMap { it.first }.sortedByDescending { it.timestamp }
        val anyStale = results.any { it.second }
        IndexFetchResult(combined, anyStale)
    }

    private fun isRemoteUnchanged(url: String, etag: String): Boolean {
        return try {
            val req = okhttp3.Request.Builder()
                .url(url)
                .head()
                .header("If-None-Match", etag)
                .build()
            NetworkModule.okHttpClient.newCall(req).execute().use { it.code == 304 }
        } catch (_: Exception) {
            false
        }
    }

    private suspend fun fetchWallpapers(defaultEnabled: Boolean, custom: Set<String>, enabledCustom: Set<String>) {
        if (_allWallpapers.value.isEmpty()) {
            _uiState.value = UiState.Loading
        }
        try {
            val cached = fetchFromIndices(defaultEnabled, custom, enabledCustom, "only-if-cached, max-stale=2592000")
            if (cached.wallpapers.isNotEmpty() && cached.wallpapers != _allWallpapers.value) {
                _allWallpapers.value = cached.wallpapers
                _uiState.value = UiState.Success(cached.wallpapers)
            }

            if (cached.wallpapers.isEmpty() || cached.hasStaleOrMissing) {
                val fresh = fetchFromIndices(defaultEnabled, custom, enabledCustom, null)
                if (fresh.wallpapers.isNotEmpty() || cached.wallpapers.isEmpty()) {
                    if (fresh.wallpapers != _allWallpapers.value || _uiState.value !is UiState.Success) {
                        _allWallpapers.value = fresh.wallpapers
                        _uiState.value = UiState.Success(fresh.wallpapers)
                    }
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (_allWallpapers.value.isEmpty()) {
                _uiState.value = UiState.Error(e.message ?: "Unknown error")
            }
        }
    }

    private fun observeFavorites() {
        viewModelScope.launch {
            favoritesRepository.favorites.collectLatest {
                _favorites.value = it
            }
        }
    }

    fun toggleFavorite(wallpaper: Wallpaper) {
        viewModelScope.launch {
            favoritesRepository.toggleFavorite(wallpaper.fileName)
        }
    }

    fun setDefaultIndexEnabled(enabled: Boolean) {
        viewModelScope.launch {
            if (!enabled) {
                val defaultBaseUrl = com.notayan.wallwidgy.network.WallpaperApi.BASE_URL
                val toRemove = _allWallpapers.value
                    .filter { it.baseUrl == defaultBaseUrl && _favorites.value.contains(it.fileName) }
                    .map { it.fileName }
                    .toSet()
                if (toRemove.isNotEmpty()) {
                    favoritesRepository.removeFavorites(toRemove)
                }
            }
            favoritesRepository.setDefaultIndexEnabled(enabled)
        }
    }

    fun addCustomIndex(url: String) {
        viewModelScope.launch {
            favoritesRepository.addCustomIndex(url)
        }
    }

    fun removeCustomIndex(url: String) {
        viewModelScope.launch {
            val indexUrl = if (url.endsWith("index.json")) url else {
                if (url.endsWith("/")) "${url}index.json" else "$url/index.json"
            }
            val baseUrl = indexUrl.substringBeforeLast("index.json")
            val toRemove = _allWallpapers.value
                .filter { it.baseUrl == baseUrl && _favorites.value.contains(it.fileName) }
                .map { it.fileName }
                .toSet()
            if (toRemove.isNotEmpty()) {
                favoritesRepository.removeFavorites(toRemove)
            }
            favoritesRepository.removeCustomIndex(url)
        }
    }

    fun toggleCustomIndexEnabled(url: String) {
        viewModelScope.launch {
            val isCurrentlyEnabled = favoritesRepository.enabledCustomIndices.first().contains(url)
            if (isCurrentlyEnabled) {
                val indexUrl = if (url.endsWith("index.json")) url else {
                    if (url.endsWith("/")) "${url}index.json" else "$url/index.json"
                }
                val baseUrl = indexUrl.substringBeforeLast("index.json")
                val toRemove = _allWallpapers.value
                    .filter { it.baseUrl == baseUrl && _favorites.value.contains(it.fileName) }
                    .map { it.fileName }
                    .toSet()
                if (toRemove.isNotEmpty()) {
                    favoritesRepository.removeFavorites(toRemove)
                }
            }
            favoritesRepository.toggleCustomIndexEnabled(url)
        }
    }

    suspend fun saveIndexSettings(defaultEnabled: Boolean, custom: Set<String>, enabledCustom: Set<String>) {
        val toRemove = mutableSetOf<String>()

        if (!defaultEnabled && favoritesRepository.defaultIndexEnabled.first()) {
            val defaultBaseUrl = com.notayan.wallwidgy.network.WallpaperApi.BASE_URL
            val defaultFavorites = _allWallpapers.value
                .filter { it.baseUrl == defaultBaseUrl && _favorites.value.contains(it.fileName) }
                .map { it.fileName }
            toRemove.addAll(defaultFavorites)
        }

        val prevCustom = favoritesRepository.customIndices.first()
        val prevEnabledCustom = favoritesRepository.enabledCustomIndices.first()

        for (url in prevCustom) {
            val indexUrl = if (url.endsWith("index.json")) url else {
                if (url.endsWith("/")) "${url}index.json" else "$url/index.json"
            }
            val baseUrl = indexUrl.substringBeforeLast("index.json")

            val wasEnabled = prevEnabledCustom.contains(url)
            val isNowEnabled = custom.contains(url) && enabledCustom.contains(url)

            if (wasEnabled && !isNowEnabled) {
                val indexFavorites = _allWallpapers.value
                    .filter { it.baseUrl == baseUrl && _favorites.value.contains(it.fileName) }
                    .map { it.fileName }
                toRemove.addAll(indexFavorites)
            }
        }

        if (toRemove.isNotEmpty()) {
            favoritesRepository.removeFavorites(toRemove)
        }

        favoritesRepository.saveIndexSettings(defaultEnabled, custom, enabledCustom)
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun toggleCategory(category: String) {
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
        _selectedCategories.value = emptySet()
    }

    fun setOrientation(orientation: String?) {
        _selectedOrientation.value = orientation
    }

    fun getFavoriteWallpapers(): List<Wallpaper> {
        return _allWallpapers.value.filter { _favorites.value.contains(it.fileName) }
    }

    suspend fun getSimilarWallpapers(wallpaper: Wallpaper): List<Wallpaper> = withContext(Dispatchers.Default) {
        val curData = wallpaper.data ?: return@withContext emptyList()
        
        _allWallpapers.value
            .filter { it.fileName != wallpaper.fileName && it.data != null }
            .map { other ->
                var score = 0
                val otherData = other.data!!
                
                if (curData.artStyle == otherData.artStyle) score += 5
                if (curData.series != null && otherData.series != null && curData.series == otherData.series) score += 10
                
                curData.characterNames?.let { curChars ->
                    otherData.characterNames?.let { otherChars ->
                        val common = curChars.intersect(otherChars.toSet())
                        score += common.size * 3
                    }
                }
                
                curData.primaryColors?.let { curCols ->
                    otherData.primaryColors?.let { otherCols ->
                        val common = curCols.intersect(otherCols.toSet())
                        score += (common.size * 1.5).toInt()
                    }
                }
                
                if (curData.colorPalette == otherData.colorPalette) score += 2
                if (curData.mood == otherData.mood) score += 2
                if (curData.category == otherData.category) score += 4
                
                other to score
            }
            .filter { it.second > 0 }
            .sortedByDescending { it.second }
            .map { it.first }
            .take(10)
    }

    // Scroll positions storage
    private val scrollPositions = mutableMapOf<String, Pair<Int, Int>>()

    fun saveScrollPosition(key: String, index: Int, offset: Int) {
        scrollPositions[key] = Pair(index, offset)
    }

    fun getScrollPosition(key: String): Pair<Int, Int>? {
        return scrollPositions[key]
    }

    fun setMonetEnabled(enabled: Boolean) {
        viewModelScope.launch {
            favoritesRepository.setMonetEnabled(enabled)
        }
    }

    fun setCustomAccentColor(color: Int) {
        viewModelScope.launch {
            favoritesRepository.setCustomAccentColor(color)
        }
    }

    suspend fun saveThemeSettings(monetEnabled: Boolean, accentColor: Int) {
        favoritesRepository.setMonetEnabled(monetEnabled)
        favoritesRepository.setCustomAccentColor(accentColor)
    }

    fun setRotationEnabled(context: Context, enabled: Boolean) {
        viewModelScope.launch {
            favoritesRepository.setRotationEnabled(enabled)
            val duration = favoritesRepository.rotationDuration.first()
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
            val enabled = favoritesRepository.rotationEnabled.first()
            scheduleAutoWallpaper(context, enabled, durationHours)
        }
    }

    fun setRotationTarget(target: String) {
        viewModelScope.launch {
            favoritesRepository.setRotationTarget(target)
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

    fun checkForUpdates(context: Context, showNotification: Boolean = false) {
        viewModelScope.launch {
            _updateState.value = UpdateState.Checking
            try {
                delay(2500)
                val appContext = context.applicationContext
                val (release, currentVersion) = withContext(Dispatchers.IO) {
                    val rel = NetworkModule.api.getLatestRelease("https://api.github.com/repos/not-ayan/Wallwidgy_Android/releases/latest")
                    val ver = com.notayan.wallwidgy.update.UpdateManager.getCurrentVersion(appContext)
                    rel to ver
                }
                val targetVersion = release.tagName
                
                val isNew = com.notayan.wallwidgy.update.UpdateManager.isNewerVersion(currentVersion, targetVersion)
                if (isNew) {
                    val apkAsset = release.assets.find { it.name.endsWith(".apk") }
                    val downloadUrl = apkAsset?.browserDownloadUrl ?: release.assets.firstOrNull()?.browserDownloadUrl
                    
                    if (downloadUrl != null) {
                        _updateState.value = UpdateState.UpdateAvailable(
                            latestVersion = targetVersion,
                            downloadUrl = downloadUrl,
                            releaseNotes = release.body
                        )
                        if (showNotification) {
                            com.notayan.wallwidgy.update.UpdateManager.showUpdateNotification(context, targetVersion, downloadUrl)
                        }
                    } else {
                        _updateState.value = UpdateState.Error("No APK file found in the latest release assets.")
                    }
                } else {
                    _updateState.value = UpdateState.UpToDate
                }
            } catch (e: Exception) {
                _updateState.value = UpdateState.Error(e.message ?: "Failed to check for updates")
            }
        }
    }

    fun startDownload(context: Context, downloadUrl: String) {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            _updateState.value = UpdateState.Downloading(0)
            try {
                val file = com.notayan.wallwidgy.update.UpdateManager.downloadApk(context, downloadUrl) { progress ->
                    _updateState.value = UpdateState.Downloading(progress)
                }
                _updateState.value = UpdateState.ReadyToInstall(file)
            } catch (e: Exception) {
                _updateState.value = UpdateState.Error(e.message ?: "Download failed")
            }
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
            for (wallpaper in wallpapers) {
                if (!wallpaperEmbeddings.containsKey(wallpaper.fileName)) {
                    val text = getSearchTextForWallpaper(wallpaper)
                    val embedding = engine.embed(text)
                    if (embedding != null) {
                        wallpaperEmbeddings[wallpaper.fileName] = embedding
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
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            _semanticModelState.value = ModelState.Downloading(0)
            try {
                val urlString = "https://storage.googleapis.com/mediapipe-models/text_embedder/universal_sentence_encoder/float32/1/universal_sentence_encoder.tflite"
                val request = okhttp3.Request.Builder().url(urlString).build()
                val client = okhttp3.OkHttpClient.Builder()
                    .connectTimeout(30, java.util.concurrent.TimeUnit.SECONDS)
                    .readTimeout(30, java.util.concurrent.TimeUnit.SECONDS)
                    .build()
                
                val response = client.newCall(request).execute()
                if (!response.isSuccessful) throw java.io.IOException("Failed to download model: $response")
                val body = response.body ?: throw java.io.IOException("Response body is null")
                
                val localFile = File(context.filesDir, "universal_sentence_encoder.tflite")
                val tempFile = File(context.filesDir, "universal_sentence_encoder.tflite.tmp")
                if (tempFile.exists()) tempFile.delete()
                
                val totalBytes = body.contentLength()
                var bytesDownloaded = 0L
                
                body.byteStream().use { input ->
                    tempFile.outputStream().use { output ->
                        val buffer = ByteArray(16384)
                        var bytesRead = input.read(buffer)
                        while (bytesRead != -1) {
                            output.write(buffer, 0, bytesRead)
                            bytesDownloaded += bytesRead
                            val progress = if (totalBytes > 0) (bytesDownloaded * 100 / totalBytes).toInt() else -1
                            _semanticModelState.value = ModelState.Downloading(progress)
                            bytesRead = input.read(buffer)
                        }
                    }
                }
                
                if (localFile.exists()) localFile.delete()
                if (!tempFile.renameTo(localFile)) {
                    throw java.io.IOException("Failed to rename temp file to destination")
                }
                
                // Initialize model and start embedding generation
                initSearchEngineAndGenerateEmbeddings(context)
            } catch (e: Exception) {
                e.printStackTrace()
                _semanticModelState.value = ModelState.Error(e.message ?: "Download failed")
            }
        }
    }

    fun deleteSemanticModel(context: Context) {
        viewModelScope.launch {
            favoritesRepository.setSemanticSearchEnabled(false)
            searchEngine?.close()
            searchEngine = null
            _semanticModelState.value = ModelState.NotDownloaded
            wallpaperEmbeddings.clear()
            
            val localFile = File(context.filesDir, "universal_sentence_encoder.tflite")
            if (localFile.exists()) {
                localFile.delete()
            }
        }
    }

    fun setSemanticSearchEnabled(context: Context, enabled: Boolean) {
        viewModelScope.launch {
            favoritesRepository.setSemanticSearchEnabled(enabled)
            if (enabled) {
                val localFile = File(context.filesDir, "universal_sentence_encoder.tflite")
                if (localFile.exists()) {
                    initSearchEngineAndGenerateEmbeddings(context)
                } else {
                    downloadSemanticModel(context)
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
