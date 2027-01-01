package com.jwlei.nebula.ui.settings.preview

import com.jwlei.nebula.ui.settings.preview.PreviewMenuRows.Row
import com.jwlei.nebula.ui.settings.preview.PreviewMenuRows.Shown

// Nebula: the few of the menu's rows its preview has at rest over its page:
// enough for its shape, its cards and its icons. The notification and the
// shortcut, which have a look of their own, and of the others the ones just
// ticked in Menu rows before the ones that are always there. Pure, for tests.
internal class PreviewMenuPick {

    private var last: Shown? = null
    private var fresh: Set<Row> = emptySet()

    // Its page was left.
    fun leave() {
        last = null
        fresh = emptySet()
    }

    // rows: how many there is room for. locked: the ones a lock blocks come first.
    fun few(shown: Shown, rows: Int = ROWS, locked: Boolean = false): Shown {
        val before = last
        if (before != null && before != shown) fresh = shown.rows.toSet() - before.rows.toSet()
        last = shown
        val room = rows - listOf(shown.notification, shown.shortcut).count { it }
        val picked = shown.rows.sortedByDescending {
            if (locked) it in PreviewMenuRows.blocked else it in fresh
        }.take(room)
        return shown.copy(rows = shown.rows.filter { it in picked })
    }

    companion object {
        const val ROWS = 5
    }
}
