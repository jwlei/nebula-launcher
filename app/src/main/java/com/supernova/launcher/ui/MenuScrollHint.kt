package com.supernova.launcher.ui

import com.supernova.launcher.data.DrawerExtras
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.data.SettingEnumSerializer

// Nebula: how the long-press menu shows that it has more rows than it has
// room for (Scroll hint on its page). MenuHintPaint draws it.
// takesDp: how much of the rows it takes at an edge with more past it. fades:
// they fade out over that much, else they stop there. arrow: one points there.
@kotlinx.serialization.Serializable(with = MenuHintLook.Names::class)
enum class MenuHintLook(val takesDp: Int = 0, val fades: Boolean = false, val arrow: Boolean = false) {
    SOFT_EDGE(takesDp = 28, fades = true),
    SOFT_ARROW(takesDp = 28, fades = true, arrow = true),
    ARROW_STRIP(takesDp = 20, arrow = true),
    SCROLLBAR,

    // Nothing drawn: the menu's height ends it halfway through a row (MenuCutRow).
    CUT_ROW;

    object Names : SettingEnumSerializer<MenuHintLook>("MenuHintLook", entries, SOFT_EDGE)

    companion object {
        // Null with the hint off.
        fun of(prefs: LauncherPrefs): MenuHintLook? =
            DrawerExtras.of(prefs).run { menuHintLook.takeIf { menuScrollHint } }
    }
}

// Where the hint goes, in pixels down the menu. Pure, for tests.
internal object MenuHintMath {

    // How much of the rows is out of sight past each edge.
    data class Hidden(val above: Int, val below: Int) {
        val any: Boolean get() = above > 0 || below > 0
    }

    // rows: how tall they are in all, in a menu so high, scrolled so far.
    fun hidden(scrolled: Int, height: Int, rows: Int): Hidden {
        val most = (rows - height).coerceAtLeast(0)
        val above = scrolled.coerceIn(0, most)
        return Hidden(above, most - above)
    }

    // What an edge takes of the rows: none of them show in the first cut
    // pixels, and they fade in over the next fade.
    data class Edge(val cut: Float, val fade: Float)

    // It takes no more than is hidden past it, so it is gone as the end is
    // reached, and no row jumps on the way there.
    fun edge(hidden: Int, cut: Float, fade: Float): Edge {
        val most = cut + fade
        if (hidden <= 0 || most <= 0f) return Edge(0f, 0f)
        val share = (hidden / most).coerceAtMost(1f)
        return Edge(cut * share, fade * share)
    }

    // The arrow's: 0 with no more than gone hidden, 1 from twice that.
    fun shade(hidden: Int, gone: Float): Float = ((hidden - gone) / gone).coerceIn(0f, 1f)

    data class Thumb(val top: Float, val length: Float)

    // On a track so long, for a menu so high: as long as its share of the
    // rows, but at least shortest.
    fun thumb(track: Float, height: Int, hidden: Hidden, shortest: Float): Thumb {
        val past = hidden.above + hidden.below
        if (past <= 0 || track <= 0f) return Thumb(0f, track.coerceAtLeast(0f))
        val length = (track * height / (height + past)).coerceAtLeast(shortest).coerceAtMost(track)
        return Thumb((track - length) * hidden.above / past, length)
    }
}
