package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "amar_dokan_prefs")

class AppPreferences(private val context: Context) {
    private val keyLang = stringPreferencesKey("language")
    private val keyTheme = stringPreferencesKey("theme_mode")
    private val keyGuideDismissed = booleanPreferencesKey("guide_dismissed_v1")

    val language: Flow<AppLang> = context.dataStore.data.map { prefs ->
        val raw = prefs[keyLang] ?: AppLang.BN.code
        AppLang.entries.firstOrNull { it.code == raw } ?: AppLang.BN
    }

    val themeMode: Flow<ThemeMode> = context.dataStore.data.map { prefs ->
        val raw = prefs[keyTheme] ?: ThemeMode.LIGHT.name
        ThemeMode.entries.firstOrNull { it.name == raw } ?: ThemeMode.LIGHT
    }

    val guideDismissed: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[keyGuideDismissed] ?: false
    }

    suspend fun setLanguage(lang: AppLang) {
        context.dataStore.edit { it[keyLang] = lang.code }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[keyTheme] = mode.name }
    }

    suspend fun setGuideDismissed(dismissed: Boolean) {
        context.dataStore.edit { it[keyGuideDismissed] = dismissed }
    }
}
