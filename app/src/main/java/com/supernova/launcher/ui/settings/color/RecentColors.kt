package com.supernova.launcher.ui.settings.color

import android.content.Context
import androidx.core.content.edit
import com.supernova.launcher.ui.theme.HexColor

// Nebula: the last few colours made in the picker, newest first, for its
// Palette tab. Kept where the old custom colour rows kept theirs, so the
// list carries over.
internal object RecentColors {

    private const val COUNT = 8
    private const val STATE_PREFS = "custom_color_state"
    private const val KEY = "recent"

    fun read(context: Context): List<Int> = runCatching {
        prefs(context).getString(KEY, "").orEmpty().split(',').mapNotNull(HexColor::parse)
    }.getOrDefault(emptyList())

    fun add(context: Context, color: Int) {
        val list = (listOf(color) + read(context).filter { it != color }).take(COUNT)
        runCatching {
            prefs(context).edit { putString(KEY, list.joinToString(",") { HexColor.format(it, withAlpha = false) }) }
        }
    }

    private fun prefs(context: Context) = context.getSharedPreferences(STATE_PREFS, Context.MODE_PRIVATE)
}
