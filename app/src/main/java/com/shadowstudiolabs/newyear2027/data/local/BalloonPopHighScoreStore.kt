package com.shadowstudiolabs.newyear2027.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import com.shadowstudiolabs.newyear2027.ui.games.BalloonBadge

private val Context.balloonPopDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "new_year_2027_balloon_pop"
)

class BalloonPopHighScoreStore(private val context: Context) {

    private val highScoreKey = intPreferencesKey("high_score")
    private val badgesKey = stringSetPreferencesKey("acquired_badges")

    val highScore: Flow<Int> = context.balloonPopDataStore.data
        .map { preferences -> preferences[highScoreKey] ?: 0 }

    val acquiredBadges: Flow<Set<String>> = context.balloonPopDataStore.data
        .map { preferences -> preferences[badgesKey] ?: emptySet() }

    suspend fun recordIfHigher(score: Int): Int {
        var bestScore = 0
        context.balloonPopDataStore.edit { preferences ->
            val savedScore = preferences[highScoreKey] ?: 0
            bestScore = maxOf(savedScore, score)
            if (bestScore != savedScore) {
                preferences[highScoreKey] = bestScore
            }
        }
        return bestScore
    }

    suspend fun unlockBadgesForScore(score: Int): Set<String> {
        var newlyUnlocked = emptySet<String>()
        context.balloonPopDataStore.edit { preferences ->
            val acquired = preferences[badgesKey] ?: emptySet()
            newlyUnlocked = BalloonBadge.entries
                .asSequence()
                .filter { score >= it.minimumScore && it.id !in acquired }
                .map(BalloonBadge::id)
                .toSet()
            if (newlyUnlocked.isNotEmpty()) {
                preferences[badgesKey] = acquired + newlyUnlocked
            }
        }
        return newlyUnlocked
    }
}
