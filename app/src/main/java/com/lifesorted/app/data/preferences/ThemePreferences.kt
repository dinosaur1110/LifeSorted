package com.lifesorted.app.data.preferences

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.lifesorted.app.domain.settings.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class ThemePreferences(private val context: Context) {

    private val themeModeKey = stringPreferencesKey("theme_mode")

    val themeMode: Flow<ThemeMode> = context.lifeSortedDataStore.data.map { prefs ->
        val raw = prefs[themeModeKey]
        runCatching { if (raw != null) ThemeMode.valueOf(raw) else ThemeMode.SYSTEM }
            .getOrDefault(ThemeMode.SYSTEM)
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.lifeSortedDataStore.edit { prefs ->
            prefs[themeModeKey] = mode.name
        }
    }
}
