package com.supernova.launcher.data

import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.Drawable

// The plate behind a themed icon's glyph. Glass knows it by this type: it
// tints the pane with the plate's colour and draws the glyph whole, rather
// than reading the glyph for a tile of its own to clear.
class ThemedPlate(color: Int) : ColorDrawable(color)

// Nebula: whether a drawable is a themed icon's look (ThemedIconPainter): its
// glyph alone, or a glyph on this plate.
fun Drawable.isThemedLook(): Boolean = this is BareGlyph || (this as? AdaptiveIconDrawable)?.background is ThemedPlate
