package com.shadowstudiolabs.newyear2027.ui.games

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.media.AudioAttributes
import android.media.SoundPool
import android.view.Choreographer
import android.view.MotionEvent
import android.view.View
import com.shadowstudiolabs.newyear2027.R

/**
 * The active playfield is a single native View so frame animation does not
 * trigger Compose snapshot/recomposition. The Compose shell owns the HUD and
 * lifecycle; this view draws the parallax scene, obstacles, Santa and snow,
 * and forwards tap input to [SantaRunViewModel].
 *
 * Every sprite is the user-provided artwork. The drawable-nodpi copies are
 * pre-sized to 60% of the authored canvases (still above the character's
 * on-screen pixel height on high-density phones). They are decoded once,
 * kept in memory and drawn into pre-computed destination rectangles. The
 * anchor table is expressed in the original authored coordinates and scaled
 * by [SOURCE_SCALE], so all eight run frames (and the jump/land poses) stay
 * foot-aligned despite the slightly different source canvases.
 */
class SantaRunGameView(
    context: Context,
    private val viewModel: SantaRunViewModel
) : View(context) {

    // ------------------------------------------------------------------
    // Per-asset anchor data (baked from the alpha-bounded character boxes
    // measured on the source art). l/t/r/b are character box edges in
    // source-px; cx is the character centre x in source-px.
    // ------------------------------------------------------------------

    private data class Spec(
        val res: Int,
        val imgW: Int,
        val imgH: Int,
        val l: Int,
        val t: Int,
        val r: Int,
        val b: Int,
        val cx: Float
    ) {
        val charH: Int get() = b - t
    }

    private companion object {
        /** The optimized drawables are the authored art at 60% scale. */
        const val SOURCE_SCALE = 0.6f

        // run frames 1..8 (chronological)
        val RUN_SPECS = arrayOf(
            Spec(R.drawable.santa_run_01, 642, 613, 65, 0, 553, 604, 309f),
            Spec(R.drawable.santa_run_02, 639, 615, 37, 3, 576, 601, 306.5f),
            Spec(R.drawable.santa_run_03, 639, 615, 65, 1, 562, 601, 313.5f),
            Spec(R.drawable.santa_run_04, 639, 615, 65, 3, 554, 608, 309.5f),
            Spec(R.drawable.santa_run_05, 639, 615, 40, 6, 574, 599, 307f),
            Spec(R.drawable.santa_run_06, 639, 615, 64, 2, 558, 612, 311f),
            Spec(R.drawable.santa_run_07, 639, 615, 40, 6, 574, 599, 307f),
            Spec(R.drawable.santa_run_08, 627, 627, 58, 2, 574, 619, 316f)
        )
        // jump chronology: rise -> tucked apex -> extending, then landing crouch
        val JUMP_SPECS = arrayOf(
            Spec(R.drawable.santa_jump_01, 627, 627, 62, 39, 505, 621, 283.5f),
            Spec(R.drawable.santa_jump_02, 627, 627, 56, 4, 562, 559, 309f),
            Spec(R.drawable.santa_jump_03, 627, 627, 64, 1, 551, 562, 307.5f)
        )
        val LAND_SPEC = Spec(R.drawable.santa_land, 627, 627, 69, 3, 566, 595, 317.5f)
        // obstacles: 0 = snowman, 1 = gift box, 2 = Christmas tree
        val OBS_SPECS = arrayOf(
            Spec(R.drawable.obstacle_01, 627, 627, 87, 0, 543, 620, 315f),
            Spec(R.drawable.obstacle_02, 627, 627, 58, 66, 562, 571, 310f),
            Spec(R.drawable.obstacle_03, 627, 627, 52, 2, 571, 625, 311.5f)
        )

        const val RUN_FRAME_MS = 90f      // ~11 fps run cycle (spec: 10-12 fps)
        const val SNOW_FLAKES = 40
        const val GLOW_PAD_FRACTION = 0.12f
        const val SHOW_COLLISION_DEBUG = false
    }

    // ------------------------------------------------------------------
    // Choreographer loop (single callback, delta-time driven via the model)
    // ------------------------------------------------------------------

    private val choreographer = Choreographer.getInstance()
    private var loopRunning = false
    private var windowVisible = true
    private var windowFocused = true
    private var lastRunGeneration = -1
    private var lastJumpGeneration = 0
    private var soundPool: SoundPool? = null
    private var jumpSoundId = 0
    private var jumpSoundReady = false
    private var scoreSoundId = 0
    private var scoreSoundReady = false
    private var scoreSoundCooldownMs = 0f
    private var soundEnabled = true

    /**
     * One long-lived frame callback, active only while a run is live, the view
     * is attached, visible and focused. [loopRunning] guarantees that at most
     * one callback chain exists. Pausing/game-over stops the chain (after one
     * final frozen-frame draw); starting/resuming/replaying posts it again.
     */
    private val frameCallback = object : Choreographer.FrameCallback {
        override fun doFrame(frameTimeNanos: Long) {
            if (!loopRunning || !windowVisible || !windowFocused) return

            val p = viewModel.phase.value
            if (p != SantaRunPhase.Running && p != SantaRunPhase.Jumping) {
                loopRunning = false
                invalidate()
                return
            }

            val aspect = if (height > 0) width.toFloat() / height.toFloat() else 0f
            val deltaMs = viewModel.onFrame(frameTimeNanos, aspect)
            if (deltaMs > 0f) {
                val gen = viewModel.runGeneration
                if (gen != lastRunGeneration) {
                    lastRunGeneration = gen
                    resetVisuals()
                }
                runAccumMs += deltaMs
                advanceScorePopups(deltaMs)
                scoreSoundCooldownMs = (scoreSoundCooldownMs - deltaMs).coerceAtLeast(0f)
                advanceSnow(deltaMs)
                advanceParallax(deltaMs)
                if (viewModel.jumpGeneration != lastJumpGeneration) {
                    lastJumpGeneration = viewModel.jumpGeneration
                    if (viewModel.phase.value == SantaRunPhase.Jumping &&
                        soundEnabled && jumpSoundReady
                    ) {
                        soundPool?.play(jumpSoundId, 1f, 1f, 1, 0, 1f)
                    }
                }
                if (viewModel.scoreEventGeneration != lastScoreEventGeneration) {
                    val eventCount = (viewModel.scoreEventGeneration -
                        lastScoreEventGeneration).coerceIn(1, 4)
                    lastScoreEventGeneration = viewModel.scoreEventGeneration
                    repeat(eventCount) {
                        scorePopups += ScorePopup(
                            0f,
                            SantaRunMetrics.SANTA_ANCHOR_X,
                            viewModel.santaBottomH + SantaRunMetrics.SANTA_CHAR_H + 0.04f
                        )
                        if (scoreSoundCooldownMs <= 0f &&
                            soundEnabled && scoreSoundReady
                        ) {
                            soundPool?.play(scoreSoundId, 0.72f, 0.72f, 1, 0, 1f)
                            scoreSoundCooldownMs = 120f
                        }
                    }
                }
            }

            invalidate()
            val stillPlaying = viewModel.phase.value.let {
                it == SantaRunPhase.Running || it == SantaRunPhase.Jumping
            }
            if (stillPlaying && loopRunning && windowVisible && windowFocused) {
                choreographer.postFrameCallback(this)
            } else {
                loopRunning = false
            }
        }
    }

    /** Play Again / Resume / resize: restart the purely-visual clocks. */
    private fun resetVisuals() {
        runAccumMs = 0f
        scenOffset = 0f
        scorePopups.clear()
        scoreSoundCooldownMs = 0f
        lastScoreEventGeneration = viewModel.scoreEventGeneration
        initSnow(width.toFloat(), height.toFloat())
    }

    // ------------------------------------------------------------------
    // Cached bitmaps + drawing state (decoded once per view lifetime)
    // ------------------------------------------------------------------

    private val runBmps = arrayOfNulls<Bitmap>(8)
    private val jumpBmps = arrayOfNulls<Bitmap>(3)
    private var landBmp: Bitmap? = null
    private val obsBmps = arrayOfNulls<Bitmap>(3)
    private val glowBmps = arrayOfNulls<Bitmap>(3)
    private val glowPadRatios = FloatArray(3)
    private var sceneryBmp: Bitmap? = null
    private var loadedSceneId = -1
    private var backgroundSpeedMultiplier = 1f
    private var assetsLoaded = false

    // per-asset draw metrics: [scale, imgWpx, imgHpx, leftToCenter, topToFeet]
    private val runDraw = Array(8) { FloatArray(5) }
    private val jumpDraw = Array(3) { FloatArray(5) }
    private val landDraw = FloatArray(5)
    private val obsDraw = Array(3) { FloatArray(5) }
    private val scenDrawRect = RectF()
    private var scenImageW = 0f
    private var groundY = 0f
    private var santaCharWidthPx = 0f

    private val sceneryPaint = Paint(Paint.FILTER_BITMAP_FLAG).apply { isDither = true }
    private val bmpPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val snowPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val debugPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 3f
    }
    private val debugTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFFFFFFFF.toInt()
        textSize = 28f
    }
    private val popupPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.DEFAULT_BOLD
        textAlign = Paint.Align.CENTER
    }
    private val dst = RectF()

    private var scenOffset = 0f
    private var runAccumMs = 0f
    private data class ScorePopup(var ageMs: Float, val x: Float, val yAboveGround: Float)
    private val scorePopups = ArrayList<ScorePopup>(4)
    private var lastScoreEventGeneration = 0

    // snow particles (pre-allocated, mutated in place)
    private val snowX = FloatArray(SNOW_FLAKES)
    private val snowY = FloatArray(SNOW_FLAKES)
    private val snowVY = FloatArray(SNOW_FLAKES)
    private val snowVX = FloatArray(SNOW_FLAKES)
    private val snowR = FloatArray(SNOW_FLAKES)
    private val snowColor = IntArray(SNOW_FLAKES)
    private val snowRnd = java.util.Random()

    init {
        setWillNotDraw(false)
        isClickable = true
        debugPaint.strokeWidth = resources.displayMetrics.density * 3.5f
        prepareJumpSound()
    }

    fun setSoundEnabled(enabled: Boolean) {
        soundEnabled = enabled
    }

    private fun prepareJumpSound() {
        if (soundPool != null) return
        soundPool = SoundPool.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            )
            .setMaxStreams(2)
            .build()
            .also { pool ->
                pool.setOnLoadCompleteListener { _, id, status ->
                    if (status == 0 && id == jumpSoundId) jumpSoundReady = true
                    if (status == 0 && id == scoreSoundId) scoreSoundReady = true
                }
                jumpSoundId = pool.load(context, R.raw.santa_jump_boing, 1)
                scoreSoundId = pool.load(context, R.raw.santa_score_chime, 1)
            }
    }

    // ------------------------------------------------------------------
    // Drawing
    // ------------------------------------------------------------------

    override fun onDraw(canvas: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return
        if (!assetsLoaded || loadedSceneId != viewModel.selectedScene.value.id) {
            buildAssets(w, h)
        }

        val bmp = sceneryBmp
        if (bmp != null && scenImageW > 0f) {
            var x = -(scenOffset % scenImageW)
            while (x < w) {
                scenDrawRect.set(x, 0f, x + scenImageW, h)
                canvas.drawBitmap(bmp, null, scenDrawRect, sceneryPaint)
                x += scenImageW
            }
        }

        // Santa's contact shadow (stays on the baseline while he is airborne)
        drawShadow(canvas, w, h, groundY)

        // obstacles
        val obstacles = viewModel.obstacles
        for (i in obstacles.indices) {
            val o = obstacles[i]
            val m = obsDraw[o.type]
            val obs = obsBmps[o.type] ?: continue
            val anchorX = o.x * w - m[3]
            val top = groundY - m[4]
            val glow = glowBmps[o.type]
            if (glow != null) {
                val pad = m[1] * glowPadRatios[o.type]
                dst.set(anchorX - pad, top - pad, anchorX + m[1] + pad, top + m[2] + pad)
                canvas.drawBitmap(glow, null, dst, bmpPaint)
            }
            dst.set(anchorX, top, anchorX + m[1], top + m[2])
            canvas.drawBitmap(obs, null, dst, bmpPaint)
        }

        // Santa
        drawSanta(canvas, w, h, groundY)
        drawScorePopups(canvas, w, h, groundY)

        // snowfall
        for (i in 0 until SNOW_FLAKES) {
            snowPaint.color = snowColor[i]
            canvas.drawCircle(snowX[i], snowY[i], snowR[i], snowPaint)
        }
        if (SHOW_COLLISION_DEBUG) drawDebugHitboxes(canvas, w, h, groundY)
    }

    private fun drawShadow(canvas: Canvas, w: Float, h: Float, groundY: Float) {
        val lift = viewModel.santaBottomH
        if (lift >= 0.34f) return        // at the jump apex the shadow is gone
        val k = 1f - lift / 0.34f        // 1 on the ground, -> 0 at the apex
        val halfW = santaCharWidthPx * (0.40f + 0.25f * k)
        val halfH = h * 0.012f
        shadowPaint.color = 0xFF2A3A5F.toInt()
        shadowPaint.alpha = (44f * k).toInt()
        val cx = w * SantaRunMetrics.SANTA_ANCHOR_X
        dst.set(cx - halfW, groundY - halfH, cx + halfW, groundY + halfH * 1.8f)
        canvas.drawOval(dst, shadowPaint)
    }

    private fun drawSanta(canvas: Canvas, w: Float, h: Float, groundY: Float) {
        val feetY = groundY - viewModel.santaBottomH * h
        val grounded = viewModel.grounded
        val inLandPose = grounded &&
            viewModel.landedMs >= 0f &&
            (viewModel.elapsedMs - viewModel.landedMs) < SantaRunViewModel.LAND_POSE_MS

        val bmp: Bitmap
        val m: FloatArray
        when {
            inLandPose -> {
                bmp = landBmp ?: return
                m = landDraw
            }
            !grounded -> {
                val progress = ((viewModel.elapsedMs - viewModel.jumpStartMs) /
                    SantaRunViewModel.AIR_TIME_MS).coerceIn(0f, 1f)
                val idx = when {
                    progress < 0.35f -> 0
                    progress < 0.70f -> 1
                    else -> 2
                }
                bmp = jumpBmps[idx] ?: return
                m = jumpDraw[idx]
            }
            else -> {
                val idx = (runAccumMs / RUN_FRAME_MS).toInt() % 8
                bmp = runBmps[idx] ?: return
                m = runDraw[idx]
            }
        }
        val left = w * SantaRunMetrics.SANTA_ANCHOR_X - m[3]
        val top = feetY - m[4]
        dst.set(left, top, left + m[1], top + m[2])
        canvas.drawBitmap(bmp, null, dst, bmpPaint)
    }

    // ------------------------------------------------------------------
    // Asset construction (decode once; re-measure on layout changes)
    // ------------------------------------------------------------------

    private fun buildAssets(viewW: Float, viewH: Float) {
        ensureAssetsLoaded()

        val santaCharH = SantaRunMetrics.SANTA_CHAR_H * viewH
        santaCharWidthPx = santaCharH * SantaRunMetrics.SANTA_CHAR_ASPECT
        RUN_SPECS.forEachIndexed { i, spec -> fillDrawMetrics(runDraw[i], spec, santaCharH) }
        JUMP_SPECS.forEachIndexed { i, spec -> fillDrawMetrics(jumpDraw[i], spec, santaCharH) }
        fillDrawMetrics(landDraw, LAND_SPEC, santaCharH)

        for (i in OBS_SPECS.indices) {
            fillDrawMetrics(
                obsDraw[i],
                OBS_SPECS[i],
                SantaRunMetrics.OBS_CHAR_H[i] * viewH
            )
        }

        val scene = viewModel.selectedScene.value
        backgroundSpeedMultiplier = scene.backgroundSpeedMultiplier
        groundY = scene.groundNormalized * viewH
        ensureSceneLoaded(scene, viewH)

        popupPaint.textSize = viewH * 0.052f
        popupPaint.setShadowLayer(viewH * 0.008f, 0f, 0f, 0xFF0A4D1A.toInt())
        initSnow(viewW, viewH)
    }

    private fun ensureAssetsLoaded() {
        if (assetsLoaded) return
        assetsLoaded = true
        val opts = BitmapFactory.Options().apply {
            inPreferredConfig = Bitmap.Config.ARGB_8888
            inScaled = false
        }
        RUN_SPECS.forEachIndexed { i, spec ->
            runBmps[i] = BitmapFactory.decodeResource(resources, spec.res, opts)
        }
        JUMP_SPECS.forEachIndexed { i, spec ->
            jumpBmps[i] = BitmapFactory.decodeResource(resources, spec.res, opts)
        }
        landBmp = BitmapFactory.decodeResource(resources, LAND_SPEC.res, opts)
        OBS_SPECS.forEachIndexed { i, spec ->
            val bmp = BitmapFactory.decodeResource(resources, spec.res, opts)
            obsBmps[i] = bmp
            if (bmp != null) {
                val pad = (bmp.width * GLOW_PAD_FRACTION).toInt().coerceAtLeast(8)
                glowPadRatios[i] = pad.toFloat() / bmp.width
                glowBmps[i] = buildObstacleGlow(bmp, pad)
            }
        }
    }

    private fun releaseAssets() {
        for (i in runBmps.indices) {
            runBmps[i]?.recycle()
            runBmps[i] = null
        }
        for (i in jumpBmps.indices) {
            jumpBmps[i]?.recycle()
            jumpBmps[i] = null
        }
        landBmp?.recycle()
        landBmp = null
        for (i in obsBmps.indices) {
            obsBmps[i]?.recycle()
            obsBmps[i] = null
            glowBmps[i]?.recycle()
            glowBmps[i] = null
        }
        sceneryBmp?.recycle()
        sceneryBmp = null
        loadedSceneId = -1
        scenImageW = 0f
        assetsLoaded = false
    }

    private fun buildObstacleGlow(bitmap: Bitmap, pad: Int): Bitmap {
        // Build an explicit golden ARGB silhouette. This avoids depending on
        // device-specific bitmap color-filter/shadow behavior.
        val sourcePixels = IntArray(bitmap.width * bitmap.height)
        bitmap.getPixels(
            sourcePixels, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height
        )
        for (i in sourcePixels.indices) {
            val alpha = sourcePixels[i] ushr 24
            sourcePixels[i] = if (alpha > 35) {
                (alpha shl 24) or 0x00FFD700
            } else {
                0
            }
        }
        val alphaMask = Bitmap.createBitmap(bitmap.width, bitmap.height, Bitmap.Config.ARGB_8888)
        alphaMask.setPixels(
            sourcePixels, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height
        )
        val out = Bitmap.createBitmap(
            bitmap.width + pad * 2, bitmap.height + pad * 2, Bitmap.Config.ARGB_8888
        )
        val canvas = Canvas(out)
        val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { alpha = 115 }
        val ring = (pad * 0.72f).toInt().coerceAtLeast(5)
        for (dx in -ring..ring step ring.coerceAtLeast(1)) {
            for (dy in -ring..ring step ring.coerceAtLeast(1)) {
                if (dx != 0 || dy != 0) {
                    canvas.drawBitmap(
                        alphaMask, (pad + dx).toFloat(), (pad + dy).toFloat(), ringPaint
                    )
                }
            }
        }
        val blurPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            alpha = 210
            maskFilter = android.graphics.BlurMaskFilter(
                pad * 0.70f, android.graphics.BlurMaskFilter.Blur.NORMAL
            )
        }
        canvas.drawBitmap(alphaMask, pad.toFloat(), pad.toFloat(), blurPaint)
        canvas.drawBitmap(alphaMask, pad.toFloat(), pad.toFloat(), Paint(Paint.ANTI_ALIAS_FLAG))
        alphaMask.recycle()
        return out
    }

    private fun fillDrawMetrics(out: FloatArray, spec: Spec, targetCharH: Float) {
        val charH = spec.charH * SOURCE_SCALE
        val s = targetCharH / charH
        out[0] = s
        out[1] = spec.imgW * SOURCE_SCALE * s
        out[2] = spec.imgH * SOURCE_SCALE * s
        out[3] = spec.cx * SOURCE_SCALE * s   // image left -> character centre
        out[4] = spec.b * SOURCE_SCALE * s    // image top -> feet line
    }

    private fun ensureSceneLoaded(scene: SantaRunSceneConfig, viewH: Float) {
        if (sceneryBmp != null && loadedSceneId == scene.id) {
            updateSceneMetrics(viewH)
            return
        }
        sceneryBmp?.recycle()
        sceneryBmp = null

        val opts = BitmapFactory.Options().apply {
            inPreferredConfig = Bitmap.Config.RGB_565
            inScaled = false
        }
        val src = BitmapFactory.decodeResource(resources, scene.imageRes, opts)
        if (src != null) {
            val loop = buildSeamAwareLoop(src)
            src.recycle()
            sceneryBmp = loop
            loadedSceneId = scene.id
        }
        updateSceneMetrics(viewH)
    }

    private fun updateSceneMetrics(viewH: Float) {
        val bmp = sceneryBmp ?: return
        scenImageW = bmp.width * (viewH / SantaRunSceneConfig.IMAGE_HEIGHT.toFloat())
    }

    /**
     * Make a cyclic panorama once at layout time. The source edges are not
     * compatible, so the last 20% is a crossfade from the panorama's end into
     * its beginning. The tile itself is always fully covered by another copy,
     * so wrapping cannot expose black or an empty Canvas region.
     */
    private fun buildSeamAwareLoop(src: Bitmap): Bitmap {
        val overlap = (src.width * 0.20f).toInt()
        val firstWidth = src.width - overlap * 2
        val tile = Bitmap.createBitmap(src.width - overlap, src.height, Bitmap.Config.ARGB_8888)
        val c = Canvas(tile)
        val p = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        c.drawBitmap(
            src,
            Rect(overlap, 0, overlap + firstWidth, src.height),
            RectF(0f, 0f, firstWidth.toFloat(), src.height.toFloat()),
            p
        )
        for (i in 0 until overlap) {
            val x = firstWidth + i
            p.alpha = 255
            c.drawBitmap(
                src,
                Rect(src.width - overlap + i, 0, src.width - overlap + i + 1, src.height),
                RectF(x.toFloat(), 0f, (x + 1).toFloat(), src.height.toFloat()),
                p
            )
            p.alpha = (255f * (i + 1) / overlap).toInt()
            c.drawBitmap(
                src,
                Rect(i, 0, i + 1, src.height),
                RectF(x.toFloat(), 0f, (x + 1).toFloat(), src.height.toFloat()),
                p
            )
        }
        p.alpha = 255
        return tile
    }

    private fun initSnow(viewW: Float, viewH: Float) {
        val rnd = java.util.Random(20270)
        for (i in 0 until SNOW_FLAKES) {
            snowX[i] = rnd.nextFloat() * viewW
            snowY[i] = rnd.nextFloat() * viewH
            snowVY[i] = (40f + rnd.nextFloat() * 80f) / 100f * viewH // 0.04..0.12 H/s
            snowVX[i] = (6f + rnd.nextFloat() * 14f)                 // px/s drift
            snowR[i] = 1.5f + rnd.nextFloat() * 2.5f
            val alpha = 90 + rnd.nextInt(100)
            snowColor[i] = (alpha shl 24) or 0x00FFFFFF
        }
    }

    private fun advanceSnow(deltaMs: Float) {
        val h = height.toFloat()
        if (h <= 0f) return
        val dt = deltaMs / 1000f
        val wind = viewModel.speedH * h * 0.04f * dt
        val w = width.toFloat()
        for (i in 0 until SNOW_FLAKES) {
            snowY[i] += snowVY[i] * dt
            snowX[i] -= snowVX[i] * dt + wind
            if (snowY[i] > h + 6f) {
                snowY[i] = -6f
                snowX[i] = snowRnd.nextFloat() * w
            }
            if (snowX[i] < -6f) snowX[i] += w
            if (snowX[i] > w + 6f) snowX[i] -= w
        }
    }

    private fun advanceScorePopups(deltaMs: Float) {
        for (i in scorePopups.indices.reversed()) {
            val popup = scorePopups[i]
            popup.ageMs += deltaMs
            if (popup.ageMs >= 720f) scorePopups.removeAt(i)
        }
    }

    private fun drawScorePopups(canvas: Canvas, w: Float, h: Float, groundY: Float) {
        for (i in scorePopups.indices) {
            val popup = scorePopups[i]
            val progress = (popup.ageMs / 720f).coerceIn(0f, 1f)
            val rise = 0.075f * progress
            val alpha = (255f * (1f - progress)).toInt()
            val scale = 1f + 0.16f * (1f - (progress / 0.22f).coerceIn(0f, 1f))
            popupPaint.color = 0xFF39E85B.toInt()
            popupPaint.alpha = alpha
            canvas.save()
            canvas.scale(scale, scale, popup.x * w, groundY - (popup.yAboveGround + rise) * h)
            canvas.drawText(
                "+1",
                popup.x * w,
                groundY - (popup.yAboveGround + rise) * h,
                popupPaint
            )
            canvas.restore()
        }
    }

    private fun advanceParallax(deltaMs: Float) {
        if (scenImageW <= 0f) return
        val worldPx = viewModel.speedH * height.toFloat() * deltaMs / 1000f
        scenOffset += worldPx * backgroundSpeedMultiplier
        scenOffset %= scenImageW
    }

    // ------------------------------------------------------------------
    // Lifecycle: loop start/stop
    // ------------------------------------------------------------------

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        prepareJumpSound()
        startLoopIfNeeded()
    }

    override fun onDetachedFromWindow() {
        stopLoop()
        soundPool?.release()
        soundPool = null
        jumpSoundId = 0
        jumpSoundReady = false
        scoreSoundId = 0
        scoreSoundReady = false
        releaseAssets()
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

    private fun isPlaying(): Boolean {
        val p = viewModel.phase.value
        return p == SantaRunPhase.Running || p == SantaRunPhase.Jumping
    }

    fun startLoopIfNeeded() {
        if (!isAttachedToWindow || !windowVisible || !windowFocused) return
        if (!isPlaying()) {
            // A paused/game-over field only needs its frozen frame once.
            invalidate()
            return
        }
        if (loopRunning) return
        loopRunning = true
        choreographer.postFrameCallback(frameCallback)
    }

    /**
     * Called by the Compose shell on every phase change. Pause/GameOver stop
     * the chain, so Resume/Play Again must explicitly restart it. Idempotent:
     * [startLoopIfNeeded]/[stopLoop] both guard against duplicate callbacks.
     */
    fun syncPlaybackLoop() {
        if (isPlaying()) {
            startLoopIfNeeded()
        } else {
            stopLoop()
            invalidate()
        }
    }

    private fun stopLoop() {
        if (!loopRunning) return
        loopRunning = false
        choreographer.removeFrameCallback(frameCallback)
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        var w = MeasureSpec.getSize(widthMeasureSpec)
        var h = MeasureSpec.getSize(heightMeasureSpec)
        if (MeasureSpec.getMode(widthMeasureSpec) != MeasureSpec.EXACTLY) w = 360
        if (MeasureSpec.getMode(heightMeasureSpec) != MeasureSpec.EXACTLY) h = 640
        setMeasuredDimension(w, h)
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        if (w > 0 && h > 0) buildAssets(w.toFloat(), h.toFloat())
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (event.actionMasked == MotionEvent.ACTION_DOWN) {
            viewModel.tapJump()
            return true
        }
        return true
    }

    private fun drawDebugHitboxes(canvas: Canvas, w: Float, h: Float, groundY: Float) {
        val aspect = w / h
        val santaBox = viewModel.santaHitbox(aspect)
        debugPaint.color = 0xFF39FF5A.toInt()
        drawWorldHitbox(canvas, santaBox, w, h, groundY)
        viewModel.obstacles.forEach { o ->
            val box = viewModel.obstacleHitbox(o, aspect)
            val colliding = santaBox.intersects(box)
            debugPaint.color = if (colliding) 0xFFFFFF00.toInt() else 0xFFFF3030.toInt()
            drawWorldHitbox(canvas, box, w, h, groundY)
            if (colliding) {
                canvas.drawText("COLLISION", box.left * w, groundY - box.top * h - 10f,
                    debugTextPaint)
            }
        }
        debugPaint.color = 0xFF00FF66.toInt()
        canvas.drawLine(0f, groundY, w, groundY, debugPaint)
        canvas.drawText(
            "scene=${viewModel.selectedScene.value.id} offset=${"%.2f".format(scenOffset)} " +
                "y=${"%.3f".format(viewModel.santaBottomH)} " +
                "vy=${"%.3f".format(viewModel.jumpVelocityH)} speed=${"%.3f".format(viewModel.speedH)}",
            20f, h - 20f, debugTextPaint
        )
        canvas.drawText(
            "phase=${viewModel.phase.value} collision=${viewModel.lastCollisionInfo.isNotEmpty()}",
            20f, h - 52f, debugTextPaint
        )
    }

    private fun drawWorldHitbox(
        canvas: Canvas,
        box: SantaRunHitbox,
        w: Float,
        h: Float,
        groundY: Float
    ) {
        canvas.drawRect(
            box.left * w,
            groundY - box.top * h,
            box.right * w,
            groundY - box.bottom * h,
            debugPaint
        )
    }
}
