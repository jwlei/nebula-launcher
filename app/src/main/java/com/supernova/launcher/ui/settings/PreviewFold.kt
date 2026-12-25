package com.supernova.launcher.ui.settings

import android.content.Context
import android.widget.ImageButton
import androidx.core.content.edit
import com.supernova.launcher.R
import com.supernova.launcher.ui.dp
import com.supernova.launcher.ui.settings.preview.PreviewPane

// Nebula: the preview over a page's rows. It opens with the page; a swipe up on
// it folds it to a strip with the top of the preview still in it, and a tap on
// the strip or a swipe down opens it. With Fold previews on scroll on, a scroll
// down the rows folds it too, and coming to rest back at the top opens it
// (FoldOnScroll); opened by hand after a scroll folded it, it stays open for
// the visit, as that asks to keep it (PreviewKept). The first fold by a scroll
// says where that is set. The arrow in its corner points the way its tap takes
// the preview (PreviewSigns), which PreviewStand decides with the taps and the
// swipes. Its height is PreviewSize's.
class PreviewFold(
    private val pane: PreviewPane,
    arrow: ImageButton,
    // A bar on the page is held.
    private val held: () -> Boolean,
    // A base duration through the launcher's animation settings
    // (Animations.duration): 0 and it folds at once.
    durationMs: (Long) -> Long
) {
    private val context: Context get() = pane.context
    private val signs = PreviewSigns(pane, arrow, durationMs, ::tap) { act(PreviewAsk.FOLD) }
    private val size = PreviewSize(pane, durationMs) { signs.show(it) }
    private val keeps = PreviewKept()

    val open: Boolean get() = !size.stand.folded

    // Held open however the rows scroll, for this visit to the page.
    val kept: Boolean get() = keeps.kept

    private val scroll = FoldOnScroll()

    init {
        pane.onTap = { tap(size.stand.onTap) }
        pane.onSwipe = { way -> act(size.stand.onSwipe(way)) }
        pane.addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ ->
            size.look()
            signs.fresh = false
        }
    }

    // The most the page's preview takes, at rest and enlarged (PreviewRoom).
    fun fit(rest: Int, large: Int) = size.fit(rest, large)

    // A new page: open at once.
    fun reset(kept: Boolean) {
        signs.fresh = true
        keeps.reset(kept)
        size.reset()
    }

    // Not while a bar is held, or it would move under the finger.
    private fun tap(ask: PreviewAsk) {
        if (!held()) act(ask)
    }

    private fun act(ask: PreviewAsk) {
        when (ask) {
            PreviewAsk.FOLD -> fold(byScroll = false)
            PreviewAsk.OPEN -> unfold(byUser = true)
            PreviewAsk.ENLARGE, PreviewAsk.SHRINK -> size.resize(enlarge = ask == PreviewAsk.ENLARGE)
            PreviewAsk.NONE -> Unit
        }
    }

    // The rows scrolled by dy (down positive). room: how far they can
    // scroll in all. With no more than folding makes room for, they would
    // fit once it folded, and spring back to the top under a folded preview.
    fun onScrolled(dy: Int, room: Int) {
        val freed = pane.height - context.dp(FOLDED_DP)
        val canFold = open && !kept && autoCollapse(context) && room > freed
        if (scroll.scrolled(dy, canFold, busy = keeping || moving) == FoldOnScroll.Ask.FOLD) {
            fold(byScroll = true)
            hintOnce()
        }
    }

    // The rows began to move or came to rest; atTop: at their first row,
    // where a preview a scroll folded opens again. One folded by hand
    // stays as it was put.
    fun onMoved(resting: Boolean, atTop: Boolean) {
        val ask = scroll.moved(resting, atTop, canOpen = !open && keeps.byScroll)
        if (ask == FoldOnScroll.Ask.OPEN) unfold(byUser = false)
    }

    // Once ever, the first time a scroll folds a preview: it can be kept open.
    private fun hintOnce() {
        val state = context.getSharedPreferences(OffSwitch.UI_STATE_PREFS, Context.MODE_PRIVATE)
        if (state.getBoolean(KEY_FOLD_HINT, false)) return
        state.edit { putBoolean(KEY_FOLD_HINT, true) }
        android.widget.Toast.makeText(context, R.string.preview_fold_hint, android.widget.Toast.LENGTH_LONG).show()
    }

    // The page's own scrolling, which keeps a row in place, is under way: no
    // reason to fold.
    internal var keeping = false

    // Still folding or opening, and how much taller it is open.
    val moving: Boolean get() = size.moving
    val openHeight: Int get() = size.openHeight
    val growth: Int get() = openHeight - pane.height

    // A bar on the page moved, or another row changed: its preview shows what
    // it does (HeldRow, which keeps that row in place).
    fun show() {
        if (!open) unfold(byUser = false)
    }

    private fun fold(byScroll: Boolean) {
        keeps.folded(byScroll)
        size.foldTo(context.dp(FOLDED_DP))
    }

    private fun unfold(byUser: Boolean) {
        keeps.opened(byUser, folds = autoCollapse(context))
        size.open()
    }

    companion object {
        private const val FOLDED_DP = 56
        private const val KEY_AUTO_COLLAPSE = "preview_auto_collapse"
        private const val KEY_FOLD_HINT = "preview_fold_hint_shown"

        // The arrow's corner of the card, from its bottom edge: its 24dp disc
        // and its 4dp (activity_settings.xml), and a little for a preview
        // drawn smaller than it is. What is drawn along the bottom keeps
        // above it (the dock's preview, #36).
        const val ROOM_DP = 30

        // Fold previews on scroll: on unless turned off, the rows
        // having the screen once they are scrolled.
        fun autoCollapse(context: Context): Boolean =
            context.getSharedPreferences(OffSwitch.UI_STATE_PREFS, Context.MODE_PRIVATE)
                .getBoolean(KEY_AUTO_COLLAPSE, true)

        fun setAutoCollapse(context: Context, on: Boolean) =
            context.getSharedPreferences(OffSwitch.UI_STATE_PREFS, Context.MODE_PRIVATE)
                .edit { putBoolean(KEY_AUTO_COLLAPSE, on) }
    }
}
