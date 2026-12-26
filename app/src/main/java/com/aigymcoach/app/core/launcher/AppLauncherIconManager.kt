package com.aigymcoach.app.core.launcher

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import com.aigymcoach.app.domain.model.AppThemeMode

/**
 * Safely switches launcher icon and app name via <activity-alias> components.
 * Strict order: ALWAYS enable the target alias FIRST, then disable the old alias
 * so the launcher icon never disappears.
 */
class AppLauncherIconManager(private val context: Context) {

    private val brutalAlias = ComponentName(context, "com.aigymcoach.app.BrutalGymLauncherAlias")
    private val animeAlias = ComponentName(context, "com.aigymcoach.app.AnimeKawaiiLauncherAlias")

    @Volatile
    private var pendingMode: AppThemeMode? = null

    fun scheduleDeferredApply(mode: AppThemeMode) {
        pendingMode = mode
    }

    fun applyPendingIfAny(): Boolean {
        val target = pendingMode ?: return false
        pendingMode = null
        return applyIcon(target)
    }

    fun clearPending() {
        pendingMode = null
    }

    fun applyIcon(mode: AppThemeMode): Boolean {
        val pm = context.packageManager
        val enableTarget = when (mode) {
            AppThemeMode.BRUTAL_GYM -> brutalAlias
            AppThemeMode.ANIME_KAWAII -> animeAlias
        }
        val disableOld = when (mode) {
            AppThemeMode.BRUTAL_GYM -> animeAlias
            AppThemeMode.ANIME_KAWAII -> brutalAlias
        }

        val currentTargetState = pm.getComponentEnabledSetting(enableTarget)
        val currentOldState = pm.getComponentEnabledSetting(disableOld)

        val targetAlreadyEnabled = currentTargetState == PackageManager.COMPONENT_ENABLED_STATE_ENABLED ||
            (mode == AppThemeMode.BRUTAL_GYM && currentTargetState == PackageManager.COMPONENT_ENABLED_STATE_DEFAULT)
        val oldAlreadyDisabled = currentOldState == PackageManager.COMPONENT_ENABLED_STATE_DISABLED

        if (targetAlreadyEnabled && oldAlreadyDisabled) {
            return false
        }

        // Step 1: Enable new alias FIRST
        pm.setComponentEnabledSetting(
            enableTarget,
            PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
            PackageManager.DONT_KILL_APP,
        )

        // Step 2: Disable old alias ONLY AFTER new alias is enabled
        pm.setComponentEnabledSetting(
            disableOld,
            PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
            PackageManager.DONT_KILL_APP,
        )
        return true
    }

    fun detectCurrentMode(): AppThemeMode {
        val pm = context.packageManager
        val animeState = pm.getComponentEnabledSetting(animeAlias)
        return if (animeState == PackageManager.COMPONENT_ENABLED_STATE_ENABLED) {
            AppThemeMode.ANIME_KAWAII
        } else {
            AppThemeMode.BRUTAL_GYM
        }
    }
}
