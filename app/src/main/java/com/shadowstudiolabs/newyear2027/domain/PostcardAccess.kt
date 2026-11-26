package com.shadowstudiolabs.newyear2027.domain

import com.shadowstudiolabs.newyear2027.data.model.Postcard

object PostcardAccess {

    fun isAccessible(postcard: Postcard, unlockedIds: Set<String>): Boolean =
        postcard.isFree || postcard.id in unlockedIds

    fun requiresRewardedAd(postcard: Postcard, unlockedIds: Set<String>): Boolean =
        !isAccessible(postcard, unlockedIds)

    /** A free card never needs an unlock, even if it is absent from storage. */
    fun sanitizedUnlocks(ids: Set<String>): Set<String> =
        ids.filter { it.matches(Regex("""\d{3}""")) }.toSet()
}
