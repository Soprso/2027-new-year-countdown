package com.shadowstudiolabs.newyear2027.ui.games

import androidx.annotation.StringRes
import com.shadowstudiolabs.newyear2027.R

enum class BalloonBadge(
    val id: String,
    val minimumScore: Int,
    @StringRes val nameRes: Int,
    val imageRes: Int
) {
    HITTER("balloon_hitter", 25, R.string.balloon_badge_hitter, R.drawable.badge_balloon_hitter),
    SMASHER("balloon_smasher", 40, R.string.balloon_badge_smasher, R.drawable.badge_balloon_smasher),
    MASTER("balloon_master", 50, R.string.balloon_badge_master, R.drawable.badge_balloon_master),
    LORD("balloon_lord", 75, R.string.balloon_badge_lord, R.drawable.badge_balloon_lord),
    GOD("balloon_god", 100, R.string.balloon_badge_god, R.drawable.badge_balloon_god);

    companion object {
        fun fromId(id: String): BalloonBadge? = entries.firstOrNull { it.id == id }
    }
}
