package com.shadowstudiolabs.newyear2027.ui.games

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.view.Choreographer
import android.view.MotionEvent
import android.view.View

/**
 * The active playfield is a single View so frame animation does not trigger a
 * Compose snapshot/recomposition. The Compose shell still owns the HUD and
 * lifecycle; this view only draws and hit-tests the moving game objects.
 */
class BalloonPopGameView(
    context: Context,
    private val viewModel: BalloonPopViewModel,
    var onPop: (Int) -> Unit
) : View(context) {

    private val choreographer = Choreographer.getInstance()
    private var loopRunning = false
    private var windowVisible = true
    private var windowFocused = true
    private val frameCallback: Choreographer.FrameCallback =
        Choreographer.FrameCallback { frameTimeNanos ->
        if (!loopRunning || !windowVisible || !windowFocused) return@FrameCallback

        viewModel.onFrame(frameTimeNanos)
        invalidate()

        if (viewModel.phase.value == BalloonPhase.Playing) {
            choreographer.postFrameCallback(frameCallback)
        } else {
            loopRunning = false
        }
        }

    private val balloonPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val highlightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.WHITE
        alpha = 165
    }
    private val stringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        strokeWidth = 2f
        style = Paint.Style.STROKE
    }
    private val particlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        strokeWidth = 2f
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val plusOnePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.rgb(57, 211, 83)
        textAlign = Paint.Align.CENTER
        typeface = android.graphics.Typeface.create(
            android.graphics.Typeface.DEFAULT,
            android.graphics.Typeface.BOLD
        )
    }

    init {
        setWillNotDraw(false)
        isClickable = true
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val widthPx = width.toFloat()
        val heightPx = height.toFloat()
        if (widthPx <= 0f || heightPx <= 0f) return

        viewModel.balloons.value.forEach { balloon ->
            val rise = viewModel.balloonYFracAt(balloon) / 100f
            val centerX = viewModel.balloonXFracAt(balloon) * widthPx
            val centerY = (1.04f - rise * 1.2f) * heightPx
            val balloonSize = balloon.sizeDp * resources.displayMetrics.density
            val ovalWidth = balloonSize * 0.78f

            balloonPaint.color = balloon.color.toArgbInt()
            balloonPaint.style = Paint.Style.FILL
            canvas.drawOval(
                centerX - ovalWidth / 2f,
                centerY - balloonSize * 0.43f,
                centerX + ovalWidth / 2f,
                centerY + balloonSize * 0.39f,
                balloonPaint
            )
            canvas.drawCircle(
                centerX - balloonSize * 0.13f,
                centerY - balloonSize * 0.25f,
                balloonSize * 0.055f,
                highlightPaint
            )
            stringPaint.color = balloon.color.toArgbInt()
            canvas.drawLine(
                centerX,
                centerY + balloonSize * 0.39f,
                centerX,
                centerY + balloonSize * 0.52f,
                stringPaint
            )
            canvas.drawCircle(
                centerX,
                centerY + balloonSize * 0.40f,
                balloonSize * 0.045f,
                balloonPaint
            )
        }

        viewModel.pops.value.forEach { pop ->
            val progress = viewModel.popProgress(pop)
            val centerX = pop.xFrac * widthPx
            val centerY = pop.yFrac * heightPx
            val radius = minOf(widthPx, heightPx) * (0.08f + progress * 0.16f)
            val scaleProgress = (progress / 0.32f).coerceIn(0f, 1f)
            val balloonScale = if (scaleProgress < 0.42f) {
                1f + scaleProgress / 0.42f * 0.16f
            } else {
                1.16f * (1f - (scaleProgress - 0.42f) / 0.58f)
            }.coerceAtLeast(0f)
            val alpha = ((1f - scaleProgress) * 255f).toInt()
            balloonPaint.color = pop.color.toArgbInt()
            balloonPaint.alpha = alpha
            canvas.drawOval(
                centerX - minOf(widthPx, heightPx) * 0.16f * balloonScale,
                centerY - minOf(widthPx, heightPx) * 0.22f * balloonScale,
                centerX + minOf(widthPx, heightPx) * 0.16f * balloonScale,
                centerY + minOf(widthPx, heightPx) * 0.22f * balloonScale,
                balloonPaint
            )
            balloonPaint.alpha = 255
            particlePaint.color = pop.color.toArgbInt()
            particlePaint.alpha = ((1f - progress) * 255f).toInt()
            canvas.drawCircle(centerX, centerY, radius, particlePaint)
            PARTICLE_DIRECTIONS.forEach { (dx, dy) ->
                canvas.drawLine(
                    centerX + dx * radius * 0.7f,
                    centerY + dy * radius * 0.7f,
                    centerX + dx * radius * 1.2f,
                    centerY + dy * radius * 1.2f,
                    particlePaint
                )
            }
            plusOnePaint.textSize = 18f * resources.displayMetrics.density
            plusOnePaint.alpha = ((1f - progress) * 255f).toInt()
            canvas.drawText(
                "+1",
                centerX,
                centerY - minOf(widthPx, heightPx) * (0.18f + progress * 0.24f),
                plusOnePaint
            )
        }
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        startLoopIfNeeded()
    }

    override fun onDetachedFromWindow() {
        stopLoop()
        super.onDetachedFromWindow()
    }

    override fun onWindowVisibilityChanged(visibility: Int) {
        super.onWindowVisibilityChanged(visibility)
        windowVisible = visibility == VISIBLE
        if (windowVisible) startLoopIfNeeded() else stopLoop()
    }

    override fun onWindowFocusChanged(hasWindowFocus: Boolean) {
        super.onWindowFocusChanged(hasWindowFocus)
        windowFocused = hasWindowFocus
        if (hasWindowFocus) startLoopIfNeeded() else stopLoop()
    }

    private fun startLoopIfNeeded() {
        if (!isAttachedToWindow ||
            !windowVisible ||
            !windowFocused ||
            viewModel.phase.value != BalloonPhase.Playing ||
            loopRunning
        ) return
        loopRunning = true
        choreographer.postFrameCallback(frameCallback)
    }

    private fun stopLoop() {
        if (!loopRunning) return
        loopRunning = false
        choreographer.removeFrameCallback(frameCallback)
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (event.action != MotionEvent.ACTION_UP) return true
        val density = resources.displayMetrics.density
        val widthPx = width.toFloat()
        val heightPx = height.toFloat()
        val target = viewModel.balloons.value.asReversed().firstOrNull { balloon ->
            val rise = viewModel.balloonYFracAt(balloon) / 100f
            val centerX = viewModel.balloonXFracAt(balloon) * widthPx
            val centerY = (1.04f - rise * 1.2f) * heightPx
            val radius = balloon.sizeDp * density * 0.52f
            val dx = event.x - centerX
            val dy = event.y - centerY
            dx * dx + dy * dy <= radius * radius
        }
        target?.let { onPop(it.id) }
        return true
    }

    private fun androidx.compose.ui.graphics.Color.toArgbInt(): Int =
        android.graphics.Color.argb(
            (alpha * 255f).toInt(),
            (red * 255f).toInt(),
            (green * 255f).toInt(),
            (blue * 255f).toInt()
        )

    private companion object {
        val PARTICLE_DIRECTIONS = arrayOf(
            1f to 0f, 0.707f to 0.707f, 0f to 1f, -0.707f to 0.707f,
            -1f to 0f, -0.707f to -0.707f, 0f to -1f, 0.707f to -0.707f
        )
    }
}
