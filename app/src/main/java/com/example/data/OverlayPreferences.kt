package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.overlayDataStore: DataStore<Preferences> by preferencesDataStore(name = "pulsedeck_overlay_prefs")

data class OverlaySettings(
    val defaultOpacity: Float = 0.85f,
    val autoMinimizeOnLaunch: Boolean = true,
    val hapticFeedbackEnabled: Boolean = true,
    val showTelemetryHud: Boolean = true,
    val rememberPillPosition: Boolean = true,
    val pillX: Int = 24,
    val pillY: Int = 220,
    val activeProfileId: String = "preset_minecraft_native",
    val activePackageName: String? = null
)

class OverlayPreferences(private val context: Context) {

    private object Keys {
        val DEFAULT_OPACITY = floatPreferencesKey("default_opacity")
        val AUTO_MINIMIZE = booleanPreferencesKey("auto_minimize")
        val HAPTIC_FEEDBACK = booleanPreferencesKey("haptic_feedback")
        val SHOW_TELEMETRY = booleanPreferencesKey("show_telemetry")
        val REMEMBER_PILL_POS = booleanPreferencesKey("remember_pill_pos")
        val PILL_X = intPreferencesKey("pill_x")
        val PILL_Y = intPreferencesKey("pill_y")
        val ACTIVE_PROFILE_ID = stringPreferencesKey("active_profile_id")
        val ACTIVE_PACKAGE_NAME = stringPreferencesKey("active_package_name")
    }

    val settings: Flow<OverlaySettings> = context.overlayDataStore.data.map { prefs ->
        OverlaySettings(
            defaultOpacity = prefs[Keys.DEFAULT_OPACITY] ?: 0.85f,
            autoMinimizeOnLaunch = prefs[Keys.AUTO_MINIMIZE] ?: true,
            hapticFeedbackEnabled = prefs[Keys.HAPTIC_FEEDBACK] ?: true,
            showTelemetryHud = prefs[Keys.SHOW_TELEMETRY] ?: true,
            rememberPillPosition = prefs[Keys.REMEMBER_PILL_POS] ?: true,
            pillX = prefs[Keys.PILL_X] ?: 24,
            pillY = prefs[Keys.PILL_Y] ?: 220,
            activeProfileId = prefs[Keys.ACTIVE_PROFILE_ID] ?: "preset_minecraft_native",
            activePackageName = prefs[Keys.ACTIVE_PACKAGE_NAME]
        )
    }

    suspend fun setDefaultOpacity(opacity: Float) {
        context.overlayDataStore.edit { it[Keys.DEFAULT_OPACITY] = opacity.coerceIn(0.2f, 1.0f) }
    }

    suspend fun setAutoMinimizeOnLaunch(enabled: Boolean) {
        context.overlayDataStore.edit { it[Keys.AUTO_MINIMIZE] = enabled }
    }

    suspend fun setHapticFeedback(enabled: Boolean) {
        context.overlayDataStore.edit { it[Keys.HAPTIC_FEEDBACK] = enabled }
    }

    suspend fun setShowTelemetryHud(enabled: Boolean) {
        context.overlayDataStore.edit { it[Keys.SHOW_TELEMETRY] = enabled }
    }

    suspend fun setRememberPillPosition(enabled: Boolean) {
        context.overlayDataStore.edit { it[Keys.REMEMBER_PILL_POS] = enabled }
    }

    suspend fun savePillPosition(x: Int, y: Int) {
        context.overlayDataStore.edit {
            it[Keys.PILL_X] = x
            it[Keys.PILL_Y] = y
        }
    }

    suspend fun setActiveOverlayContext(profileId: String, packageName: String?) {
        context.overlayDataStore.edit {
            it[Keys.ACTIVE_PROFILE_ID] = profileId
            if (packageName != null) {
                it[Keys.ACTIVE_PACKAGE_NAME] = packageName
            } else {
                it.remove(Keys.ACTIVE_PACKAGE_NAME)
            }
        }
    }
}
