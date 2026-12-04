package com.shadowstudiolabs.newyear2027.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.santaRunDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "new_year_2027_santa_run"
)

class SantaRunHighScoreStore(private val context: Context) {
    private val highScoreKey = intPreferencesKey("high_score")
    private val legacyClearedKey = booleanPreferencesKey("high_score_legacy_cleared")

    val highScore: Flow<Int> = context.santaRunDataStore.data.map {
        it[highScoreKey] ?: 0
    }

    suspend fun recordIfHigher(score: Int): Int {
        var best = 0
        context.santaRunDataStore.edit { preferences ->
            val saved = preferences[highScoreKey] ?: 0
            best = maxOf(saved, score)
            if (best != saved) preferences[highScoreKey] = best
        }
        return best
    }

    /**
     * One-time migration: early builds recorded an inflated best score (121)
     * under a mis-tuned simulation. Exactly once per device (guarded by
     * [legacyClearedKey]) this removes ONLY this game's [highScoreKey] from
     * this game's DataStore file — no other mini-game stores, app settings,
     * or DataStore values are touched. Later calls are a no-op.
     */
    suspend fun clearLegacyHighScoreOnce() {
        context.santaRunDataStore.edit { prefs ->
            if (prefs[legacyClearedKey] != true) {
                prefs.remove(highScoreKey)
                prefs[legacyClearedKey] = true
            }
        }
    }
}
