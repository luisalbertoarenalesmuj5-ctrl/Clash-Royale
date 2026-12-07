package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore by preferencesDataStore(name = "clash_royale_settings")

data class GameSettings(
    val soundEffects: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val showArenaGrid: Boolean = true,
    val highFrameRate: Boolean = true
)

class SettingsRepository(private val context: Context) {
    private val keySound = booleanPreferencesKey("sound_effects")
    private val keyHaptics = booleanPreferencesKey("haptics_enabled")
    private val keyGrid = booleanPreferencesKey("show_arena_grid")
    private val keyFps = booleanPreferencesKey("high_fps")

    val settingsFlow: Flow<GameSettings> = context.settingsDataStore.data.map { prefs ->
        GameSettings(
            soundEffects = prefs[keySound] ?: true,
            hapticsEnabled = prefs[keyHaptics] ?: true,
            showArenaGrid = prefs[keyGrid] ?: true,
            highFrameRate = prefs[keyFps] ?: true
        )
    }

    suspend fun setSoundEffects(enabled: Boolean) {
        context.settingsDataStore.edit { it[keySound] = enabled }
    }

    suspend fun setHapticsEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { it[keyHaptics] = enabled }
    }

    suspend fun setShowArenaGrid(enabled: Boolean) {
        context.settingsDataStore.edit { it[keyGrid] = enabled }
    }

    suspend fun setHighFrameRate(enabled: Boolean) {
        context.settingsDataStore.edit { it[keyFps] = enabled }
    }
}
