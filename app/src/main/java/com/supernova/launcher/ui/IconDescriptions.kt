package com.supernova.launcher.ui

import android.content.res.Resources
import com.supernova.launcher.R

// Nebula: an icon's spoken name with its badge count. The badge is only
// drawn, so TalkBack never said an app had notifications waiting.
internal fun Resources.withBadgeCount(description: String, count: Int): String =
    if (count > 0) getQuantityString(R.plurals.a11y_badge_count, count, description, count) else description

// A paused app's name with "paused" after it. Its icon is greyed
// (PausedIcon), which is only seen, and a tap on it doesn't open the app.
internal fun Resources.withPaused(description: String, paused: Boolean): String =
    if (paused) getString(R.string.a11y_paused_app, description) else description
