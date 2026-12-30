package com.notayan.wallwidgy.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "favorites")

data class RotationSnapshot(
    val enabled: Boolean,
    val mode: String,
    val value: String,
    val target: String,
    val separateScreens: Boolean = false,
    val lockCategory: String = "",
    val order: String = "shuffle",
    val wifiOnly: Boolean = false,
    val chargingOnly: Boolean = false,
    val showNotification: Boolean = true,
    val folderUri: String = "",
    val lockFolderUri: String = "",
    val lastFile: String?,
    val lastLockFile: String? = null,
    val defaultIndexEnabled: Boolean,
    val customIndices: Set<String>,
    val enabledCustomIndices: Set<String>,
    val favorites: Set<String>
)

class FavoritesRepository(val context: Context) {
    private val FAVORITES_KEY = stringSetPreferencesKey("favorites_list")
    private val DEFAULT_INDEX_ENABLED_KEY = booleanPreferencesKey("default_index_enabled")
    private val CUSTOM_INDICES_KEY = stringSetPreferencesKey("custom_indices")
    private val ENABLED_CUSTOM_INDICES_KEY = stringSetPreferencesKey("enabled_custom_indices")
    private val FROSTED_GLASS_ENABLED_KEY = booleanPreferencesKey("frosted_glass_enabled")
    private val USE_SYSTEM_FONT_KEY = booleanPreferencesKey("use_system_font")
    private val MONET_ENABLED_KEY = booleanPreferencesKey("monet_enabled")
    private val CUSTOM_ACCENT_COLOR_KEY = androidx.datastore.preferences.core.intPreferencesKey("custom_accent_color")
    private val RECENT_COLORS_KEY = androidx.datastore.preferences.core.stringPreferencesKey("recent_colors_csv")
    private val ROTATION_ENABLED_KEY = booleanPreferencesKey("rotation_enabled")
    private val ROTATION_MODE_KEY = androidx.datastore.preferences.core.stringPreferencesKey("rotation_mode")
    private val ROTATION_VALUE_KEY = androidx.datastore.preferences.core.stringPreferencesKey("rotation_value")
    private val ROTATION_DURATION_KEY = androidx.datastore.preferences.core.intPreferencesKey("rotation_duration")
    private val ROTATION_TARGET_KEY = androidx.datastore.preferences.core.stringPreferencesKey("rotation_target")
    private val ROTATION_SEPARATE_SCREENS_KEY = booleanPreferencesKey("rotation_separate_screens")
    private val ROTATION_LOCK_CATEGORY_KEY = androidx.datastore.preferences.core.stringPreferencesKey("rotation_lock_category")
    private val ROTATION_ORDER_KEY = androidx.datastore.preferences.core.stringPreferencesKey("rotation_order")
    private val ROTATION_WIFI_ONLY_KEY = booleanPreferencesKey("rotation_wifi_only")
    private val ROTATION_CHARGING_ONLY_KEY = booleanPreferencesKey("rotation_charging_only")
    private val ROTATION_SHOW_NOTIFICATION_KEY = booleanPreferencesKey("rotation_show_notification")
    private val ROTATION_FOLDER_URI_KEY = androidx.datastore.preferences.core.stringPreferencesKey("rotation_folder_uri")
    private val ROTATION_LOCK_FOLDER_URI_KEY = androidx.datastore.preferences.core.stringPreferencesKey("rotation_lock_folder_uri")
    private val ROTATION_LAST_TIME_KEY = androidx.datastore.preferences.core.longPreferencesKey("rotation_last_time")
    private val ROTATION_LAST_FILE_KEY = androidx.datastore.preferences.core.stringPreferencesKey("rotation_last_file")
    private val ROTATION_LAST_LOCK_FILE_KEY = androidx.datastore.preferences.core.stringPreferencesKey("rotation_last_lock_file")
    private val ROTATION_LAST_ERROR_KEY = androidx.datastore.preferences.core.stringPreferencesKey("rotation_last_error")
    private val EXCLUDED_KEYWORDS_KEY = androidx.datastore.preferences.core.stringPreferencesKey("excluded_keywords")
    private val HERO_HEADER_ENABLED_KEY = booleanPreferencesKey("hero_header_enabled")
    private val AUTO_HD_LOAD_ENABLED_KEY = booleanPreferencesKey("auto_hd_load_enabled")
    private val SETTINGS_HINT_SEEN_KEY = booleanPreferencesKey("settings_hint_seen")
    private val SKIPPED_UPDATE_VERSION_KEY = androidx.datastore.preferences.core.stringPreferencesKey("skipped_update_version")
    private val DOH_MODE_KEY = androidx.datastore.preferences.core.stringPreferencesKey("doh_mode")
    private val MATCH_CACHE_HOME_ID_KEY = androidx.datastore.preferences.core.intPreferencesKey("match_cache_v2_home_id")
    private val MATCH_CACHE_HOME_FILE_KEY = androidx.datastore.preferences.core.stringPreferencesKey("match_cache_v2_home_file")
    private val MATCH_CACHE_LOCK_ID_KEY = androidx.datastore.preferences.core.intPreferencesKey("match_cache_v2_lock_id")
    private val MATCH_CACHE_LOCK_FILE_KEY = androidx.datastore.preferences.core.stringPreferencesKey("match_cache_v2_lock_file")
    private val GEMINI_MODEL_KEY = androidx.datastore.preferences.core.stringPreferencesKey("gemini_vision_model")

