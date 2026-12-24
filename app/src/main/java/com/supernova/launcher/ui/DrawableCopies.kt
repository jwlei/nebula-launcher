package com.supernova.launcher.ui

import android.content.res.Resources
import android.graphics.drawable.Drawable

// Nebula: a cached icon is shared, so a view that sizes or tints one takes a
// copy. resources: for one drawn at their density.
internal fun Drawable.ownCopy(resources: Resources? = null): Drawable =
    constantState?.newDrawable(resources)?.mutate() ?: this
