package com.shadowstudiolabs.newyear2027.data.model

data class AppSettings(
    val musicEnabled: Boolean = true,
    val unlockedCardIds: Set<String> = emptySet()
)
