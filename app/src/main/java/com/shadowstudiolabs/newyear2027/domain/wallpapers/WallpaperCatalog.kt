package com.shadowstudiolabs.newyear2027.domain.wallpapers

import android.content.Context
import java.util.Locale

/**
 * One bundled wallpaper discovered from `assets/wallpapers/`.
 *
 * [file] is the actual asset filename and is also the stable persistence key
 * for files that are not purely numeric, so adding or re-sorting wallpapers can
 * never remap an existing unlock. Numeric files keep their historical id as the
 * token (see [unlockToken]) so progress saved by earlier app versions survives.
 *
 * [sourceFile] records the original filename when an AVIF had to be converted
 * to a decodable JPEG for API 29/30; the untouched original stays in
 * `assets/images/wallpapers/`.
 */
data class WallpaperItem(
    val id: Int,
    val file: String,
    val title: String,
    val mimeType: String,
    val extension: String,
    val sourceFile: String,
    val isFree: Boolean,
    /** Historical numeric id (stem of `1.jpg`, `25.webp`, ...) or null. */
    val legacyId: Int?
) {
    val assetPath: String get() = "${ASSET_DIR}/$file"

    /** Original filename (without extension) used for downloads/shares. */
    val downloadName: String get() = file.substringBeforeLast('.')

    /**
     * Stable DataStore token. Numeric wallpapers resolve to their old id so
     * previously unlocked wallpapers remain unlocked; named wallpapers use the
     * filename, which never changes even when the gallery order changes.
     */
    val unlockToken: String get() = legacyId?.toString() ?: file

    companion object {
        const val FREE_COUNT = 5
        const val ASSET_DIR = "wallpapers"

        val SUPPORTED_EXTENSIONS = setOf("jpg", "jpeg", "png", "webp", "avif")
        val RASTER_EXTENSIONS = setOf("jpg", "jpeg", "png", "webp")
    }
}

/**
 * Builds the gallery inventory by scanning the bundled assets instead of a
 * hardcoded list, so any wallpaper dropped into `assets/wallpapers/` shows up
 * automatically on the next launch.
 *
 * Ordering is deterministic: numeric files first (1, 2, 3, ...), then named
 * files alphabetically. The first [WallpaperItem.FREE_COUNT] items are free and
 * every other item is behind the rewarded-ad wall.
 */
object WallpaperCatalog {

    fun load(context: Context): List<WallpaperItem> {
        val names = runCatching {
            context.assets.list(WallpaperItem.ASSET_DIR)?.toList().orEmpty()
        }.getOrElse { emptyList() }

        // AVIF decodes only on API 31+; when a converted raster sibling exists
        // (e.g. 4.avif + 4.jpg) use the sibling so API 29/30 can render it and
        // the image is never listed twice.
        val byStem = names.groupBy { it.substringBeforeLast('.') }

        val candidates = names.mapNotNull { name ->
            val ext = name.substringAfterLast('.', "").lowercase(Locale.US)
            if (ext !in WallpaperItem.SUPPORTED_EXTENSIONS) return@mapNotNull null
            if (ext == "avif") {
                val stem = name.substringBeforeLast('.')
                val hasRasterSibling = byStem[stem].orEmpty().any { sibling ->
                    sibling != name && sibling.substringAfterLast('.', "")
                        .lowercase(Locale.US) in WallpaperItem.RASTER_EXTENSIONS
                }
                if (hasRasterSibling) return@mapNotNull null
            }
            name
        }.distinct()

        val ordered = candidates
            .map { name ->
                val stem = name.substringBeforeLast('.')
                name to stem.toIntOrNull()?.takeIf { it > 0 }
            }
            .sortedWith(
                compareBy<Pair<String, Int?>> { it.second == null }
                    .thenBy { it.second ?: Int.MAX_VALUE }
                    .thenBy { it.first.lowercase(Locale.US) }
            )

        return ordered.mapIndexed { index, (file, legacyId) ->
            val ext = file.substringAfterLast('.', "").lowercase(Locale.US)
            val stem = file.substringBeforeLast('.')
            WallpaperItem(
                id = legacyId ?: -(index + 1),
                file = file,
                title = CURATED_TITLES[file] ?: prettify(stem),
                mimeType = mimeFor(ext),
                extension = ext,
                sourceFile = CONVERTED_SOURCES[stem] ?: file,
                isFree = index < WallpaperItem.FREE_COUNT,
                legacyId = legacyId
            )
        }
    }

    private fun mimeFor(extension: String): String = when (extension) {
        "jpg", "jpeg" -> "image/jpeg"
        "png" -> "image/png"
        "webp" -> "image/webp"
        "avif" -> "image/avif"
        else -> "image/*"
    }

    /** "cute6" -> "Cute 6", "choco_10" -> "Choco 10". */
    private fun prettify(stem: String): String =
        stem
            .replace(Regex("([A-Za-z])(\\d)"), "$1 $2")
            .replace('_', ' ')
            .replace('-', ' ')
            .split(' ')
            .filter { it.isNotBlank() }
            .joinToString(" ") { word ->
                word.replaceFirstChar { char ->
                    if (char.isLowerCase()) char.titlecase(Locale.US) else char.toString()
                }
            }

    private val CONVERTED_SOURCES = mapOf(
        "4" to "4.avif",
        "5" to "5.avif",
        "cute6" to "cute6.avif"
    )

    /** Curated titles for the original collection; new files get a pretty name. */
    private val CURATED_TITLES = mapOf(
        "1.jpg" to "Sparkler Celebration",
        "2.jpg" to "Golden 2027",
        "3.jpg" to "Red 2027 Type",
        "4.jpg" to "Minimal Red 2027",
        "5.jpg" to "Golden Ribbon 2027",
        "6.jpeg" to "Purple Burst 2027",
        "7.jpg" to "Snowy Village Glow",
        "8.jpg" to "Moonlit Winter Village",
        "9.jpg" to "Christmas Tree Dawn",
        "10.jpg" to "Lavender Snow River",
        "11.jpeg" to "Winter Sunbeam Forest",
        "12.png" to "Golden Autumn Branch",
        "13.jpg" to "Amber Botanical",
        "15.png" to "Soft Pink Note",
        "16.jpg" to "Then When? Script",
        "17.jpeg" to "Be You Always",
        "18.jpg" to "Twilight Mountain Moon",
        "21.jpg" to "Crimson Moon Ronin",
        "22.jpeg" to "Ember Swordsman",
        "23.jpg" to "Tropical Sunset",
        "25.webp" to "Crimson Swing"
    )
}
