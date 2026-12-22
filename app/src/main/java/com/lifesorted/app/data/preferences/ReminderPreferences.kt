package com.lifesorted.app.data.preferences

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

class ReminderPreferences(private val context: Context) {

    private val remindersEnabledKey = booleanPreferencesKey("billing_reminders_enabled")
    private val lastNotifiedCycleKey = stringPreferencesKey("last_notified_milk_cycle")
    private val notifiedDueKeysKey = stringSetPreferencesKey("notified_personal_due_keys")

    val remindersEnabled: Flow<Boolean> = context.lifeSortedDataStore.data.map { prefs ->
        prefs[remindersEnabledKey] ?: true
    }

    suspend fun isRemindersEnabled(): Boolean = remindersEnabled.first()

    suspend fun setRemindersEnabled(enabled: Boolean) {
        context.lifeSortedDataStore.edit { prefs ->
            prefs[remindersEnabledKey] = enabled
        }
    }

    suspend fun getLastNotifiedCycleKey(): String? =
        context.lifeSortedDataStore.data.map { it[lastNotifiedCycleKey] }.first()

    suspend fun setLastNotifiedCycleKey(cycleKey: String) {
        context.lifeSortedDataStore.edit { prefs ->
            prefs[lastNotifiedCycleKey] = cycleKey
        }
    }

    suspend fun getNotifiedDueKeys(): Set<String> =
        context.lifeSortedDataStore.data.map { it[notifiedDueKeysKey] ?: emptySet() }.first()

    suspend fun addNotifiedDueKeys(newKeys: Collection<String>) {
        if (newKeys.isEmpty()) return
        context.lifeSortedDataStore.edit { prefs ->
            val current = prefs[notifiedDueKeysKey] ?: emptySet()
            // Keep the most recent 200 keys so preferences stay tiny indefinitely
            val merged = (current + newKeys).toList().takeLast(200).toSet()
            prefs[notifiedDueKeysKey] = merged
        }
    }

    suspend fun clearNotifiedDueKeys() {
        context.lifeSortedDataStore.edit { prefs ->
            prefs.remove(notifiedDueKeysKey)
            prefs.remove(lastNotifiedCycleKey)
        }
    }
}
