package com.lifesorted.app.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStore

/**
 * Single shared DataStore instance for the entire process.
 */
internal val Context.lifeSortedDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "lifesorted_preferences"
)
