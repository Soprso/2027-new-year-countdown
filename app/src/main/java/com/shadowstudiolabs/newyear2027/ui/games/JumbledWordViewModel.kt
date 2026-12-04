package com.shadowstudiolabs.newyear2027.ui.games

import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shadowstudiolabs.newyear2027.data.local.JumbledWordProgressStore
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** Which moment of the Jumbled Word game the UI is in. */
enum class JumbledPhase {
    /** An active level is being solved. */
    Playing,

    /** All 50 levels are complete. */
    Completed
}

/** Short-lived validation feedback for the answer box. */
enum class JumbledFeedback {
    None, Correct, Incorrect
}

/**
 * Game state for Jumbled Word. The word list lives in [JumbledWords] and only
 * the furthest completed level is persisted through [JumbledWordProgressStore],
 * so the player always resumes from the next unsolved level.
 *
 * Progress is read **once** on creation (via [first]) rather than observed as a
 * live Flow. That matters: a correct answer persists immediately, and watching
 * the store would let that very write re-drive the board before the success
 * animation has had time to play.
 */
class JumbledWordViewModel(
    private val progressStore: JumbledWordProgressStore
) : ViewModel() {

    val phase = mutableStateOf(JumbledPhase.Playing)
    val currentLevel = mutableIntStateOf(1)
    val jumbled = mutableStateOf(JumbledWords.jumbledFor(1))
    val answer = mutableStateOf("")
    val feedback = mutableStateOf(JumbledFeedback.None)

    /** False while a correct answer is auto-advancing; blocks re-submission. */
    val canSubmit = mutableStateOf(true)

    /** Increments on every wrong answer so the UI can replay a shake. */
    val shakeTrigger = mutableIntStateOf(0)

    init {
        viewModelScope.launch {
            val completed = progressStore.highestCompletedLevel.first()
            startFrom(completed)
        }
    }

    /** Start from the next unsolved level, or the completion screen. */
    private fun startFrom(completed: Int) {
        canSubmit.value = true
        shakeTrigger.value = 0
        if (completed >= JumbledWords.TOTAL) {
            phase.value = JumbledPhase.Completed
            currentLevel.intValue = JumbledWords.TOTAL
        } else {
            val level = (completed + 1).coerceIn(1, JumbledWords.TOTAL)
            phase.value = JumbledPhase.Playing
            currentLevel.intValue = level
            jumbled.value = JumbledWords.jumbledFor(level)
        }
        answer.value = ""
        feedback.value = JumbledFeedback.None
    }

    fun onAnswerChanged(text: String) {
        answer.value = text
        if (feedback.value == JumbledFeedback.Incorrect) {
            feedback.value = JumbledFeedback.None
        }
    }

    /**
     * Validate the current answer. Input is trimmed of whitespace and compared
     * case-insensitively.
     *
     * A correct answer is held on the "Correct" feedback state for the full
     * [SUCCESS_DELAY_MS] (the success animation window) before [advance] moves
     * to the next level; [canSubmit] is false for that entire window so no tap
     * or key can skip the level. A wrong answer only nudges the player to try
     * again — it never restarts the level.
     */
    fun submit() {
        if (phase.value != JumbledPhase.Playing || !canSubmit.value) return
        val normalised = answer.value.trim().replace(Regex("\\s"), "")
        val target = JumbledWords.answerAt(currentLevel.intValue)
        when {
            normalised.isEmpty() -> Unit
            normalised.equals(target, ignoreCase = true) -> {
                // Lock the board immediately so duplicate taps cannot
                // re-enter this path or launch a second transition.
                canSubmit.value = false
                feedback.value = JumbledFeedback.Correct
                viewModelScope.launch {
                    // Persist first, then hold the success state. The write
                    // here does not re-drive the board because we are no
                    // longer observing the store live.
                    progressStore.completeLevel(currentLevel.intValue)
                    delay(SUCCESS_DELAY_MS)
                    advance()
                }
            }
            else -> {
                feedback.value = JumbledFeedback.Incorrect
                shakeTrigger.intValue++
            }
        }
    }

    private fun advance() {
        val finished = currentLevel.intValue
        if (finished >= JumbledWords.TOTAL) {
            phase.value = JumbledPhase.Completed
            feedback.value = JumbledFeedback.None
            canSubmit.value = true
            return
        }
        val next = finished + 1
        currentLevel.intValue = next
        jumbled.value = JumbledWords.jumbledFor(next)
        answer.value = ""
        feedback.value = JumbledFeedback.None
        canSubmit.value = true
    }

    /** Restart from level 1 after a full completion. */
    fun playAgain() {
        viewModelScope.launch { progressStore.resetProgress() }
        phase.value = JumbledPhase.Playing
        currentLevel.intValue = 1
        jumbled.value = JumbledWords.jumbledFor(1)
        answer.value = ""
        feedback.value = JumbledFeedback.None
        canSubmit.value = true
        shakeTrigger.value = 0
    }

    companion object {
        /** How long the success animation stays on screen before advancing. */
        private const val SUCCESS_DELAY_MS = 2500L
    }
}
