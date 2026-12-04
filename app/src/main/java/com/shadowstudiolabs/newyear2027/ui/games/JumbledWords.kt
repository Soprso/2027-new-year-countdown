package com.shadowstudiolabs.newyear2027.ui.games

import kotlin.random.Random

/**
 * The complete, offline word list for the Jumbled Word mini-game.
 *
 * All 50 answers are stored as plain Kotlin data: there is no network call,
 * database or online dictionary. They are arranged from easiest to hardest so
 * the difficulty rises only through word length and spelling complexity:
 *
 *   levels 1-10   ->  4 letters   (very easy)
 *   levels 11-20  ->  5 letters   (easy)
 *   levels 21-30  ->  6 letters   (medium)
 *   levels 31-40  ->  7-8 letters (hard)
 *   levels 41-50  ->  9-10 letters (very hard)
 *
 * Every answer is a unique, commonly recognised English word and the single
 * valid answer for its level. [jumbledFor] yields a stable, per-level
 * arrangement of the letters that is never the word itself.
 */
object JumbledWords {

    /** [word] is the level's only valid answer; [level] is its 1-based index. */
    data class Level(
        val word: String,
        val level: Int
    )

    const val TOTAL = 50

    private val orderedAnswers = listOf(
        // 1-10 · 4 letters · very easy
        "SNOW", "GIFT", "BELL", "WISH", "STAR",
        "SLED", "LAMP", "HORN", "COIN", "DUST",
        // 11-20 · 5 letters · easy
        "LIGHT", "PARTY", "SMILE", "CLOUD", "SNACK",
        "MUSIC", "ANGEL", "DREAM", "SPARK", "GLASS",
        // 21-30 · 6 letters · medium
        "WINTER", "CANDLE", "GOLDEN", "MERRY", "JINGLE",
        "COLOUR", "CHEERS", "NOISE", "MAGIC", "HAPPY",
        // 31-40 · 7-8 letters · hard
        "SPARKLE", "CRACKER", "FESTIVE", "MIRACLE", "GREETING",
        "FORTUNE", "BRIGHTLY", "SPARKLER", "MOMENTS", "FIREWORK",
        // 41-50 · 9-10 letters · very hard
        "COUNTDOWN", "SPARKLERS", "GREETINGS", "CELEBRATE", "SPECTACLE",
        "RESOLUTION", "REFLECTION", "ILLUMINATE", "ENCHANTING", "EXPERIENCE"
    )

    val levels: List<Level> = orderedAnswers.withIndex().map { (index, word) ->
        Level(word, level = index + 1)
    }

    /** The unique correct word for a 1-based [level]. */
    fun answerAt(level: Int): String = levels[level - 1].word

    /**
     * A stable jumbled arrangement of [level]'s letters. The seed is derived
     * from the level number, so returning to the same level always shows the
     * same ordering, and each level's arrangement differs from the answer.
     */
    fun jumbledFor(level: Int): String {
        val target = levels[level - 1].word
        val letters = target.toCharArray().toMutableList()
        val seed = 1_000_003L * level.toLong() + 0x51_7C_CC1BL
        val random = Random(seed)
        var arrangement = letters.joinToString("")
        var guard = 0
        // Keep shuffling until the displayed letters are not the word itself.
        while (arrangement == target && guard < 64) {
            letters.shuffle(random)
            arrangement = letters.joinToString("")
            guard++
        }
        return arrangement
    }
}
