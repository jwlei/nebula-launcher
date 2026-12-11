package com.supernova.launcher.ui.theme

import java.util.Locale

// Nebula: colours as hex text, the way the colour picker shows, copies and
// pastes them and the styles store them: "#RRGGBB" (solid) or "#AARRGGBB".
// Pure, for a plain unit test.
object HexColor {

    // The colour in raw, or null. The '#' and spaces round it are optional,
    // so a colour pasted from elsewhere reads too.
    fun parse(raw: String): Int? {
        val hex = digits(raw)
        val value = hex.toLongOrNull(HEX) ?: return null
        return when (hex.length) {
            RGB_DIGITS -> (value or OPAQUE).toInt()
            ARGB_DIGITS -> value.toInt()
            else -> null
        }
    }

    // Whether raw gives an opacity of its own (eight digits).
    fun hasAlpha(raw: String): Boolean = digits(raw).length == ARGB_DIGITS

    fun format(color: Int, withAlpha: Boolean = true): String =
        if (withAlpha) String.format(Locale.ROOT, "#%08X", color)
        else String.format(Locale.ROOT, "#%06X", color and RGB)

    private fun digits(raw: String): String = raw.trim().removePrefix("#")

    private const val HEX = 16
    private const val RGB_DIGITS = 6
    private const val ARGB_DIGITS = 8
    private const val RGB = 0x00FFFFFF
    private const val OPAQUE = 0xFF000000L
}
