package com.supernova.launcher.ui

import android.content.Context
import android.graphics.drawable.Drawable
import androidx.core.content.withStyledAttributes

// Nebula: the theme's press ripple kept to the view's bounds, beside
// PressScale.borderlessRipple, which spreads past them.
internal fun Context.boundedRipple(): Drawable? {
    var ripple: Drawable? = null
    withStyledAttributes(attrs = intArrayOf(android.R.attr.selectableItemBackground)) {
        ripple = getDrawable(0)
    }
    return ripple
}
