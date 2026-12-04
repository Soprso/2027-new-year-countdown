package com.shadowstudiolabs.newyear2027.ui.games

import androidx.lifecycle.viewModelScope
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.ViewModel
import com.shadowstudiolabs.newyear2027.data.local.BalloonPopHighScoreStore
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlin.random.Random

/** High-level state of the Balloon Pop mini-game. */
enum class BalloonPhase {
    /** Before the first "Play" tap. */
    Intro,

    /** A 30 second round is in progress. */
    Playing,

    /** The round has ended and the result screen is showing. */
    Finished
}

/**
 * A single balloon on the field. Positions are expressed as a fraction of the
 * screen (`xFrac` is 0..1 across the width) so the same model works on any
 * display. The vertical position is derived from [spawnTimeMs] and [lifetimeMs]
 * every frame rather than stored, which keeps the state list small.
 */
data class Balloon(
    val id: Int,
    val xFrac: Float,
    val color: Color,
    val sizeDp: Float,
    val speed: Float,
    val driftAmplitude: Float,
    val driftFrequency: Float,
    val driftPhase: Float,
    val spawnTimeMs: Float,
    val lifetimeMs: Float
)

/**
 * A short-lived burst drawn where a balloon was popped. [xFrac] and [yFrac]
 * mark the pop location; the effect lives for [POP_DURATION_MS] then is
 * dropped by the frame loop.
 */
data class PopEffect(
    val id: Int,
    val xFrac: Float,
    val yFrac: Float,
    val color: Color,
    val sizeDp: Float,
    val atMs: Float
)

/**
 * Self-contained state for the Balloon Pop mini-game. There is no persistence,
 * backend or shared repository, so a plain [ViewModel] (no constructor
 * arguments) is all that is needed. It only survives configuration changes
 * while the game screen is open; leaving the screen always starts a fresh game.
 */
