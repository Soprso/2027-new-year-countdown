package com.shadowstudiolabs.newyear2027.data

import com.shadowstudiolabs.newyear2027.data.model.PostcardPolicy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PostcardPolicyTest {

    @Test
    fun exactlyFiveCardsAreFreeByDefault() {
        val freeCount = (1..PostcardPolicy.TOTAL_CARDS).count(PostcardPolicy::isFree)

        assertEquals(5, PostcardPolicy.FREE_CARDS)
        assertEquals(5, freeCount)
        (1..5).forEach { assertTrue(PostcardPolicy.isFree(it)) }
        (6..PostcardPolicy.TOTAL_CARDS).forEach {
            assertFalse(PostcardPolicy.isFree(it))
            assertTrue(PostcardPolicy.isLockedByDefault(it))
        }
    }
}
