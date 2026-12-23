package com.notayan.wallwidgy.ui.theme

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager

enum class AppIconOption(
    val id: String,
    val label: String,
    val subtitle: String,
    val aliasClassName: String
) {
    Og(
        id = "og",
        label = "OG",
        subtitle = "Default · lime mark",
        aliasClassName = "com.notayan.wallwidgy.MainActivityOg"
    ),
    Neo(
        id = "neo",
        label = "Neo",
        subtitle = "Card mascot",
        aliasClassName = "com.notayan.wallwidgy.MainActivityNeo"
    )
}

object AppIconManager {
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
        return AppIconOption.Og
    }

    fun setAppIcon(context: Context, target: AppIconOption) {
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
