package com.lifesorted.app.data.preferences

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.lifesorted.app.domain.settings.ModulePreferencesModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

class ModulePreferences(private val context: Context) {

    private val billsEnabledKey = booleanPreferencesKey("module_bills_enabled")
    private val duesEnabledKey = booleanPreferencesKey("module_dues_enabled")
    private val dailyEnabledKey = booleanPreferencesKey("module_daily_enabled")
    private val dailyNameKey = stringPreferencesKey("daily_essential_name")
    private val dailyUnitKey = stringPreferencesKey("daily_essential_unit")
    private val legacyLabelSyncedKey = booleanPreferencesKey("daily_legacy_label_synced_v3")

    val modulePreferences: Flow<ModulePreferencesModel> =
        context.lifeSortedDataStore.data.map { prefs ->
            ModulePreferencesModel(
                isBillsEnabled = prefs[billsEnabledKey] ?: true,
                isDuesEnabled = prefs[duesEnabledKey] ?: true,
                isDailyEnabled = prefs[dailyEnabledKey] ?: true,
                dailyItemName = prefs[dailyNameKey]
                    ?.takeIf { it.isNotBlank() }
                    ?: ModulePreferencesModel.DEFAULT_DAILY_ITEM_NAME,
                dailyItemUnit = prefs[dailyUnitKey]
                    ?.takeIf { it.isNotBlank() }
                    ?: ModulePreferencesModel.DEFAULT_DAILY_ITEM_UNIT
            )
        }

    suspend fun getSnapshot(): ModulePreferencesModel = modulePreferences.first()

    suspend fun setBillsEnabled(enabled: Boolean) {
        context.lifeSortedDataStore.edit { it[billsEnabledKey] = enabled }
    }

    suspend fun setDuesEnabled(enabled: Boolean) {
        context.lifeSortedDataStore.edit { it[duesEnabledKey] = enabled }
    }

    suspend fun setDailyEnabled(enabled: Boolean) {
        context.lifeSortedDataStore.edit { it[dailyEnabledKey] = enabled }
    }

    suspend fun setDailyItemLabel(name: String, unit: String) {
        val cleanName = name.trim().ifEmpty { ModulePreferencesModel.DEFAULT_DAILY_ITEM_NAME }
        val cleanUnit = unit.trim().ifEmpty { ModulePreferencesModel.DEFAULT_DAILY_ITEM_UNIT }
        context.lifeSortedDataStore.edit { prefs ->
            prefs[dailyNameKey] = cleanName
            prefs[dailyUnitKey] = cleanUnit
        }
    }

    suspend fun isLegacyLabelSynced(): Boolean =
        context.lifeSortedDataStore.data.map { it[legacyLabelSyncedKey] ?: false }.first()

    suspend fun markLegacyLabelSynced() {
        context.lifeSortedDataStore.edit { it[legacyLabelSyncedKey] = true }
    }
}
