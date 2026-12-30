package com.jwlei.nebula.ui

import android.view.Gravity
import android.widget.FrameLayout
import androidx.core.view.isVisible
import androidx.recyclerview.widget.RecyclerView
import com.jwlei.nebula.R
import com.jwlei.nebula.data.DrawerExtras
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.SettingEnumSerializer
import com.jwlei.nebula.databinding.PopupFolderBinding
import kotlin.math.ceil
import kotlin.math.roundToInt

// Nebula: how an open folder shows that it has more apps than are in sight
// (Scroll hint and Hint style on the Folders page), whichever way it moves.
// fadeDp: its apps fade out over so much at an edge with more past it.
// arrow: a small arrow points there. stripDp: the apps stop so far from that
// edge, for the arrow alone. Scrollbar and Dots are drawn at the side of a
// folder that moves up and down, under one that moves sideways.
@kotlinx.serialization.Serializable(with = FolderHint.Names::class)
enum class FolderHint(val fadeDp: Int = 0, val arrow: Boolean = false, val stripDp: Int = 0) {
    SOFT_EDGE(fadeDp = 28),
    SOFT_ARROW(fadeDp = 28, arrow = true),
    ARROW_STRIP(arrow = true, stripDp = 20),
    SCROLLBAR,
    DOTS;

    object Names : SettingEnumSerializer<FolderHint>("FolderHint", entries, SOFT_EDGE)
}

// Where the hint goes. Pure, for tests.
internal object FolderHintMath {

    // How many dots a folder that scrolls has: one for each time what is in
    // sight fits in all of it, but no more than most.
    fun dots(extent: Int, range: Int, most: Int = MOST_DOTS): Int =
        if (extent <= 0 || range <= extent) 1 else ceil(range / extent.toFloat()).toInt().coerceAtMost(most)

    // Which of them is lit: the first at the start, the last at the end.
    fun lit(hidden: MenuHintMath.Hidden, dots: Int): Int {
        val past = hidden.above + hidden.below
        return if (past <= 0 || dots <= 1) 0 else (hidden.above.toFloat() / past * (dots - 1)).roundToInt()
    }

    const val MOST_DOTS = 9
}

internal object FolderScrollHint {

    // The room a Folder widget keeps for the dots under its icons.
    const val DOTS_UNDER_DP = 14

    // Null with the hint off. Pages and scrolling each keep a style of their
    // own: pages start with their dots, scrolling with a soft edge.
    fun of(prefs: LauncherPrefs): FolderHint? = DrawerExtras.of(prefs).run {
        style(this, prefs.folders.folderScroll.paged).takeIf { folderScrollHint }
    }

    // The style kept for the one or the other, and with another picked.
    fun style(set: DrawerExtras, paged: Boolean): FolderHint = if (paged) set.folderHintPages else set.folderHintScroll

    fun withStyle(set: DrawerExtras, paged: Boolean, picked: FolderHint): DrawerExtras =
        if (paged) set.copy(folderHintPages = picked) else set.copy(folderHintScroll = picked)

    // The page dots under the apps (FolderPageDots): the Dots of a folder that
    // moves sideways. One that moves up and down has them at its side.
    fun dotsUnder(hint: FolderHint?, scroll: FolderScroll): Boolean = hint == FolderHint.DOTS && !scroll.vertical

    // How much of the apps is out of sight past each end, the way they move.
    fun hidden(list: RecyclerView): MenuHintMath.Hidden =
        if (list.layoutManager?.canScrollVertically() == true) {
            MenuHintMath.hidden(
                list.computeVerticalScrollOffset(), list.computeVerticalScrollExtent(),
                list.computeVerticalScrollRange()
            )
        } else {
            MenuHintMath.hidden(
                list.computeHorizontalScrollOffset(), list.computeHorizontalScrollExtent(),
                list.computeHorizontalScrollRange()
            )
        }

    // A card is used again, so each one is set outright. text: the marks'.
    fun wear(binding: PopupFolderBinding, hint: FolderHint?, scroll: FolderScroll, text: Int) {
        wear(binding.folderGrid, hint, scroll.vertical)
        val drawn = hint != null && (hint.arrow || hint == FolderHint.SCROLLBAR || hint == FolderHint.DOTS)
        val marks = binding.folderGridFrame.findViewById<FolderHintMarks>(R.id.folder_scroll_hint)
            ?: if (drawn) newMarks(binding) else return
        marks.isVisible = drawn
        marks.wear(hint, text)
    }

    // What a list does itself of the hint; the rest is drawn over it
    // (FolderHintMarks). fadeDp: how far its apps fade, for a hint that does.
    fun wear(list: BoundedRecyclerView, hint: FolderHint?, vertical: Boolean, fadeDp: Int = hint?.fadeDp ?: 0) {
        val fade = if (hint != null && hint.fadeDp > 0) list.context.dp(fadeDp) else 0
        list.fadeTop = if (vertical) fade else 0
        list.fadeBottom = list.fadeTop
        list.fadeSides = if (vertical) 0 else fade
        list.strip = list.context.dp(hint?.stripDp ?: 0)
    }

    private fun newMarks(binding: PopupFolderBinding): FolderHintMarks {
        val frame = binding.folderGridFrame
        return FolderHintMarks(frame.context, binding.folderGrid).also {
            it.id = R.id.folder_scroll_hint
            // Over the list, which is in the middle too; as large as it
            // once that is laid out.
            frame.addView(it, FrameLayout.LayoutParams(0, 0, Gravity.CENTER_HORIZONTAL))
        }
    }
}
