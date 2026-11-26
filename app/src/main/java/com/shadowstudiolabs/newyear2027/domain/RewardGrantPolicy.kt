package com.shadowstudiolabs.newyear2027.domain

/**
 * The only place a rewarded-ad outcome becomes an unlock.
 * Dismissing or failing to show an ad can never produce a grant.
 */
sealed interface RewardEvent {
    data class Earned(val amount: Int, val type: String) : RewardEvent
    data object Dismissed : RewardEvent
    data class FailedToShow(val message: String) : RewardEvent
}

object RewardGrantPolicy {
    fun grantedCardId(event: RewardEvent, requestedCardId: String): String? =
        when (event) {
            is RewardEvent.Earned -> requestedCardId
            RewardEvent.Dismissed, is RewardEvent.FailedToShow -> null
        }
}
