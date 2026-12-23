package com.notayan.wallwidgy.ui.theme

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import java.util.Calendar

enum class AppIconOption(
    val id: String,
    val label: String,
    val subtitle: String,
    val aliasClassName: String
) {
    Og(
        id = "og",
        label = "OG",
        subtitle = "Classic",
        aliasClassName = "com.notayan.wallwidgy.MainActivityOg"
    ),
    Winter(
        id = "winter",
        label = "Winter",
        subtitle = "Snowwy",
        aliasClassName = "com.notayan.wallwidgy.MainActivityWinter"
    ),
    Neo(
        id = "neo",
        label = "Neo",
        subtitle = "Cutie",
        aliasClassName = "com.notayan.wallwidgy.MainActivityNeo"
    )
}

object AppIconManager {
    private const val PREFS_NAME = "app_icon_prefs"
    private const val KEY_USER_SELECTED_ICON = "user_selected_icon"

    fun isWinterSeason(calendar: Calendar = Calendar.getInstance()): Boolean {
        return when (calendar.get(Calendar.MONTH)) {
            Calendar.DECEMBER, Calendar.JANUARY, Calendar.FEBRUARY -> true
            else -> false
        }
    }

    fun getSeasonalDefaultIcon(calendar: Calendar = Calendar.getInstance()): AppIconOption {
        return if (isWinterSeason(calendar)) AppIconOption.Winter else AppIconOption.Og
    }

    fun hasUserSelectedIcon(context: Context): Boolean {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.contains(KEY_USER_SELECTED_ICON)
    }

    fun getCurrentIcon(context: Context): AppIconOption {
        val pm = context.packageManager
        val pkg = context.packageName
        AppIconOption.entries.forEach { option ->
            val component = ComponentName(pkg, option.aliasClassName)
            val state = pm.getComponentEnabledSetting(component)
            if (state == PackageManager.COMPONENT_ENABLED_STATE_ENABLED) {
                return option
            }
        }
        return getSeasonalDefaultIcon()
    }

    /**
     * Keeps the launcher icon aligned with the seasonal default (Winter in Dec–Feb, OG otherwise)
     * unless the user has explicitly picked an icon in Settings.
     */
    fun syncSeasonalDefaultIfUnset(context: Context) {
        if (hasUserSelectedIcon(context)) return
        val expected = getSeasonalDefaultIcon()
        if (getEnabledAliasOrNull(context) != expected) {
            applyAlias(context, expected)
        }
    }

    fun setAppIcon(context: Context, target: AppIconOption) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_USER_SELECTED_ICON, target.id)
            .apply()
        applyAlias(context, target)
    }

    private fun getEnabledAliasOrNull(context: Context): AppIconOption? {
        val pm = context.packageManager
        val pkg = context.packageName
        return AppIconOption.entries.firstOrNull { option ->
            val state = pm.getComponentEnabledSetting(ComponentName(pkg, option.aliasClassName))
            state == PackageManager.COMPONENT_ENABLED_STATE_ENABLED
        }
    }

    private fun applyAlias(context: Context, target: AppIconOption) {
        val pm = context.packageManager
        val pkg = context.packageName
        // Enable the target alias first so there is never a moment with zero launcher entries.
        pm.setComponentEnabledSetting(
            ComponentName(pkg, target.aliasClassName),
            PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
            PackageManager.DONT_KILL_APP
        )
        AppIconOption.entries
            .filter { it != target }
            .forEach { other ->
                pm.setComponentEnabledSetting(
                    ComponentName(pkg, other.aliasClassName),
                    PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                    PackageManager.DONT_KILL_APP
                )
            }
    }
}
