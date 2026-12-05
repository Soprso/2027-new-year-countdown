package com.shadowstudiolabs.newyear2027.ui.games

import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import android.util.Log
import com.shadowstudiolabs.newyear2027.data.local.SantaRunHighScoreStore
import com.shadowstudiolabs.newyear2027.data.local.SantaRunSceneStore
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import java.util.ArrayDeque
import kotlin.random.Random
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color

/**
 * Santa Run achievement rank.
 *
 * Ranks are based on the player's highest score (personal best), not the
 * current run score. This means players retain their rank even when they
 * start a new run with score zero.
 */
data class SantaRunRank(
    val minScore: Int,
    val name: String,
    val badge: String,
    val color: Color,
    val description: String
) {
    companion object {
        /** All ranks in ascending order of minScore. */
        val ALL = listOf(
            SantaRunRank(10, "Newbie", "🌱", Color(0xFF4CAF50), "Just starting your snowy journey"),
            SantaRunRank(26, "Explorer", "🧭", Color(0xFFCD7F32), "Finding your footing in the snow"),
            SantaRunRank(51, "Hurdler", "🏃", Color(0xFFB87333), "Clearing obstacles with confidence"),
            SantaRunRank(76, "Pro Runner", "🥉", Color(0xFFC0C0C0), "Bronze-tier speed and skill"),
            SantaRunRank(101, "King", "👑", Color(0xFFFFD700), "Ruling the winter wonderland"),
            SantaRunRank(126, "Speed Demon", "⚡", Color(0xFFFFA500), "Lightning fast through the snow"),
            SantaRunRank(151, "Santa's Champion", "🔥", Color(0xFFE5E4E2), "Platinum prowess on the run"),
            SantaRunRank(176, "Elite Legend", "💎", Color(0xFFB9F2FF), "Diamond-clear mastery"),
            SantaRunRank(201, "Christmas Legend", "🌟", Color(0xFFE6B8FF), "Magical purple-gold legend"),
            SantaRunRank(251, "Santa God", "🎅", Color(0xFFFFD700), "Legendary red-gold divinity")
        )

        /** Returns the rank for a given high score (personal best). */
        fun fromScore(score: Int): SantaRunRank? {
            return ALL.lastOrNull { it.minScore <= score }
        }

        /** Returns the next rank to reach, or null if already at max. */
        fun nextRank(currentScore: Int): SantaRunRank? {
            return ALL.firstOrNull { it.minScore > currentScore }
        }

        /** Returns all ranks with their unlocked state for a given high score. */
        fun allWithStatus(score: Int): List<RankStatus> {
            return ALL.map { rank ->
                RankStatus(rank, score >= rank.minScore)
            }
        }
    }
}

/** Rank with unlocked state for UI display. */
data class RankStatus(val rank: SantaRunRank, val unlocked: Boolean)

/**
 * Top-level game states.
 *
 * - [Ready]: intro screen, simulation not running.
 * - [Running]: simulation active, Santa on the ground.
 * - [Jumping]: simulation active, Santa in the air (airborne sub-state of a live run).
 * - [Paused]: live run frozen (frame loop stopped, state preserved).
 * - [GameOver]: run ended, final score recorded.
 */
enum class SantaRunPhase { Ready, Running, Jumping, Paused, GameOver }

/**
 * A single oncoming obstacle. [type] indexes the obstacle art:
 * 0 = snowman, 1 = gift box, 2 = Christmas tree.
 *
 * [x] is the obstacle centre expressed as a fraction of the view width,
 * so the model is resolution independent and works on any screen.
 */
data class SantaObstacle(
    val id: Int,
    val type: Int,
    var x: Float,
    var previousX: Float = x,
    var scored: Boolean = false
)

/** Collision coordinates in world units: x is screen fraction and y rises
 * upward from the selected scene's ground baseline. */
data class SantaRunHitbox(
    val left: Float,
    val bottom: Float,
    val right: Float,
    val top: Float
) {
    fun intersects(other: SantaRunHitbox): Boolean =
        left < other.right && right > other.left &&
            bottom < other.top && top > other.bottom
}

