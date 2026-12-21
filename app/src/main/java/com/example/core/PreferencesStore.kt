package com.example.core

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "pulso_prefs")

data class LocalPrefs(
    val themeMode: ThemeMode = ThemeMode.DARK,
    val useDynamicColor: Boolean = false,
    val language: AppLanguage = AppLanguage.ES,
    val biometricLockEnabled: Boolean = false,
)

class PreferencesStore(private val context: Context) {
    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val DYNAMIC_COLOR = booleanPreferencesKey("dynamic_color")
        val LANGUAGE = stringPreferencesKey("language")
        val BIOMETRIC_LOCK = booleanPreferencesKey("biometric_lock")
    }

    val prefsFlow: Flow<LocalPrefs> = context.dataStore.data.map { p ->
        val modeRaw = p[Keys.THEME_MODE] ?: ThemeMode.DARK.name
        val langRaw = p[Keys.LANGUAGE] ?: AppLanguage.ES.code
        LocalPrefs(
            themeMode = ThemeMode.entries.firstOrNull { it.name == modeRaw } ?: ThemeMode.DARK,
            useDynamicColor = p[Keys.DYNAMIC_COLOR] ?: false,
            language = AppLanguage.entries.firstOrNull { it.code == langRaw } ?: AppLanguage.ES,
            biometricLockEnabled = p[Keys.BIOMETRIC_LOCK] ?: false,
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setDynamicColor(enabled: Boolean) {
        context.dataStore.edit { it[Keys.DYNAMIC_COLOR] = enabled }
    }

    suspend fun setLanguage(lang: AppLanguage) {
        context.dataStore.edit { it[Keys.LANGUAGE] = lang.code }
    }

    suspend fun setBiometricLock(enabled: Boolean) {
        context.dataStore.edit { it[Keys.BIOMETRIC_LOCK] = enabled }
    }
}
