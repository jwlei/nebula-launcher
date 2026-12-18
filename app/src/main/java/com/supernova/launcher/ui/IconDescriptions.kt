package com.supernova.launcher.ui

import android.content.res.Resources
import com.supernova.launcher.R

// Nebula: an icon's spoken name with its badge count. The badge is only
// drawn, so TalkBack never said an app had notifications waiting.
internal fun Resources.withBadgeCount(description: String, count: Int): String =
    if (count > 0) getQuantityString(R.plurals.a11y_badge_count, count, description, count) else description
