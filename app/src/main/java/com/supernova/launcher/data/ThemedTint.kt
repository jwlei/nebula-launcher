package com.supernova.launcher.data

// Nebula: how themed icons are drawn: the plate's colour, the glyph's, and
// whether the plate is left off (`bare`), so the glyph stands alone as an
// icon pack of bare glyphs draws its own (see BareGlyph).
data class ThemedTint(val plate: Int, val glyph: Int, val bare: Boolean = false)
