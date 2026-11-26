package com.shadowstudiolabs.newyear2027.data.model

/**
 * A bundled postcard. [id] is the stable three-digit identifier derived from
 * the filename (card_001.webp -> "001"), [order] is the display position, and
 * free/locked is derived from [PostcardPolicy] so it can never drift out of
 * sync with the grid.
 */
data class Postcard(
    val id: String,
    val fileName: String,
    val order: Int,
    val isFree: Boolean
) {
    val assetPath: String get() = "cards/$fileName"
    val displayNumber: String get() = order.toString().padStart(2, '0')
}

object PostcardPolicy {
    const val TOTAL_CARDS = 50
    const val FREE_CARDS = 5

    fun isFree(order: Int): Boolean = order in 1..FREE_CARDS

    fun isLockedByDefault(order: Int): Boolean = order > FREE_CARDS

    /** Sanitises persisted ids so malformed DataStore values can never grant access. */
    fun sanitizeId(raw: String): String? {
        val trimmed = raw.trim()
        return trimmed.takeIf { it.matches(Regex("""\d{3}""")) }
    }
}