/**
 * Layout and hitbox constants shared by the model and the view.
 *
 * Horizontal quantities are fractions of the view width, vertical
 * quantities are fractions of the view height. All assets are drawn
 * with their character feet on the ground baseline, so a character's
 * "height" is the distance from the feet to the top of the visible
 * (alpha-bounded) artwork.
 */
object SantaRunMetrics {
    /** Santa's horizontal anchor, as a fraction of the view width. */
    const val SANTA_ANCHOR_X = 0.33f

    /** Ground baseline (top of the canvas snow strip), fraction of view height. */
    const val GROUND_FRAC = 0.82f

    /** Santa's visible character height, fraction of view height. */
    const val SANTA_CHAR_H = 0.18f

    /** Santa's character width-to-height ratio (alpha-bounded artwork). */
    const val SANTA_CHAR_ASPECT = 0.82f

    /** Visible character height per obstacle type, fraction of view height. */
    val OBS_CHAR_H = floatArrayOf(0.1846f, 0.1504f, 0.1855f)

    /** Visible character width-to-height ratio per obstacle type. */
    val OBS_ASPECT = floatArrayOf(0.736f, 1.0f, 0.833f)

    // --- reduced, visually fair hitboxes (insets are fractions of the char box) ---

    /** Half-width of Santa's hitbox, as a fraction of his char width. */
    const val SANTA_HIT_HALF_W = 0.25f

    /** Santa's hitbox bottom inset, as a fraction of his char height. */
    const val SANTA_HIT_BOTTOM_INSET = 0.08f

    /** Santa's hitbox top inset, as a fraction of his char height. */
    const val SANTA_HIT_TOP_INSET = 0.10f

    /** Half-width of an obstacle hitbox, as a fraction of its char width. */
    const val OBS_HIT_HALF_W = 0.32f

    /** Obstacle hitbox top inset, as a fraction of its char height. */
    const val OBS_HIT_TOP_INSET = 0.04f

    /** Obstacle hitbox bottom inset, as a fraction of its char height. */
    const val OBS_HIT_BOTTOM_INSET = 0.06f
}

/**
 * The simulation for the Santa Run endless runner.
 *
 * The view drives [onFrame] from a single Choreographer loop. The model
 * works in view-fraction units (widths as a fraction of W, heights as a
 * fraction of H) so identical gameplay results on any screen. Vertical
 * motion is a delta-time parabola (jump apex and air time are therefore
 * refresh-rate independent); the aspect ratio is passed to [onFrame] so
 * horizontal speed in W units stays proportional to the H-unit world
 * speed on every display.
 */
