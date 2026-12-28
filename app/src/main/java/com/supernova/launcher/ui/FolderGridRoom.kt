package com.supernova.launcher.ui

import android.content.Context
import android.view.View
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

// Nebula: how tall an open folder's apps may stand, from the screen it opens on
// and its card. FolderPopup asks as it opens one, and Settings' preview for as
// many rows as that would show (FolderRowsFit). dp: dp to px.
internal class FolderGridRoom(private val screen: Screen, private val card: Card, private val dp: (Int) -> Int) {

    // height: the display's as the app is told it; window: the launcher's own,
    // under the bars. dockTop: from the window's top, null with no dock to
    // stay above. In px.
    data class Screen(
        val height: Int,
        val upright: Boolean,
        val window: Int,
        val barTop: Int,
        val barBottom: Int,
        val dockTop: Int?
    ) {
        companion object {
            // The bars are the window's that view is in: the card's has the
            // same, and is not told of them until it is up.
            fun of(context: Context, view: View, dockTop: Int?): Screen {
                val bars = ViewCompat.getRootWindowInsets(view)?.getInsets(BARS) ?: Insets.NONE
                val metrics = context.resources.displayMetrics
                return Screen(
                    metrics.heightPixels, metrics.widthPixels <= metrics.heightPixels,
                    view.rootView.height, bars.top, bars.bottom, dockTop
                )
            }

            private val BARS = WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
        }
    }

    // immersive: full screen; fill: with no margin round it either. around:
    // what stands on the card beside the apps, its own padding and the name row.
    class Card(val immersive: Boolean, val fill: Boolean, val named: Boolean, val around: Int)

    // A card that fills the screen covers the dock too.
    private val dockTop = screen.dockTop.takeUnless { card.fill }

    // A full-screen card centres between the bars and, over the dock, above it.
    val dockClearance: Int = dockTop?.let { screen.window - it + dp(DOCK_GAP_DP) } ?: 0

    // The room above the dock by a guess on the low side, which upright keeps
    // a long folder at the rows it always had (FolderPopup.gridHeight).
    private val aboveDock: Int? = dockTop?.let {
        it - dp(STATUS_ROOM_DP) - dp(DOCK_GAP_DP) - 2 * dp(CARD_MARGIN_DP) -
            dp(if (card.named) CARD_CHROME_DP else CARD_PADDING_DP)
    }

    // The room measured: the window between its bars and above the dock, less
    // the margin the card keeps there and what else stands on it. With 72% of
    // the screen alone, a card that fills one on its side cut off its last
    // labels and the dots.
    private val room: Int = run {
        val margin = dp(if (card.immersive) FULL_MARGIN_DP else CARD_MARGIN_DP)
        val outside = when {
            card.fill -> screen.barTop + screen.barBottom
            card.immersive -> screen.barTop + maxOf(screen.barBottom, dockClearance) + 2 * margin
            else -> screen.barTop + margin + maxOf(screen.barBottom + margin, dockClearance)
        }
        screen.window - outside - card.around
    }

    // Window folders cap at 60% of the screen so long folders scroll; a
    // full-screen one gets most of the height. strip: what stands between the
    // apps and the name (the page dots).
    fun height(strip: Int = 0): Int = FolderPopup.gridHeight(
        (screen.height * if (card.immersive) FULL_SHARE else CARD_SHARE).toInt(),
        room - strip, aboveDock?.minus(strip), screen.upright
    ).coerceAtLeast(dp(MIN_GRID_DP))

    companion object {
        // A window card's distance from the screen's edges, wide enough for
        // its shadow to fade out inside the window.
        const val CARD_MARGIN_DP = 20

        // A full-screen card's.
        const val FULL_MARGIN_DP = 24

        // Between a card and the dock it stays above.
        const val DOCK_GAP_DP = 8

        private const val CARD_SHARE = 0.6f
        private const val FULL_SHARE = 0.72f

        // Estimates for the room above the dock: the status bar, the title row
        // with the card's padding, the padding alone. And the least grid left
        // to scroll in.
        private const val STATUS_ROOM_DP = 48
        private const val CARD_CHROME_DP = 88
        private const val CARD_PADDING_DP = 32
        private const val MIN_GRID_DP = 96

        // How far up from the screen's foot the dock's top was when the home
        // screen was last left, for Settings, which has no dock to measure.
        // Null until then: a folder's preview then reckons with none.
        var lastDock: Int? = null
            private set

        // onScreen: the dock's top (LauncherActivity.dockTopOnScreen), null
        // while it is out of sight, which says nothing of its size.
        fun noteDock(root: View, onScreen: Int?) {
            if (onScreen == null) return
            val foot = IntArray(2).also(root.rootView::getLocationOnScreen)[1] + root.rootView.height
            lastDock = foot - onScreen
        }
    }
}