class BalloonPopViewModel(
    private val highScoreStore: BalloonPopHighScoreStore
) : ViewModel() {

    val phase = mutableStateOf(BalloonPhase.Intro)
    val balloons = mutableStateOf<List<Balloon>>(emptyList())
    val pops = mutableStateOf<List<PopEffect>>(emptyList())
    val score = mutableIntStateOf(0)
    val timerSeconds = mutableIntStateOf(GAME_SECONDS)
    val highScore = mutableIntStateOf(0)
    val isNewHighScore = mutableStateOf(false)
    val unlockedBadges = mutableStateOf<Set<String>>(emptySet())
    val currentBadge = mutableStateOf<BalloonBadge?>(null)
    private val badgeQueue = ArrayDeque<BalloonBadge>()
    private var elapsedMs = 0f
    private var lastFrameNanos = 0L
    private var nextId = 0
    private val random = Random.Default

    init {
        viewModelScope.launch {
            highScoreStore.highScore.collectLatest { savedScore ->
                highScore.intValue = savedScore
            }
        }
        viewModelScope.launch {
            highScoreStore.acquiredBadges.collectLatest { savedBadges ->
                unlockedBadges.value = savedBadges
                    .mapNotNull(BalloonBadge::fromId)
                    .map(BalloonBadge::id)
                    .toSet()
            }
        }
    }

    /** Start, or restart, a fresh [GAME_SECONDS] second round. */
    fun start() {
        balloons.value = emptyList()
        pops.value = emptyList()
        score.intValue = 0
        timerSeconds.value = GAME_SECONDS
        isNewHighScore.value = false
        currentBadge.value = null
        badgeQueue.clear()
        elapsedMs = 0f
        lastFrameNanos = 0L
        phase.value = BalloonPhase.Playing
    }

    /**
     * Advance the game by one frame. The UI drives this from a single
     * native [android.view.Choreographer] loop so there is exactly one
     * timer/spawner. It spawns new balloons, clears any that drifted off the
     * top, expires pop effects and ends the round when the countdown hits zero.
     */
    fun onFrame(frameNanos: Long) {
        if (phase.value != BalloonPhase.Playing) return
        val deltaMs = if (lastFrameNanos == 0L) {
            16.667f
        } else {
            ((frameNanos - lastFrameNanos).coerceIn(0L, 100_000_000L) / 1_000_000f)
        }
        lastFrameNanos = frameNanos
        elapsedMs += deltaMs
        val remainingMs = GAME_SECONDS * 1000f - elapsedMs
        timerSeconds.value = maxOf(0, kotlin.math.ceil(remainingMs / 1000f).toInt())
        if (remainingMs <= 0L) {
            balloons.value = emptyList()
            pops.value = emptyList()
            phase.value = BalloonPhase.Finished
            val finalScore = score.intValue
            val previousBest = highScore.intValue
            viewModelScope.launch {
                val bestScore = highScoreStore.recordIfHigher(finalScore)
                unlockBadges(finalScore)
                isNewHighScore.value = finalScore > previousBest
                highScore.intValue = bestScore
            }
            return
        }

        // Spawn at a steady pace and keep the field from ever getting crowded.
        var field = balloons.value
        if (elapsedMs / SPAWN_INTERVAL_MS > (elapsedMs - deltaMs) / SPAWN_INTERVAL_MS &&
            field.size < MAX_BALLOONS
        ) {
            field = field + spawnBalloon(elapsedMs)
        }
        // Scan first. Do not allocate a replacement list on every frame when
        // nothing has expired.
        val hasExpiredBalloon = field.any {
            elapsedMs - it.spawnTimeMs > it.lifetimeMs / it.speed
        }
        if (hasExpiredBalloon) {
            balloons.value = field.filter {
                elapsedMs - it.spawnTimeMs <= it.lifetimeMs / it.speed
            }
        } else if (field !== balloons.value) {
            // Publish only a newly spawned list.
            balloons.value = field
        }

        val hasExpiredPop = pops.value.any { elapsedMs - it.atMs >= POP_DURATION_MS }
        if (hasExpiredPop) {
            pops.value = pops.value.filter { elapsedMs - it.atMs < POP_DURATION_MS }
        }
    }

    /**
     * Pop a single balloon. Each balloon can only be scored once: the first
     * tap removes it from [balloons] and raises a burst, any later tap finds
     * nothing and is ignored.
     */
    fun pop(id: Int): Boolean {
        if (phase.value != BalloonPhase.Playing) return false
        val target = balloons.value.firstOrNull { it.id == id } ?: return false
        balloons.value = balloons.value.filterNot { it.id == id }
        score.intValue += 1
        viewModelScope.launch {
            unlockBadges(score.intValue)
        }
        val riseProgress = balloonYFracAt(target, elapsedMs) / 100f
        pops.value = pops.value + PopEffect(
            id = nextId++,
            xFrac = target.xFrac,
            yFrac = 1.04f - riseProgress * 1.2f,
            color = target.color,
            sizeDp = target.sizeDp,
            atMs = elapsedMs
        )
        return true
    }

    fun dismissCurrentBadge() {
        currentBadge.value = badgeQueue.removeFirstOrNull()
    }

    private suspend fun unlockBadges(score: Int) {
        val newlyUnlocked = highScoreStore.unlockBadgesForScore(score)
            .mapNotNull(BalloonBadge::fromId)
        if (newlyUnlocked.isEmpty()) return

        unlockedBadges.value = unlockedBadges.value +
            newlyUnlocked.map(BalloonBadge::id)
        newlyUnlocked.forEach { badge ->
            if (badge !in badgeQueue && currentBadge.value != badge) {
                badgeQueue.addLast(badge)
            }
        }
        if (currentBadge.value == null) {
            currentBadge.value = badgeQueue.removeFirstOrNull()
        }
    }

    private fun spawnBalloon(nowMs: Float): Balloon {
        val existingX = balloons.value.map { it.xFrac }
        var x = 0.12f + random.nextFloat() * 0.76f
        repeat(8) {
            if (existingX.none { kotlin.math.abs(it - x) < 0.12f }) return@repeat
            x = 0.12f + random.nextFloat() * 0.76f
        }
        return Balloon(
        id = nextId++,
        xFrac = x,
        color = BALLOON_COLORS[random.nextInt(BALLOON_COLORS.size)],
        sizeDp = 56f + random.nextFloat() * 24f,
        speed = 0.88f + random.nextFloat() * 0.24f,
        driftAmplitude = 0.012f + random.nextFloat() * 0.018f,
        driftFrequency = 0.45f + random.nextFloat() * 0.30f,
        driftPhase = random.nextFloat() * (Math.PI.toFloat() * 2f),
        spawnTimeMs = nowMs,
        lifetimeMs = 8800f + random.nextFloat() * 2700f
        )
    }

    /** Fraction (0..100) of the screen height the balloon has risen so far. */
    fun balloonYFracAt(balloon: Balloon, nowMs: Float): Float =
        (nowMs - balloon.spawnTimeMs) * 100f * balloon.speed / balloon.lifetimeMs

    fun balloonYFracAt(balloon: Balloon): Float =
        balloonYFracAt(balloon, elapsedMs)

    val currentElapsedMs: Float
        get() = elapsedMs

    fun balloonXFracAt(balloon: Balloon): Float {
        val ageSeconds = (elapsedMs - balloon.spawnTimeMs) / 1000f
        return (balloon.xFrac +
            kotlin.math.sin(
                ageSeconds * balloon.driftFrequency * Math.PI.toFloat() * 2f + balloon.driftPhase
            ) * balloon.driftAmplitude
            ).coerceIn(0.08f, 0.92f)
    }

    fun popProgress(pop: PopEffect): Float =
        ((elapsedMs - pop.atMs).toFloat() / POP_DURATION_MS).coerceIn(0f, 1f)

    companion object {
        const val GAME_SECONDS = 30
        const val POP_DURATION_MS = 400L

        private const val SPAWN_INTERVAL_MS = 680f
        private const val MAX_BALLOONS = 12

        val BALLOON_COLORS = listOf(
            Color(0xFFEF4B4B), // red
            Color(0xFFF6C64B), // gold
            Color(0xFF5FB4FF), // sky
            Color(0xFF7BE08A), // green
            Color(0xFFB48BE8), // lavender
            Color(0xFFFF8FB6) // pink
        )
    }
}
