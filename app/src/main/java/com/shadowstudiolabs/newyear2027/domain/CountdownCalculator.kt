package com.shadowstudiolabs.newyear2027.domain

import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.Month
import java.time.ZoneId

sealed interface CountdownState {
    /** A live countdown towards the next 1 January. */
    data class Counting(
        val targetYear: Int,
        val days: Long,
        val hours: Int,
        val minutes: Int,
        val seconds: Int,
        val totalSeconds: Long
    ) : CountdownState

    /** All of 1 January, local time. */
    data class Celebrating(val year: Int) : CountdownState
}

/**
 * Pure, timezone-aware countdown calculator.
 *
 * Rules:
 *  - On 1 January (local date) the celebration message is shown all day.
 *  - On any other day the target is 1 January of the following year.
 *  - The target is never hardcoded, so the countdown rolls forward forever.
 *  - The result is recalculated from an Instant, not accumulated by a timer.
 */
class CountdownCalculator {

    fun calculate(
        now: Instant = Instant.now(),
        zone: ZoneId = ZoneId.systemDefault()
    ): CountdownState {
        val localDate = now.atZone(zone).toLocalDate()

        if (localDate.month == Month.JANUARY && localDate.dayOfMonth == 1) {
            return CountdownState.Celebrating(localDate.year)
        }

        val targetYear = localDate.year + 1
        val target = targetInstant(targetYear, zone)
        val remainingMillis = Duration.between(now, target).toMillis().coerceAtLeast(0L)

        // Ceil to the next whole second so the display reads 00:00:01 for the
        // final second instead of jumping to zero half a second early.
        val totalSeconds = (remainingMillis + 999L) / 1000L
        val days = totalSeconds / 86_400L
        val hours = ((totalSeconds % 86_400L) / 3_600L).toInt()
        val minutes = ((totalSeconds % 3_600L) / 60L).toInt()
        val seconds = (totalSeconds % 60L).toInt()

        return CountdownState.Counting(
            targetYear = targetYear,
            days = days,
            hours = hours,
            minutes = minutes,
            seconds = seconds,
            totalSeconds = totalSeconds
        )
    }

    fun targetInstant(year: Int, zone: ZoneId = ZoneId.systemDefault()): Instant =
        LocalDate.of(year, Month.JANUARY, 1).atStartOfDay(zone).toInstant()

    fun targetYear(now: Instant = Instant.now(), zone: ZoneId = ZoneId.systemDefault()): Int {
        val date = now.atZone(zone).toLocalDate()
        return if (date.month == Month.JANUARY && date.dayOfMonth == 1) date.year else date.year + 1
    }
}
