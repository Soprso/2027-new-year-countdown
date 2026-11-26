package com.shadowstudiolabs.newyear2027.domain

object UniqueFileName {

    /**
     * Returns [prefix].[extension] when free, otherwise prefix_2, prefix_3 ...
     * so a second download never overwrites the first.
     */
    fun generate(prefix: String, extension: String, existingNames: Set<String>): String {
        val first = "$prefix.$extension"
        if (first !in existingNames) return first
        var suffix = 2
        while (true) {
            val candidate = "${prefix}_$suffix.$extension"
            if (candidate !in existingNames) return candidate
            suffix++
        }
    }
}
