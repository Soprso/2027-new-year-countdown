package com.shadowstudiolabs.newyear2027.domain

/**
 * The four visual identities offered by the app. Each theme owns one bundled
 * background and one bundled soundtrack, so switching themes never needs a
 * network request.
 */
enum class AppTheme(
    val storageKey: String,
    val backgroundAsset: String,
    val musicAsset: String
) {
    ROYAL_CHOCOLATE(
        storageKey = "royal_chocolate",
        backgroundAsset = "backgrounds/1.jpg",
        musicAsset = "sound/background/1.mp3"
    ),
    CHRISTMAS_ELEGANCE(
        storageKey = "christmas_elegance",
        backgroundAsset = "backgrounds/2.jpg",
        musicAsset = "sound/background/2.mp3"
    ),
    WINTER_FROST(
        storageKey = "winter_frost",
        backgroundAsset = "backgrounds/3.jpg",
        musicAsset = "sound/background/3.mp3"
    ),
    PINK_BLOSSOM(
        storageKey = "pink_blossom",
        backgroundAsset = "backgrounds/4.jpg",
        musicAsset = "sound/background/4.mp3"
    );

    companion object {
        val DEFAULT = ROYAL_CHOCOLATE

        fun fromKey(key: String?): AppTheme =
            entries.firstOrNull { it.storageKey == key } ?: DEFAULT
    }
}
