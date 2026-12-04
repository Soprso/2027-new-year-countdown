package com.shadowstudiolabs.newyear2027.domain

import android.graphics.Bitmap
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.text.LineBreaker
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.res.ResourcesCompat
import com.shadowstudiolabs.newyear2027.R
import java.util.concurrent.ConcurrentHashMap

/**
 * Renders the final postcard. The exact same function powers the live preview
 * and the downloaded file, so what the user sees is what gets saved.
 *
 * The source bitmap is never modified. Output keeps the source dimensions and
 * aspect ratio.
 */
class PostcardRenderer(private val context: android.content.Context) {

    private val typefaceCache = ConcurrentHashMap<PostcardFont, Typeface>()

    fun typefaceFor(font: PostcardFont): Typeface =
        typefaceCache.getOrPut(font) {
            ResourcesCompat.getFont(context, font.fontRes) ?: fallbackTypeface(font)
        }

    fun render(source: Bitmap, message: String, style: PostcardTextStyle): Bitmap {
        val output = source.copy(Bitmap.Config.ARGB_8888, true)
            ?: throw IllegalStateException("Unable to allocate postcard bitmap")

        val text = message.trimEnd()
        if (text.isBlank()) return output

        val width = output.width
        val height = output.height
        val maxWidth = PostcardTextLayout.maxTextWidth(width)
        val maxHeight = PostcardTextLayout.maxTextHeight(height)
        if (maxWidth <= 1f || maxHeight <= 1f) return output

        val typeface = typefaceFor(style.font)
        val backgroundLuminance = ImageLuminance.centerLuminance(source)
        val textLuminance = TextContrast.relativeLuminance(style.colorArgb)
        val scrimNeeded = TextContrast.contrastRatio(textLuminance, backgroundLuminance) < 3.0

        fun buildLayout(textSize: Float): StaticLayout {
            val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = style.colorArgb
                this.typeface = typeface
                this.textSize = textSize
                isSubpixelText = true
                isLinearText = true
                val shadowColor = if (textLuminance < 0.35) 0x66FFFFFF else 0xB3000000.toInt()
                setShadowLayer(
                    (textSize * 0.20f).coerceAtLeast(2f),
                    0f,
                    (textSize * 0.055f).coerceAtLeast(1f),
                    shadowColor
                )
            }
            return StaticLayout.Builder
                .obtain(text, 0, text.length, paint, maxWidth.toInt().coerceAtLeast(1))
                .setAlignment(Layout.Alignment.ALIGN_CENTER)
                .setLineSpacing(0f, PostcardTextLayout.LINE_SPACING_MULTIPLIER)
                .setIncludePad(false)
                .setBreakStrategy(LineBreaker.BREAK_STRATEGY_HIGH_QUALITY)
                .setHyphenationFrequency(Layout.HYPHENATION_FREQUENCY_NONE)
                .build()
        }

        fun metrics(size: Float): TextMetrics {
            val layout = buildLayout(size)
            var widest = 0f
            for (line in 0 until layout.lineCount) {
                widest = maxOf(widest, layout.getLineWidth(line))
            }
            return TextMetrics(height = layout.height, maxLineWidth = widest)
        }

        val textSize = PostcardTextLayout.fitTextSize(width, height, ::metrics)
        val layout = buildLayout(textSize)
        val x = PostcardTextLayout.centeredOffset(width, maxWidth)
        val y = PostcardTextLayout.centeredOffset(height, layout.height)

        val canvas = Canvas(output)
        if (scrimNeeded) {
            drawSoftScrim(canvas, x, y, maxWidth, layout.height, textSize, textLuminance)
        }

        canvas.save()
        val clipPad = textSize * 0.7f
        canvas.clipRect(
            x - clipPad,
            y - clipPad,
            x + maxWidth + clipPad,
            y + layout.height + clipPad
        )
        canvas.translate(x, y)
        layout.draw(canvas)
        canvas.restore()

        return output
    }

    private fun drawSoftScrim(
        canvas: Canvas,
        x: Float,
        y: Float,
        width: Float,
        height: Int,
        textSize: Float,
        textLuminance: Double
    ) {
        val scrimColor = if (textLuminance < 0.35) 0x77FFFFFF else 0x88000000.toInt()
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = scrimColor
            maskFilter = BlurMaskFilter(textSize * 0.85f, BlurMaskFilter.Blur.NORMAL)
        }
        val padX = textSize * 0.55f
        val padY = textSize * 0.45f
        val rect = RectF(
            x - padX,
            y - padY,
            x + width + padX,
            y + height + padY
        )
        val radius = textSize * 0.45f
        canvas.drawRoundRect(rect, radius, radius, paint)
    }

    private fun fallbackTypeface(font: PostcardFont): Typeface = when (font) {
        PostcardFont.ELEGANT_SERIF -> Typeface.SERIF
        PostcardFont.MODERN_SANS -> Typeface.SANS_SERIF
        PostcardFont.HANDWRITTEN -> Typeface.create("cursive", Typeface.NORMAL)
        PostcardFont.PLAYFUL -> Typeface.create("sans-serif-rounded", Typeface.BOLD)
        PostcardFont.CLASSIC -> Typeface.SERIF
    }
}

object ImageLuminance {
    /** Average relative luminance of the central 70% of the image. */
    fun centerLuminance(bitmap: Bitmap): Double {
        val cropWidth = (bitmap.width * 0.7f).toInt().coerceAtLeast(1)
        val cropHeight = (bitmap.height * 0.7f).toInt().coerceAtLeast(1)
        val left = ((bitmap.width - cropWidth) / 2).coerceAtLeast(0)
        val top = ((bitmap.height - cropHeight) / 2).coerceAtLeast(0)

        var sample: Bitmap? = null
        var crop: Bitmap? = null
        return try {
            crop = Bitmap.createBitmap(bitmap, left, top, cropWidth, cropHeight)
            sample = Bitmap.createScaledBitmap(crop, 32, 32, true)
            val pixels = IntArray(32 * 32)
            sample.getPixels(pixels, 0, 32, 0, 0, 32, 32)
            pixels.sumOf { TextContrast.relativeLuminance(it) } / pixels.size
        } catch (_: Throwable) {
            0.5
        } finally {
            if (sample !== crop && sample !== bitmap) sample?.recycle()
            if (crop !== bitmap) crop?.recycle()
        }
    }
}