    val favorites: Flow<Set<String>> = context.dataStore.data
        .map { preferences ->
            preferences[FAVORITES_KEY] ?: emptySet()
        }
        .distinctUntilChanged()

    val defaultIndexEnabled: Flow<Boolean> = context.dataStore.data
        .map { preferences ->
            preferences[DEFAULT_INDEX_ENABLED_KEY] ?: true
        }
        .distinctUntilChanged()

    val customIndices: Flow<Set<String>> = context.dataStore.data
        .map { preferences ->
            preferences[CUSTOM_INDICES_KEY] ?: emptySet()
        }
        .distinctUntilChanged()

    val enabledCustomIndices: Flow<Set<String>> = context.dataStore.data
        .map { preferences ->
            preferences[ENABLED_CUSTOM_INDICES_KEY] ?: emptySet()
        }
        .distinctUntilChanged()

    val frostedGlassEnabled: Flow<Boolean> = context.dataStore.data
        .map { preferences -> preferences[FROSTED_GLASS_ENABLED_KEY] ?: false }
        .distinctUntilChanged()

    val useSystemFont: Flow<Boolean> = context.dataStore.data
        .map { preferences -> preferences[USE_SYSTEM_FONT_KEY] ?: true }
        .distinctUntilChanged()

    val monetEnabled: Flow<Boolean> = context.dataStore.data
        .map { preferences ->
            preferences[MONET_ENABLED_KEY] ?: true
        }
        .distinctUntilChanged()

    val customAccentColor: Flow<Int> = context.dataStore.data
        .map { preferences ->
            preferences[CUSTOM_ACCENT_COLOR_KEY] ?: 0xFF4C663B.toInt()
        }
        .distinctUntilChanged()

    val recentColors: Flow<List<Int>> = context.dataStore.data
        .map { preferences ->
            val csv = preferences[RECENT_COLORS_KEY] ?: "0xFF4C663B,0xFF2196F3,0xFFE91E63,0xFF9C27B0,0xFFFF9800"
            csv.split(",")
                .mapNotNull { it.trim().substringAfter("0x").toLongOrNull(16)?.toInt() }
        }
        .distinctUntilChanged()

    val rotationEnabled: Flow<Boolean> = context.dataStore.data
        .map { preferences ->
            preferences[ROTATION_ENABLED_KEY] ?: false
        }
        .distinctUntilChanged()

    val rotationMode: Flow<String> = context.dataStore.data
        .map { preferences ->
            preferences[ROTATION_MODE_KEY] ?: "random"
        }
        .distinctUntilChanged()

    val rotationValue: Flow<String> = context.dataStore.data
        .map { preferences ->
            preferences[ROTATION_VALUE_KEY] ?: ""
        }
        .distinctUntilChanged()

    val rotationDuration: Flow<Int> = context.dataStore.data
        .map { preferences ->
            preferences[ROTATION_DURATION_KEY] ?: 24
        }
        .distinctUntilChanged()

    val rotationTarget: Flow<String> = context.dataStore.data
        .map { preferences ->
            preferences[ROTATION_TARGET_KEY] ?: "both"
        }
        .distinctUntilChanged()

    val rotationSeparateScreens: Flow<Boolean> = context.dataStore.data
        .map { preferences ->
            preferences[ROTATION_SEPARATE_SCREENS_KEY] ?: false
        }
        .distinctUntilChanged()

    val rotationLockCategory: Flow<String> = context.dataStore.data
        .map { preferences ->
            preferences[ROTATION_LOCK_CATEGORY_KEY] ?: ""
        }
        .distinctUntilChanged()

    val rotationLastTime: Flow<Long> = context.dataStore.data
        .map { preferences ->
            preferences[ROTATION_LAST_TIME_KEY] ?: 0L
        }
        .distinctUntilChanged()

