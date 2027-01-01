package com.jwlei.nebula.data

import kotlinx.serialization.Serializable

private const val HOUR_MS = 60L * 60 * 1000
private const val DAY_MS = 24 * HOUR_MS
private const val WEEK_MS = 7 * DAY_MS

// Nebula: how long the dot on a new app stays while the app isn't opened from
// Nebula (Settings' New app dot fades). One opened from elsewhere, or a
// keyboard, never is.
@Serializable(with = NewAppDot.Names::class)
enum class NewAppDot(val ms: Long) {
    HOUR(HOUR_MS),
    DAY(DAY_MS),
    WEEK(WEEK_MS),
    NEVER(Long.MAX_VALUE);

    object Names : SettingEnumSerializer<NewAppDot>("NewAppDot", entries, NEVER)
}
