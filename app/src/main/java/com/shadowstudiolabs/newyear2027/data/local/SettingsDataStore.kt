package com.shadowstudiolabs.newyear2027.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.shadowstudiolabs.newyear2027.data.model.AppSettings
import com.shadowstudiolabs.newyear2027.data.model.PostcardPolicy
import com.shadowstudiolabs.newyear2027.domain.AppTheme
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "new_year_2027_settings"
)

/**
 * Lightweight local preferences. Only two values exist:
 *  - the music toggle
 *  - the set of postcards unlocked through rewarded ads
 * Nothing is uploaded, and backups are disabled in the manifest.
 */
class SettingsDataStore(private val context: Context) {

    private object Keys {
        val MUSIC_ENABLED = booleanPreferencesKey("music_enabled")
        val UNLOCKED_CARDS = stringSetPreferencesKey("unlocked_cards")
        val THEME = androidx.datastore.preferences.core.stringPreferencesKey("selected_theme")
    }

    val settings: Flow<AppSettings> = context.settingsDataStore.data
        .catch { throwable ->
            if (throwable is IOException) emit(emptyPreferences()) else throw throwable
        }
        .map { preferences ->
            AppSettings(
                musicEnabled = preferences[Keys.MUSIC_ENABLED] ?: true,
                unlockedCardIds = (preferences[Keys.UNLOCKED_CARDS] ?: emptySet())
                    .mapNotNull(PostcardPolicy::sanitizeId)
                    .toSet(),
                theme = AppTheme.fromKey(preferences[Keys.THEME])
            )
        }

    suspend fun setMusicEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.MUSIC_ENABLED] = enabled }
    }

    suspend fun setTheme(theme: AppTheme) {
        context.settingsDataStore.edit { it[Keys.THEME] = theme.storageKey }
    }

    suspend fun unlockCard(cardId: String) {
        val sanitized = PostcardPolicy.sanitizeId(cardId) ?: return
        context.settingsDataStore.edit { preferences ->
            val current = preferences[Keys.UNLOCKED_CARDS] ?: emptySet()
            preferences[Keys.UNLOCKED_CARDS] = current + sanitized
        }
    }
}
