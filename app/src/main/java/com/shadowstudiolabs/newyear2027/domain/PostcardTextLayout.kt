package com.shadowstudiolabs.newyear2027.domain

/**
 * Geometry for the postcard message. Every dimension is proportional to the
 * image width, so a 1440 px preview and a 4000 px export look identical.
 */
data class TextMetrics(val height: Int, val maxLineWidth: Float)

object PostcardTextLayout {
    const val HORIZONTAL_MARGIN_FRACTION = 0.08f
    const val VERTICAL_MARGIN_FRACTION = 0.14f
    const val INITIAL_SIZE_FRACTION = 0.076f
    const val MIN_SIZE_FRACTION = 0.024f
    const val LINE_SPACING_MULTIPLIER = 1.12f
    private const val SHRINK_FACTOR = 0.94f
    private const val MAX_ITERATIONS = 40

    fun maxTextWidth(imageWidth: Int): Float =
        imageWidth * (1f - 2f * HORIZONTAL_MARGIN_FRACTION)

    fun maxTextHeight(imageHeight: Int): Float =
        imageHeight * (1f - 2f * VERTICAL_MARGIN_FRACTION)

    fun initialTextSize(imageWidth: Int): Float = imageWidth * INITIAL_SIZE_FRACTION

    fun minTextSize(imageWidth: Int): Float = imageWidth * MIN_SIZE_FRACTION

    /**
     * Shrinks the font until the wrapped block fits both the available width
     * and height. The minimum size guarantees a usable message even for very
     * long text; the renderer additionally clips to the safe area.
     */
    fun fitTextSize(
        imageWidth: Int,
        imageHeight: Int,
        measure: (Float) -> TextMetrics
    ): Float {
        val maxWidth = maxTextWidth(imageWidth)
        val maxHeight = maxTextHeight(imageHeight)
        val minimum = minTextSize(imageWidth)
        var size = initialTextSize(imageWidth)
        var iterations = 0
        while (size > minimum && iterations < MAX_ITERATIONS) {
            val metrics = measure(size)
            val fits = metrics.height <= maxHeight && metrics.maxLineWidth <= maxWidth + 0.5f
            if (fits) return size
            size *= SHRINK_FACTOR
            iterations++
        }
        return minimum.coerceAtMost(initialTextSize(imageWidth))
    }

    fun centeredOffset(containerSize: Int, contentSize: Float): Float =
        (containerSize - contentSize) / 2f

    fun centeredOffset(containerSize: Int, contentSize: Int): Float =
        (containerSize - contentSize) / 2f
}