    val rotationLastFile: Flow<String?> = context.dataStore.data
        .map { preferences ->
            preferences[ROTATION_LAST_FILE_KEY]
        }
        .distinctUntilChanged()

    val rotationLastLockFile: Flow<String?> = context.dataStore.data
        .map { preferences ->
            preferences[ROTATION_LAST_LOCK_FILE_KEY]
        }
        .distinctUntilChanged()

    val rotationLastError: Flow<String?> = context.dataStore.data
        .map { preferences ->
            preferences[ROTATION_LAST_ERROR_KEY]
        }
        .distinctUntilChanged()

    val rotationOrder: Flow<String> = context.dataStore.data
        .map { preferences ->
            preferences[ROTATION_ORDER_KEY] ?: "shuffle"
        }
        .distinctUntilChanged()

    val rotationWifiOnly: Flow<Boolean> = context.dataStore.data
        .map { preferences ->
            preferences[ROTATION_WIFI_ONLY_KEY] ?: false
        }
        .distinctUntilChanged()

    val rotationChargingOnly: Flow<Boolean> = context.dataStore.data
        .map { preferences ->
            preferences[ROTATION_CHARGING_ONLY_KEY] ?: false
        }
        .distinctUntilChanged()

    val rotationShowNotification: Flow<Boolean> = context.dataStore.data
        .map { preferences ->
            preferences[ROTATION_SHOW_NOTIFICATION_KEY] ?: true
        }
        .distinctUntilChanged()

    val rotationFolderUri: Flow<String> = context.dataStore.data
        .map { preferences ->
            preferences[ROTATION_FOLDER_URI_KEY] ?: ""
        }
        .distinctUntilChanged()

    val rotationLockFolderUri: Flow<String> = context.dataStore.data
        .map { preferences ->
            preferences[ROTATION_LOCK_FOLDER_URI_KEY] ?: ""
        }
        .distinctUntilChanged()

    val excludedKeywordsRaw: Flow<String> = context.dataStore.data
        .map { preferences ->
            preferences[EXCLUDED_KEYWORDS_KEY] ?: ""
        }
        .distinctUntilChanged()

    val heroHeaderEnabled: Flow<Boolean> = context.dataStore.data
        .map { preferences ->
            preferences[HERO_HEADER_ENABLED_KEY] ?: true
        }
        .distinctUntilChanged()

    val autoHdLoadEnabled: Flow<Boolean> = context.dataStore.data
        .map { preferences ->
            preferences[AUTO_HD_LOAD_ENABLED_KEY] ?: true
        }
        .distinctUntilChanged()

    val settingsHintSeen: Flow<Boolean> = context.dataStore.data
        .map { preferences ->
            preferences[SETTINGS_HINT_SEEN_KEY] ?: false
        }
        .distinctUntilChanged()

    val skippedUpdateVersion: Flow<String?> = context.dataStore.data
        .map { preferences ->
            preferences[SKIPPED_UPDATE_VERSION_KEY]
        }
        .distinctUntilChanged()

    val dohMode: Flow<String> = context.dataStore.data
        .map { preferences ->
            preferences[DOH_MODE_KEY] ?: "auto"
        }
        .distinctUntilChanged()

    val geminiModel: Flow<String> = context.dataStore.data
        .map { preferences ->
            preferences[GEMINI_MODEL_KEY] ?: "gemini-3.5-flash"
        }
        .distinctUntilChanged()

    suspend fun toggleFavorite(fileName: String): Boolean {
        var isNowFavorite = false
        context.dataStore.edit { preferences ->
            val current = preferences[FAVORITES_KEY] ?: emptySet()
            if (current.contains(fileName)) {
                preferences[FAVORITES_KEY] = current - fileName
                isNowFavorite = false
            } else {
                preferences[FAVORITES_KEY] = current + fileName
                isNowFavorite = true
            }
        }
        return isNowFavorite
    }

    suspend fun replaceFavorites(fileNames: Set<String>) {
        context.dataStore.edit { preferences ->
            preferences[FAVORITES_KEY] = fileNames
        }
    }

    suspend fun removeFavorites(fileNames: Set<String>) {
        context.dataStore.edit { preferences ->
            val current = preferences[FAVORITES_KEY] ?: emptySet()
            preferences[FAVORITES_KEY] = current - fileNames
        }
    }

    suspend fun saveIndexSettings(defaultEnabled: Boolean, custom: Set<String>, enabledCustom: Set<String>) {
        context.dataStore.edit { preferences ->
            preferences[DEFAULT_INDEX_ENABLED_KEY] = defaultEnabled
            preferences[CUSTOM_INDICES_KEY] = custom
            preferences[ENABLED_CUSTOM_INDICES_KEY] = enabledCustom
        }
    }

