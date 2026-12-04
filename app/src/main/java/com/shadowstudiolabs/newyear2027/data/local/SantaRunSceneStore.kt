package com.shadowstudiolabs.newyear2027.data.local

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.santaRunSceneDataStore by preferencesDataStore("new_year_2027_santa_run_scene")

class SantaRunSceneStore(private val context: Context) {
    private val sceneKey = intPreferencesKey("selected_scene")
    private val unlockedKey = stringSetPreferencesKey("unlocked_scenes")

    val selectedScene: Flow<Int> = context.santaRunSceneDataStore.data.map {
        (it[sceneKey] ?: 0).coerceIn(0, 3)
    }

    /**
     * The set of scene ids the user has permanently unlocked through a
     * rewarded ad. Scene 0 is free and is never stored here.
     */
    val unlockedSceneIds: Flow<Set<Int>> =
        context.santaRunSceneDataStore.data.map { preferences ->
            (preferences[unlockedKey] ?: emptySet())
                .mapNotNull { raw -> raw.toIntOrNull() }
                .toSet()
        }

    suspend fun save(scene: Int) {
        context.santaRunSceneDataStore.edit { it[sceneKey] = scene.coerceIn(0, 3) }
    }

    /**
     * Permanently unlocks a single scene for this installation. Only the
     * paid scenes (1..3) can ever be recorded; the free scene and anything
     * out of range are ignored, so one ad can never unlock every scene.
     */
    suspend fun unlockScene(id: Int) {
        val safeId = id.takeIf { it in 1..3 } ?: return
        val token = safeId.toString()
        context.santaRunSceneDataStore.edit { preferences ->
            val current = preferences[unlockedKey] ?: emptySet()
            preferences[unlockedKey] = current + token
        }
    }
}
