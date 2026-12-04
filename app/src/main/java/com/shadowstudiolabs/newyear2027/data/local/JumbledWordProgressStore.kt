package com.shadowstudiolabs.newyear2027.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.jumbledWordDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "new_year_2027_jumbled_word"
)

/**
 * Persists only the furthest level the player has finished in Jumbled Word.
 * The game resumes from the next unsolved level, so a completed level is never
 * forced to be replayed. No other statistics are kept.
 */
class JumbledWordProgressStore(private val context: Context) {

    private val highestCompletedKey = intPreferencesKey("highest_completed_level")

    val highestCompletedLevel: Flow<Int> = context.jumbledWordDataStore.data
        .map { preferences -> preferences[highestCompletedKey] ?: 0 }

    /** Record [level] as completed without ever lowering a saved value. */
    suspend fun completeLevel(level: Int) {
        context.jumbledWordDataStore.edit { preferences ->
            val current = preferences[highestCompletedKey] ?: 0
            if (level > current) {
                preferences[highestCompletedKey] = level
            }
        }
    }

    /** Clear progress so "Play again" restarts from level 1. */
    suspend fun resetProgress() {
        context.jumbledWordDataStore.edit { preferences ->
            preferences[highestCompletedKey] = 0
        }
    }
}
