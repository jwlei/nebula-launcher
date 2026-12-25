package com.supernova.launcher.ui

import android.graphics.PointF
import android.view.View
import com.supernova.launcher.data.DrawerExtras
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.data.SettingEnumSerializer

// Nebula: how the long-press menu opens (Menu animation in Settings).
// MenuMotion plays it; the menu closes the same way whichever is picked.
// openMs: how long the menu as a whole takes to come up, growing from this
// share of its size.
@kotlinx.serialization.Serializable(with = MenuAnimation.Names::class)
enum class MenuAnimation(val openMs: Long, val from: Float) {
    GROW(openMs = 150L, from = 0.95f),

    // Its rows follow one after the other, nearest the arrow first (MenuCascade).
    ROWS(openMs = 100L, from = 0.95f),

    // It is uncovered from its arrow's edge, its rows standing still (MenuBubble.unroll).
    UNROLL(openMs = 180L, from = 1f);

    // What a menu of this style plays: Separate pills are no one slab to unroll.
    fun on(style: PopupMenuStyle): MenuAnimation =
        if (this == UNROLL && style == PopupMenuStyle.PILLS) ROWS else this

    // How solid the menu as a whole is, and how near its size. share: of openMs.
    fun arrived(share: Float): Float =
        Motion.OUT.getInterpolation(share).let { if (this == UNROLL) UnrollMath.solid(it) else it }

    object Names : SettingEnumSerializer<MenuAnimation>("MenuAnimation", entries, GROW)

    companion object {
        fun of(prefs: LauncherPrefs): MenuAnimation = DrawerExtras.of(prefs).menuAnimation
    }
}

// What MenuMotion plays as a menu opens. at: the point it grows out of, in
// the view that is played. speed: Animations.factor. inside: starts what moves
// within the menu, as its first frame is about to be drawn.
internal class MenuOpening(
    val at: PointF,
    val speed: Float,
    val look: MenuAnimation = MenuAnimation.GROW,
    val inside: () -> Unit = {}
)

// One menu's opening. bubble: its slab round the rows, null for separate pills.
internal class MenuEntrance(
    private val rows: MenuRows,
    private val scroller: View,
    private val bubble: MenuBubble?,
    private val style: PopupMenuStyle
) {

    var look: MenuAnimation = MenuAnimation.GROW

    // at: the point it grows out of. above: it stands over its anchor.
    fun opening(at: PointF, above: Boolean, speed: Float): MenuOpening {
        val plays = look.on(style)
        return MenuOpening(at, speed, plays) {
            when (plays) {
                MenuAnimation.GROW -> Unit
                MenuAnimation.ROWS -> rows.cascadeIn(scroller, above, speed)
                MenuAnimation.UNROLL -> bubble?.unroll(above, speed)
            }
        }
    }

    // Has a settings preview open as the menu does. Not its outermost view,
    // whose size the preview's frame sets.
    fun preview(speed: Float) =
        MenuMotion.play(bubble ?: scroller, opening(PointF(bubble?.inset ?: 0f, 0f), above = false, speed))
}
