package com.supernova.launcher.ui.settings

import android.view.View
import com.supernova.launcher.ui.Motion

// Nebula: a fold's arrow turns as its rows open or close. Only for the row
// it last showed: a view handed to another row takes that one's side at once.
object ChevronTurn {
    private const val OPEN_DEGREES = 180f

    private class Shown(val item: SettingItem, val open: Boolean)

    // durationMs: 0 with the launcher's animations off.
    fun set(chevron: View, item: SettingItem, open: Boolean, durationMs: Long) {
        val before = (chevron.tag as? Shown)?.takeIf { it.item === item }
        if (before?.open == open) return
        chevron.tag = Shown(item, open)
        chevron.animate().cancel()
        val degrees = if (open) OPEN_DEGREES else 0f
        if (before == null || durationMs <= 0L) {
            chevron.rotation = degrees
        } else {
            chevron.animate().rotation(degrees).setDuration(durationMs).setInterpolator(Motion.OUT).start()
        }
    }
}
