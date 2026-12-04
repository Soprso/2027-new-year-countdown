package com.shadowstudiolabs.newyear2027.data.model

import com.shadowstudiolabs.newyear2027.domain.AppTheme

data class AppSettings(
    val musicEnabled: Boolean = true,
    val unlockedCardIds: Set<String> = emptySet(),
    val theme: AppTheme = AppTheme.DEFAULT
)