class SantaRunViewModel(
    private val highScoreStore: SantaRunHighScoreStore,
    private val sceneStore: SantaRunSceneStore
) : ViewModel() {

    // --- observed by Compose (low frequency) ---
    val phase = mutableStateOf(SantaRunPhase.Ready)
    val score = mutableIntStateOf(0)
    val highScore = mutableIntStateOf(0)
    val newRecord = mutableStateOf(false)
    val selectedScene = mutableStateOf(santaRunScene(0))
    val unlockedSceneIds = mutableStateOf<Set<Int>>(emptySet())

    // --- Achievement / Rank system ---
    val currentRank = mutableStateOf<SantaRunRank?>(null)
    /** The badge currently shown by the compact, non-blocking HUD banner. */
    val rankUpCelebration = mutableStateOf<SantaRunRank?>(null)
    /** Milestones reached while a banner is already visible. */
    private val pendingRankUps = ArrayDeque<SantaRunRank>()
    private var lastCelebratedRankMinScore = -1

    // --- high-frequency state, read by the view every frame (deliberately
    //     plain vars: Compose never observes these, the view does) ---
    val obstacles = ArrayList<SantaObstacle>()
    var santaBottomH = 0f; private set   // Santa's feet height above ground, H units
    var grounded = true; private set
    var speedH = BASE_SPEED; private set // current world speed, H/s
    var jumpStartMs = 0f; private set    // model time the current jump started
    var landedMs = 0f; private set        // model time of the last touchdown
    var elapsedMs = 0f; private set       // game time of the current run
    val jumpVelocityH: Float get() = vyH
    var jumpGeneration = 0
        private set
    var scoreEventGeneration = 0
        private set
    var lastCollisionInfo: String = ""; private set

    companion object {
        const val DEBUG_COLLISION_LOG = false
        // --- speed / difficulty ramp ---
        // The world starts at 1.0x (the comfortable base speed) and climbs
        // smoothly to MAX_SPEED_MULT x of it over RAMP_TIME_MS (smoothstep:
        // gentle start, eases into the cap — no sudden jumps in speed).
        const val BASE_SPEED = 0.68f        // H/s, the 1.0x "comfortable" start
        const val MAX_SPEED_MULT = 2.5f     // configurable cap (spec: 2.0-2.5x)
        const val RAMP_TIME_MS = 90_000f    // time to reach the cap

        // --- jump physics: apex = v^2 / 2g = 0.30H, air time = 2v / g = 0.80s ---
        const val GRAVITY_H = 3.75f        // H / s^2
        const val JUMP_VELOCITY = 1.50f    // H / s
        const val AIR_TIME_MS = 800f
        const val LAND_POSE_MS = 150f      // how long the landing pose shows
        const val JUMP_BUFFER_MS = 130f    // tap-before-landing input buffer

        // --- spawning (time-based; the floor stays above air time + reaction) ---
        const val FIRST_SPAWN_MS = 1600f
        const val SPAWN_X = 1.30f         // fraction of W, centre of the spawn point
        const val GAP_START_S = 2.6f      // very easy: obstacles ~2.6s apart
        const val GAP_MIN_S = 1.15f       // floor: air time (0.8s) + reaction margin
        const val GAP_JITTER_S = 0.30f    // random widening only (jitter never narrows a gap)

        // --- scoring: distance based, so a faster world naturally scores faster ---
        const val METER_H = 0.35f         // H units per scored "metre"

        const val MAX_DELTA_MS = 120f     // delta clamp: background returns never time-warp
    }

    private val random = Random.Default
    private val clearedObstacleIds = HashSet<Int>()

    private var lastFrameNanos = 0L
    private var spawnInMs = FIRST_SPAWN_MS
    private var nextObstacleId = 0
    private var pendingJumpUntilMs = -1f
    private var recordPending = false
    private var previousBest = 0
    private var vyH = 0f
    private var aspectWtoH = 0.46f

    /**
     * Increments on every [start] (fresh run or replay). The view compares it
     * against its own last-seen generation and, when it changes mid-game,
     * resets its purely-visual clocks (run-cycle accumulator, scenery scroll
     * offset, snow particles) so Play Again starts from a clean slate.
     * Deliberately a plain var: read by the view every frame, never observed
     * by Compose.
     */
    var runGeneration = 0
        private set

    init {
        viewModelScope.launch {
            // One-time migration: clear the inflated best score (121) recorded by
            // earlier mis-tuned builds — only this game's DataStore key, once.
            highScoreStore.clearLegacyHighScoreOnce()
            highScoreStore.highScore.collectLatest { best ->
                highScore.intValue = best
                previousBest = best
                currentRank.value = SantaRunRank.fromScore(best)
                lastCelebratedRankMinScore = currentRank.value?.minScore ?: -1
            }
        }
        viewModelScope.launch {
            sceneStore.selectedScene.collectLatest { selectedScene.value = santaRunScene(it) }
        }
        viewModelScope.launch {
            sceneStore.unlockedSceneIds.collectLatest { unlockedSceneIds.value = it }
        }
    }

    fun selectScene(id: Int) {
        val scene = santaRunScene(id)
        selectedScene.value = scene
        viewModelScope.launch { sceneStore.save(scene.id) }
    }

    /**
     * Permanently unlocks a single scene for this installation. The updated
     * set flows back through [sceneStore.unlockedSceneIds] into
     * [unlockedSceneIds], so the ready screen re-renders with the new access
     * state. Only ever called from the rewarded-ad "earned" callback, so a
     * dismissed or failed ad can never unlock anything.
     */
    fun unlockScene(id: Int) {
        viewModelScope.launch { sceneStore.unlockScene(id) }
    }

    /**
     * Starts a fresh run (or a replay). Resets all gameplay state; the
     * persisted high score is intentionally left untouched.
     */
    fun start() {
        obstacles.clear()
        clearedObstacleIds.clear()
        nextObstacleId = 0
        elapsedMs = 0f
        spawnInMs = FIRST_SPAWN_MS
        santaBottomH = 0f
        vyH = 0f
        grounded = true
        jumpStartMs = 0f
        landedMs = -1f
        pendingJumpUntilMs = -1f
        lastFrameNanos = 0L
        recordPending = false
        speedH = BASE_SPEED
        score.intValue = 0
        newRecord.value = false
        lastCollisionInfo = ""
        pendingRankUps.clear()
        rankUpCelebration.value = null
        runGeneration++
        phase.value = SantaRunPhase.Running
    }

    fun pause() {
        val p = phase.value
        if (p == SantaRunPhase.Running || p == SantaRunPhase.Jumping) {
            phase.value = SantaRunPhase.Paused
            lastFrameNanos = 0L
        }
    }

    fun resume() {
        if (phase.value != SantaRunPhase.Paused) return
        phase.value = if (grounded) SantaRunPhase.Running else SantaRunPhase.Jumping
        lastFrameNanos = 0L
    }

    /**
     * Tap-to-jump input. Jumps immediately when on the ground; while
     * airborne it is buffered so a tap just before touchdown still
     * launches the next jump (no lost inputs, no mid-air double jump).
     */
    fun tapJump() {
        val p = phase.value
        if (p != SantaRunPhase.Running && p != SantaRunPhase.Jumping) return
        pendingJumpUntilMs = elapsedMs + JUMP_BUFFER_MS
        if (grounded) doJump()
    }

    fun santaHitbox(aspectWtoH: Float): SantaRunHitbox {
        val half = SantaRunMetrics.SANTA_HIT_HALF_W *
            SantaRunMetrics.SANTA_CHAR_H * SantaRunMetrics.SANTA_CHAR_ASPECT / aspectWtoH
        return SantaRunHitbox(
            SantaRunMetrics.SANTA_ANCHOR_X - half,
            santaBottomH + SantaRunMetrics.SANTA_HIT_BOTTOM_INSET *
                SantaRunMetrics.SANTA_CHAR_H,
            SantaRunMetrics.SANTA_ANCHOR_X + half,
            santaBottomH + (1f - SantaRunMetrics.SANTA_HIT_TOP_INSET) *
                SantaRunMetrics.SANTA_CHAR_H
        )
    }

    fun obstacleHitbox(obstacle: SantaObstacle, aspectWtoH: Float): SantaRunHitbox {
        val half = obsHalfW(obstacle.type, aspectWtoH)
        val height = SantaRunMetrics.OBS_CHAR_H[obstacle.type]
        return SantaRunHitbox(
            obstacle.x - half,
            SantaRunMetrics.OBS_HIT_BOTTOM_INSET * height,
            obstacle.x + half,
            (1f - SantaRunMetrics.OBS_HIT_TOP_INSET) * height
        )
    }

    private fun doJump() {
        grounded = false
        vyH = JUMP_VELOCITY
        jumpStartMs = elapsedMs
        landedMs = -1f
        pendingJumpUntilMs = -1f
        jumpGeneration++
        phase.value = SantaRunPhase.Jumping
    }

    /**
     * Advances the simulation by one frame.
     *
     * @param frameNanos Choreographer frame time.
     * @param aspectWtoH view width divided by view height.
     * @return simulated delta time in ms (0 when nothing was simulated).
     */
    fun onFrame(frameNanos: Long, aspectWtoH: Float): Float {
        val p = phase.value
        if (p != SantaRunPhase.Running && p != SantaRunPhase.Jumping) return 0f
        if (aspectWtoH <= 0f) return 0f

        val deltaMs = if (lastFrameNanos == 0L) {
            16f
        } else {
            // nanoseconds -> milliseconds, clamped to [0, MAX_DELTA_MS] so a
            // background return or input latency never time-warps the sim
            ((frameNanos - lastFrameNanos) / 1_000_000f).coerceIn(0f, MAX_DELTA_MS)
        }
        lastFrameNanos = frameNanos
        if (deltaMs <= 0f) return 0f
        val delta = deltaMs / 1000f
        elapsedMs += deltaMs

        // --- difficulty ramp and score (distance based) ---
        val mult = speedMultiplier(elapsedMs)
        speedH = BASE_SPEED * mult
        val speedW = speedH / aspectWtoH

        // --- spawning (smoothly tightening, fair time gaps) ---
        spawnInMs -= deltaMs
        while (spawnInMs <= 0f) {
            obstacles.add(SantaObstacle(nextObstacleId++, random.nextInt(3), SPAWN_X))
            spawnInMs += nextGapMs(mult)
        }

        // --- move obstacles, cull off-screen ---
        for (i in obstacles.indices.reversed()) {
            val o = obstacles[i]
            o.previousX = o.x
            o.x -= speedW * delta
        }

        // --- vertical physics (delta-time parabola, refresh-rate independent) ---
        if (grounded) {
            santaBottomH = 0f
            vyH = 0f
            if (elapsedMs <= pendingJumpUntilMs) {
                // buffered tap from just before touchdown
                pendingJumpUntilMs = -1f
                doJump()
            }
        } else {
            vyH -= GRAVITY_H * delta   // gravity acts down, against the upward velocity
            santaBottomH += vyH * delta
            if (santaBottomH <= 0f) {
                santaBottomH = 0f
                vyH = 0f
                grounded = true
                landedMs = elapsedMs
                phase.value = SantaRunPhase.Running
            }
        }

        // --- collision using current-frame visible-art hitboxes ---
        // Scalar maths keeps the hot loop free of per-frame hitbox objects.
        val santaHalf = SantaRunMetrics.SANTA_HIT_HALF_W *
            SantaRunMetrics.SANTA_CHAR_H * SantaRunMetrics.SANTA_CHAR_ASPECT / aspectWtoH
        val sLeft = SantaRunMetrics.SANTA_ANCHOR_X - santaHalf
        val sRight = SantaRunMetrics.SANTA_ANCHOR_X + santaHalf
        val sBottom = santaBottomH + SantaRunMetrics.SANTA_HIT_BOTTOM_INSET *
            SantaRunMetrics.SANTA_CHAR_H
        val sTop = santaBottomH + (1f - SantaRunMetrics.SANTA_HIT_TOP_INSET) *
            SantaRunMetrics.SANTA_CHAR_H

        for (i in obstacles.indices) {
            val o = obstacles[i]
            if (o.id in clearedObstacleIds) continue
            val oHalfW = obsHalfW(o.type, aspectWtoH)
            val oHeight = SantaRunMetrics.OBS_CHAR_H[o.type]
            val oBottom = SantaRunMetrics.OBS_HIT_BOTTOM_INSET * oHeight
            val oTop = (1f - SantaRunMetrics.OBS_HIT_TOP_INSET) * oHeight
            val sweepLeft = minOf(o.previousX, o.x) - oHalfW
            val sweepRight = maxOf(o.previousX, o.x) + oHalfW
            if (sweepRight < sLeft || sweepLeft > sRight) continue
            // Latch a successful vertical clearance. Without this, an
            // obstacle that is still horizontally overlapping on the landing
            // frame can produce a false Game Over after Santa already passed
            // above its top.
            if (sBottom >= oTop) {
                clearedObstacleIds += o.id
                continue
            }
            if (sLeft < o.x + oHalfW && sRight > o.x - oHalfW &&
                sBottom < oTop && sTop > oBottom
            ) {
                lastCollisionInfo =
                    "id=${o.id} santa=[$sLeft,$sBottom,$sRight,$sTop] " +
                        "obstacle=[${o.x - oHalfW},$oBottom,${o.x + oHalfW},$oTop] " +
                        "airborne=${!grounded} y=$santaBottomH vy=$vyH speed=$speedH dt=$deltaMs"
                if (DEBUG_COLLISION_LOG) {
                    Log.d("SantaRunCollision", lastCollisionInfo)
                }
                finish()
                break
            }
        }
        if (phase.value != SantaRunPhase.GameOver) {
            for (i in obstacles.indices) {
                val o = obstacles[i]
                if (o.scored) continue
                val half = obsHalfW(o.type)
                if (o.x + half < sLeft && o.previousX + half >= sLeft) {
                    o.scored = true
                    score.intValue += 1
                    scoreEventGeneration++
                    recordScore(score.intValue)
                }
            }
        }
        for (i in obstacles.indices.reversed()) {
            if (obstacles[i].x + obsHalfW(obstacles[i].type) < -0.1f) {
                obstacles.removeAt(i)
            }
        }
        return deltaMs
    }

    /**
     * World-speed multiplier: 1.0x at the start, climbing smoothly to
     * [MAX_SPEED_MULT] x over [RAMP_TIME_MS] via a smoothstep curve (zero
     * acceleration at both ends — the ramp is gradual, never a step change).
     * Held at the cap afterwards.
     */
    private fun speedMultiplier(tMs: Float): Float {
        val x = (tMs / RAMP_TIME_MS).coerceIn(0f, 1f)
        val s = x * x * (3f - 2f * x)
        return 1f + (MAX_SPEED_MULT - 1f) * s
    }

    private fun nextGapMs(mult: Float): Float {
        // ramp progress 0..1 across the speed climb; gaps narrow with it but
        // never below [GAP_MIN_S] (air time + reaction margin), so obstacles
        // stay fair at any world speed
        val d = ((mult - 1f) / (MAX_SPEED_MULT - 1f)).coerceIn(0f, 1f)
        val base = (GAP_START_S - (GAP_START_S - GAP_MIN_S) * d).coerceAtLeast(GAP_MIN_S)
        return (base + random.nextFloat() * GAP_JITTER_S) * 1000f
    }

    private fun obsHalfW(type: Int, aspect: Float = aspectWtoH): Float =
        SantaRunMetrics.OBS_HIT_HALF_W *
            SantaRunMetrics.OBS_CHAR_H[type] * SantaRunMetrics.OBS_ASPECT[type] / aspect

    private fun finish() {
        val p = phase.value
        if (p != SantaRunPhase.Running && p != SantaRunPhase.Jumping) return
        phase.value = SantaRunPhase.GameOver
        val finalScore = score.intValue
        newRecord.value = finalScore > previousBest && finalScore > 0
        checkRankUp(finalScore)
        if (finalScore > 0 && !recordPending) {
            recordPending = true
            viewModelScope.launch {
                val best = highScoreStore.recordIfHigher(finalScore)
                highScore.intValue = best
                previousBest = best
                currentRank.value = SantaRunRank.fromScore(best)
                recordPending = false
            }
        }
    }

    private fun recordScore(value: Int) {
        if (value <= previousBest) return
        newRecord.value = true
        checkRankUp(value)
        viewModelScope.launch {
            val best = highScoreStore.recordIfHigher(value)
            highScore.intValue = best
            previousBest = maxOf(previousBest, best)
            currentRank.value = SantaRunRank.fromScore(best)
        }
    }

    /**
     * Checks if the player has reached a new rank threshold. The achievement
     * is detected and persisted exactly as before; the UI only changes how it
     * is presented. Newly reached ranks are queued so two quick unlocks never
     * draw on top of each other.
     */
    private fun checkRankUp(score: Int) {
        val newRank = SantaRunRank.fromScore(score)
        if (newRank != null && newRank.minScore > lastCelebratedRankMinScore) {
            lastCelebratedRankMinScore = newRank.minScore
            enqueueRankUp(newRank)
        }
    }

    private fun enqueueRankUp(rank: SantaRunRank) {
        if (rankUpCelebration.value == null) {
            rankUpCelebration.value = rank
        } else {
            pendingRankUps.addLast(rank)
        }
    }

    /**
     * Advances the compact HUD banner: hide the current badge and show the
     * next queued one, if any. Never touches gameplay or simulation state.
     */
    fun dismissRankUpCelebration() {
        rankUpCelebration.value = if (pendingRankUps.isEmpty()) {
            null
        } else {
            pendingRankUps.removeFirst()
        }
    }

    /** Replay: full reset without touching the persisted high score. */
    fun replay() = start()
}
