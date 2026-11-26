package com.shadowstudiolabs.newyear2027.domain

/**
 * Bento composition for a 3-column grid.
 *
 * Rows are built from three repeating patterns:
 *   A: [1, 1, 1]   - three portrait tiles
 *   B: [2, 1]      - one wide landscape tile + one portrait tile
 *   C: [1, 2]      - one portrait tile + one wide landscape tile
 *
 * A 1-span tile uses 3:4 and a 2-span tile uses 3:2, so every tile in a row has
 * the same pixel height and the grid stays perfectly aligned.
 */
data class BentoTile(val span: Int, val aspectRatio: Float)

object BentoLayout {
    const val COLUMNS = 3

    private const val PORTRAIT_RATIO = 0.75f
    private const val WIDE_RATIO = 1.5f

    fun tilesFor(count: Int): List<BentoTile> {
        val result = ArrayList<BentoTile>(count)
        var index = 0
        var row = 0
        while (index < count) {
            val remaining = count - index
            val spans = when {
                remaining == 1 -> intArrayOf(1)
                remaining == 2 -> intArrayOf(1, 2)
                else -> when (row % 3) {
                    0 -> intArrayOf(1, 1, 1)
                    1 -> intArrayOf(2, 1)
                    else -> intArrayOf(1, 2)
                }
            }
            spans.forEach { span ->
                result += BentoTile(
                    span = span,
                    aspectRatio = if (span == 2) WIDE_RATIO else PORTRAIT_RATIO
                )
            }
            index += spans.size
            row++
        }
        return result
    }

    fun tileFor(itemIndex: Int, count: Int): BentoTile =
        tilesFor(count).getOrElse(itemIndex) { BentoTile(1, PORTRAIT_RATIO) }
}
