package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.CounterDisplayMode
import com.example.data.model.VcrSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.vcrDataStore: DataStore<Preferences> by preferencesDataStore(name = "viewer_vcr_prefs")

class VcrPreferences(private val context: Context) {
    private object Keys {
        val CRT_SCANLINES = booleanPreferencesKey("crt_scanlines")
        val OSD_ENABLED = booleanPreferencesKey("osd_enabled")
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
        val AUTO_LOAD_BROWSER = booleanPreferencesKey("auto_load_browser")
        val JOG_STEP_SECONDS = intPreferencesKey("jog_step_seconds")
        val COUNTER_MODE = stringPreferencesKey("counter_mode")
    }

    val settingsFlow: Flow<VcrSettings> = context.vcrDataStore.data.map { prefs ->
        val modeName = prefs[Keys.COUNTER_MODE] ?: CounterDisplayMode.ELAPSED.name
        val counterMode = runCatching { CounterDisplayMode.valueOf(modeName) }
            .getOrDefault(CounterDisplayMode.ELAPSED)
        VcrSettings(
            crtScanlinesEnabled = prefs[Keys.CRT_SCANLINES] ?: true,
            osdEnabled = prefs[Keys.OSD_ENABLED] ?: true,
            hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true,
            autoLoadFromBrowser = prefs[Keys.AUTO_LOAD_BROWSER] ?: false,
            jogStepSeconds = prefs[Keys.JOG_STEP_SECONDS] ?: 1,
            counterMode = counterMode
        )
    }

    suspend fun setCrtScanlines(enabled: Boolean) {
        context.vcrDataStore.edit { it[Keys.CRT_SCANLINES] = enabled }
    }

    suspend fun setOsdEnabled(enabled: Boolean) {
        context.vcrDataStore.edit { it[Keys.OSD_ENABLED] = enabled }
    }

    suspend fun setHapticsEnabled(enabled: Boolean) {
        context.vcrDataStore.edit { it[Keys.HAPTICS_ENABLED] = enabled }
    }

    suspend fun setAutoLoadFromBrowser(enabled: Boolean) {
        context.vcrDataStore.edit { it[Keys.AUTO_LOAD_BROWSER] = enabled }
    }

    suspend fun setJogStepSeconds(seconds: Int) {
        context.vcrDataStore.edit { it[Keys.JOG_STEP_SECONDS] = seconds.coerceIn(1, 10) }
    }

    suspend fun setCounterMode(mode: CounterDisplayMode) {
        context.vcrDataStore.edit { it[Keys.COUNTER_MODE] = mode.name }
    }
}