    suspend fun setFrostedGlassEnabled(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[FROSTED_GLASS_ENABLED_KEY] = enabled
        }
    }

    suspend fun setUseSystemFont(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[USE_SYSTEM_FONT_KEY] = enabled
        }
    }

    suspend fun setMonetEnabled(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[MONET_ENABLED_KEY] = enabled
        }
    }

    suspend fun setCustomAccentColor(color: Int) {
        context.dataStore.edit { preferences ->
            preferences[CUSTOM_ACCENT_COLOR_KEY] = color
            
            // Add to recent colors list
            val csv = preferences[RECENT_COLORS_KEY] ?: "0xFF4C663B,0xFF2196F3,0xFFE91E63,0xFF9C27B0,0xFFFF9800"
            val list = csv.split(",").map { it.trim() }.toMutableList()
            
            val hexString = "0x" + Integer.toHexString(color).uppercase()
            list.remove(hexString) // Remove if already exists to push it to the top
            list.add(0, hexString) // Add at start
            
            // Keep maximum 5 recent colors
            val updatedList = list.take(5)
            preferences[RECENT_COLORS_KEY] = updatedList.joinToString(",")
        }
    }

    suspend fun setRotationEnabled(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[ROTATION_ENABLED_KEY] = enabled
        }
    }

    suspend fun setRotationMode(mode: String) {
        context.dataStore.edit { preferences ->
            preferences[ROTATION_MODE_KEY] = mode
        }
    }

    suspend fun setRotationValue(value: String) {
        context.dataStore.edit { preferences ->
            preferences[ROTATION_VALUE_KEY] = value
        }
    }

    suspend fun setRotationDuration(duration: Int) {
        context.dataStore.edit { preferences ->
            preferences[ROTATION_DURATION_KEY] = duration
        }
    }

    suspend fun setRotationTarget(target: String) {
        context.dataStore.edit { preferences ->
            preferences[ROTATION_TARGET_KEY] = target
        }
    }

    suspend fun setRotationSeparateScreens(separate: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[ROTATION_SEPARATE_SCREENS_KEY] = separate
        }
    }

    suspend fun setRotationLockCategory(category: String) {
        context.dataStore.edit { preferences ->
            preferences[ROTATION_LOCK_CATEGORY_KEY] = category
        }
    }

    suspend fun setRotationOrder(order: String) {
        context.dataStore.edit { preferences ->
            preferences[ROTATION_ORDER_KEY] = order
        }
    }

    suspend fun setRotationWifiOnly(wifiOnly: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[ROTATION_WIFI_ONLY_KEY] = wifiOnly
        }
    }

    suspend fun setRotationChargingOnly(chargingOnly: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[ROTATION_CHARGING_ONLY_KEY] = chargingOnly
        }
    }

    suspend fun setRotationShowNotification(showNotification: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[ROTATION_SHOW_NOTIFICATION_KEY] = showNotification
        }
    }

    suspend fun setRotationFolderUri(uri: String) {
        context.dataStore.edit { preferences ->
            preferences[ROTATION_FOLDER_URI_KEY] = uri
        }
    }

    suspend fun setRotationLockFolderUri(uri: String) {
        context.dataStore.edit { preferences ->
            preferences[ROTATION_LOCK_FOLDER_URI_KEY] = uri
        }
    }

    suspend fun setRotationLastTime(
        time: Long,
        fileName: String? = null,
        lockFileName: String? = null
    ) {
        context.dataStore.edit { preferences ->
            preferences[ROTATION_LAST_TIME_KEY] = time
            preferences.remove(ROTATION_LAST_ERROR_KEY)
            if (fileName != null) {
                preferences[ROTATION_LAST_FILE_KEY] = fileName
            }
            if (lockFileName != null) {
                preferences[ROTATION_LAST_LOCK_FILE_KEY] = lockFileName
            }
        }
    }

    suspend fun setRotationLastError(message: String?) {
        context.dataStore.edit { preferences ->
            if (message.isNullOrBlank()) {
                preferences.remove(ROTATION_LAST_ERROR_KEY)
            } else {
                preferences[ROTATION_LAST_ERROR_KEY] = message
            }
        }
    }

    suspend fun setLastAppliedPreview(
        homeKey: String? = null,
        lockKey: String? = null
    ) {
        context.dataStore.edit { preferences ->
            if (!homeKey.isNullOrBlank()) {
                preferences[ROTATION_LAST_FILE_KEY] = homeKey
            }
            if (!lockKey.isNullOrBlank()) {
                preferences[ROTATION_LAST_LOCK_FILE_KEY] = lockKey
            }
        }
    }

    suspend fun getRotationSnapshot(): RotationSnapshot {
        val preferences = context.dataStore.data.first()
        return RotationSnapshot(
            enabled = preferences[ROTATION_ENABLED_KEY] ?: false,
            mode = preferences[ROTATION_MODE_KEY] ?: "random",
            value = preferences[ROTATION_VALUE_KEY] ?: "",
            target = preferences[ROTATION_TARGET_KEY] ?: "both",
            separateScreens = preferences[ROTATION_SEPARATE_SCREENS_KEY] ?: false,
            lockCategory = preferences[ROTATION_LOCK_CATEGORY_KEY] ?: "",
            order = preferences[ROTATION_ORDER_KEY] ?: "shuffle",
            wifiOnly = preferences[ROTATION_WIFI_ONLY_KEY] ?: false,
            chargingOnly = preferences[ROTATION_CHARGING_ONLY_KEY] ?: false,
            showNotification = preferences[ROTATION_SHOW_NOTIFICATION_KEY] ?: true,
            folderUri = preferences[ROTATION_FOLDER_URI_KEY] ?: "",
            lockFolderUri = preferences[ROTATION_LOCK_FOLDER_URI_KEY] ?: "",
            lastFile = preferences[ROTATION_LAST_FILE_KEY],
            lastLockFile = preferences[ROTATION_LAST_LOCK_FILE_KEY],
            defaultIndexEnabled = preferences[DEFAULT_INDEX_ENABLED_KEY] ?: true,
            customIndices = preferences[CUSTOM_INDICES_KEY] ?: emptySet(),
            enabledCustomIndices = preferences[ENABLED_CUSTOM_INDICES_KEY] ?: emptySet(),
            favorites = preferences[FAVORITES_KEY] ?: emptySet()
        )
    }

    suspend fun setExcludedKeywordsRaw(raw: String) {
        context.dataStore.edit { preferences ->
            val cleaned = raw.trim()
            if (cleaned.isEmpty()) {
                preferences.remove(EXCLUDED_KEYWORDS_KEY)
            } else {
                preferences[EXCLUDED_KEYWORDS_KEY] = cleaned
            }
        }
    }

    suspend fun setHeroHeaderEnabled(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[HERO_HEADER_ENABLED_KEY] = enabled
        }
    }

    suspend fun setAutoHdLoadEnabled(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[AUTO_HD_LOAD_ENABLED_KEY] = enabled
        }
    }

    suspend fun setSettingsHintSeen(seen: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[SETTINGS_HINT_SEEN_KEY] = seen
        }
    }

    suspend fun setSkippedUpdateVersion(version: String?) {
        context.dataStore.edit { preferences ->
            if (version.isNullOrBlank()) {
                preferences.remove(SKIPPED_UPDATE_VERSION_KEY)
            } else {
                preferences[SKIPPED_UPDATE_VERSION_KEY] = version
            }
        }
    }

    suspend fun setDohMode(mode: String) {
        context.dataStore.edit { preferences ->
            preferences[DOH_MODE_KEY] = mode
        }
    }

    suspend fun getCachedScreenMatch(isLock: Boolean, wallpaperId: Int): String? {
        if (wallpaperId < 0) return null
        val preferences = context.dataStore.data.first()
        val idKey = if (isLock) MATCH_CACHE_LOCK_ID_KEY else MATCH_CACHE_HOME_ID_KEY
        val fileKey = if (isLock) MATCH_CACHE_LOCK_FILE_KEY else MATCH_CACHE_HOME_FILE_KEY
        return if (preferences[idKey] == wallpaperId) {
            preferences[fileKey]?.takeIf { it.isNotBlank() }
        } else {
            null
        }
    }

    suspend fun saveCachedScreenMatch(isLock: Boolean, wallpaperId: Int, fileName: String) {
        if (wallpaperId < 0 || fileName.isBlank()) return
        context.dataStore.edit { preferences ->
            val idKey = if (isLock) MATCH_CACHE_LOCK_ID_KEY else MATCH_CACHE_HOME_ID_KEY
            val fileKey = if (isLock) MATCH_CACHE_LOCK_FILE_KEY else MATCH_CACHE_HOME_FILE_KEY
            preferences[idKey] = wallpaperId
            preferences[fileKey] = fileName
        }
    }

    suspend fun setGeminiModel(model: String) {
        context.dataStore.edit { preferences ->
            val cleaned = model.trim().ifEmpty { "gemini-3.5-flash" }
            preferences[GEMINI_MODEL_KEY] = cleaned
        }
    }
}
