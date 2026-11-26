package com.shadowstudiolabs.newyear2027.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RewardGrantPolicyTest {

    @Test
    fun earnedRewardGrantsOnlyTheRequestedCard() {
        assertEquals(
            "card_017",
            RewardGrantPolicy.grantedCardId(
                event = RewardEvent.Earned(amount = 1, type = "postcard"),
                requestedCardId = "card_017"
            )
        )
    }

    @Test
    fun dismissalDoesNotGrantCard() {
        assertNull(
            RewardGrantPolicy.grantedCardId(
                event = RewardEvent.Dismissed,
                requestedCardId = "card_017"
            )
        )
    }

    @Test
    fun failedAdDoesNotGrantCard() {
        assertNull(
            RewardGrantPolicy.grantedCardId(
                event = RewardEvent.FailedToShow("failed"),
                requestedCardId = "card_017"
            )
        )
    }
}
