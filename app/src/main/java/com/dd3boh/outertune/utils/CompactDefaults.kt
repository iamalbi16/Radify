package com.dd3boh.outertune.utils

import androidx.datastore.core.DataMigration
import androidx.datastore.preferences.core.*
import com.dd3boh.outertune.constants.*

/** Runs before the first settings snapshot, including after a pre-Volt backup restore. */
internal object CompactDefaults : DataMigration<Preferences> {
    private val retired = listOf(UpdateCheckEnabledKey, AutoInstallUpdatesKey, UpdateAvailableKey,
        PollsEnabledKey, AnnouncementsEnabledKey, UsageCountEnabledKey, SettingsCountEnabledKey)
    override suspend fun shouldMigrate(currentData: Preferences) =
        currentData[RadifyThemeKey] == null || retired.any { currentData[it] != false } ||
            currentData[BackgroundCheckHoursKey] != 0
    override suspend fun migrate(currentData: Preferences): Preferences = currentData.toMutablePreferences().apply {
        if (this[RadifyThemeKey] == null) {
            this[RadifyThemeKey] = "Volt"
            this[DarkModeKey] = DarkMode.ON.name
            this[PureBlackKey] = true
            this[DynamicThemeKey] = false
            this[PlayerBackgroundStyleKey] = PlayerBackgroundStyle.FOLLOW_THEME.name
            this[PlayerLiquidGlassKey] = false
        }
        retired.forEach { this[it] = false }
        this[BackgroundCheckHoursKey] = 0
    }.toPreferences()
    override suspend fun cleanUp() = Unit
}
