package com.shadowstudiolabs.newyear2027.domain

object MessageValidator {
    const val MAX_LENGTH = 80
    const val RECOMMENDED_MIN_LENGTH = 60

    /**
     * Truncates on code-point boundaries so an emoji is never split into an
     * invalid surrogate pair.
     */
    fun normalize(input: String): String {
        if (input.codePointCount(0, input.length) <= MAX_LENGTH) return input
        val end = input.offsetByCodePoints(0, MAX_LENGTH)
        return input.substring(0, end)
    }

    fun isValid(input: String): Boolean =
        input.codePointCount(0, input.length) <= MAX_LENGTH

    fun length(input: String): Int = input.codePointCount(0, input.length)

    fun isBlank(input: String): Boolean = input.isBlank()

    fun isRecommendedLength(input: String): Boolean {
        val count = length(input)
        return count in RECOMMENDED_MIN_LENGTH..MAX_LENGTH
    }
}
