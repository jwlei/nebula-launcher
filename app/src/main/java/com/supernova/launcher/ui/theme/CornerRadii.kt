package com.supernova.launcher.ui.theme

import android.graphics.drawable.GradientDrawable
import android.os.Build

// A drawable's eight corner radii, or null for one with a single radius.
// Before Android 10 the platform's getter clones its array without looking,
// and throws for a drawable that never had one: read them through here.
internal fun GradientDrawable.radiiOrNull(): FloatArray? =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) cornerRadii
    else runCatching { cornerRadii }.getOrNull()
