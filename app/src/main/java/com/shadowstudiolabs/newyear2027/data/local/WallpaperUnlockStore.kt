package com.shadowstudiolabs.newyear2027.data.local

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.wallpaperDataStore by preferencesDataStore("new_year_2027_wallpapers")

/**
 * Persists the wallpapers the user has unlocked with a rewarded ad.
 *
 * Tokens are stable filenames (or the historical numeric id for the original
 * `1.jpg`-style wallpapers), so appending new images or changing the display
 * order never remaps an existing unlock. Free wallpapers are never stored.
 */
class WallpaperUnlockStore(private val context: Context) {

    private val unlockedKey = stringSetPreferencesKey("unlocked_wallpapers")

    val unlockedTokens: Flow<Set<String>> =
        context.wallpaperDataStore.data.map { preferences ->
            (preferences[unlockedKey] ?: emptySet()).filter { it.isNotBlank() }.toSet()
        }

    suspend fun unlock(token: String) {
        if (token.isBlank()) return
        context.wallpaperDataStore.edit { preferences ->
            val current = preferences[unlockedKey] ?: emptySet()
            preferences[unlockedKey] = current + token
        }
    }
}
