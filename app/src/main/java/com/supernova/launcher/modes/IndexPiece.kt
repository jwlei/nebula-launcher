package com.supernova.launcher.modes

import android.annotation.SuppressLint
import android.content.Context
import android.view.View
import com.supernova.launcher.data.LaunchableApp
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.ui.IndexSearchPanel
import com.supernova.launcher.ui.LauncherViewModel
import com.supernova.launcher.ui.backdrop.Backdrop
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

    private val apps = host.indexList(::getWidth)
    private val panel = IndexSearchPanel(this, object : IndexSearchPanel.Host {
        override fun prefs() = viewModel.state.value.prefs
        override fun apps() = viewModel.visibleApps()
        override fun appList(apps: List<LaunchableApp>, update: Boolean): View =
            this@IndexPiece.apps.show(apps, update)
        override fun allApps() = host.openDrawer()
        // The panel stays up: a press beside it goes back to the letters.
        override fun close() {
            back()
        }
        override fun textColor() = Styles.resolve(context, prefs()).of(SurfaceId.INDEX).text
        override fun bottomInset() = 0
    })

    fun wear(prefs: LauncherPrefs) {
        background = plateOf(Styles.resolve(context, prefs).of(SurfaceId.INDEX).surface, RADIUS_DP)
        Backdrop.apply(this, SurfaceId.INDEX)
        if (panel.isShowing) panel.refresh() else panel.show()
    }

    fun redrawIcons() = apps.redraw()

    fun back(): Boolean = panel.back()

    fun canScroll(direction: Int): Boolean = panel.scroller?.canScrollVertically(direction) == true

    // An open letter's apps have a hold of their own; the letters don't.
    override fun holdsAt(x: Float, y: Float): Boolean = panel.isOnTiles

    // The tiles are sized by the width.
    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        if (w != oldw) post(panel::refresh)
    }

    private companion object {
        const val RADIUS_DP = 24f
    }
}
