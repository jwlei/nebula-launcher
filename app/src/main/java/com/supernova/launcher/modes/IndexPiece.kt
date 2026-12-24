package com.supernova.launcher.modes

import android.annotation.SuppressLint
import android.content.Context
import android.view.View
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.ui.IndexReveal
import com.supernova.launcher.ui.IndexSearchPanel
import com.supernova.launcher.ui.LauncherViewModel
import com.supernova.launcher.ui.LetterApps
import com.supernova.launcher.ui.SupernovaPopupMenu
import com.supernova.launcher.ui.theme.Styles
import com.supernova.launcher.ui.theme.SurfaceId

// Nebula: Search by index as a piece of the home screen: the drawer's own
// panel (IndexSearchPanel), with its settings, on a plate of its own.
@SuppressLint("ViewConstructor") // Only ever made in code.
class IndexPiece(
    context: Context,
    private val viewModel: LauncherViewModel,
    private val host: HomePieces.Host
) : HomePieceFrame(context) {

    // Until Back, Home or the launcher left for an app.
    private var showsHidden = false
    private val apps = host.indexList(::getWidth)
    private val panel = IndexSearchPanel(this, object : IndexSearchPanel.Host {
        override fun prefs() = viewModel.state.value.prefs
        override val hiddenShown get() = showsHidden
        override fun toggleHidden() {
            showsHidden = !showsHidden
        }
        override fun showMenu(anchor: View, rows: (SupernovaPopupMenu) -> Unit) =
            this@IndexPiece.apps.showMenu(anchor, rows)
        override fun letters(reveal: IndexReveal) = reveal.letters(viewModel, apps.across())
        override fun appList(apps: LetterApps, update: Boolean, room: Int): View =
            this@IndexPiece.apps.show(apps, update, room)
        override fun allApps() = host.openDrawer()
        // The panel stays up: a press beside it goes back to the letters.
        override fun close() {
            back()
        }
        override fun textColor() = Styles.resolve(context, prefs()).of(SurfaceId.INDEX).text
        override fun bottomInset() = 0
    })

    fun wear(prefs: LauncherPrefs) {
        wearSurface(Styles.resolve(context, prefs).of(SurfaceId.INDEX), SurfaceId.INDEX, RADIUS_DP)
        if (panel.isShowing) panel.refresh() else panel.show()
    }

    fun redrawIcons(changed: com.supernova.launcher.ui.ChangedApps) = apps.redraw(changed)

    // From a letter to the tiles, then the hidden and private apps away.
    // aloud: for a screen reader, not as the launcher is left for an app.
    fun back(aloud: Boolean = true): Boolean = panel.back(aloud) || panel.menu.putAway()

    val canGoBack: Boolean get() = panel.isShowing && !panel.isOnTiles || panel.menu.reveal.any

    override fun onWindowVisibilityChanged(visibility: Int) {
        super.onWindowVisibilityChanged(visibility)
        if (visibility != VISIBLE) panel.menu.putAway()
    }

    fun canScroll(direction: Int): Boolean = panel.scroller?.canScrollVertically(direction) == true

    // An open letter's apps have a hold of their own, as has the drawer's
    // button; the letters don't.
    override fun holdsAt(x: Float, y: Float): Boolean = panel.isOnTiles && !panel.menu.takes(this, x, y)

    // The tiles are sized by the width.
    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        if (w != oldw) post(panel::refresh)
    }

    private companion object {
        const val RADIUS_DP = 24f
    }
}
