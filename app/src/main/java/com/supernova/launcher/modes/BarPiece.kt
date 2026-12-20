package com.supernova.launcher.modes

import android.annotation.SuppressLint
import android.content.Context
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.ui.SearchBarConfig
import com.supernova.launcher.ui.SearchBarView
import com.supernova.launcher.ui.dp
import com.supernova.launcher.ui.theme.Styles
import com.supernova.launcher.ui.theme.SurfaceId
import com.supernova.launcher.ui.theme.SurfaceShadows

// Nebula: the home search bar put on a home screen as a piece (the bar's
// placement WIDGET), where it is moved, resized and nudged as a widget is.
// It is the home bar itself (SearchBarView), as wide as the piece and at
// the bar's own height in the middle of it, or the piece's where that is
// less. Held, the piece's menu opens (HomePieceFrame); the bar's own long
// press, which a screen reader makes, opens it too.
@SuppressLint("ViewConstructor") // Only ever made in code.
class BarPiece(context: Context, prefs: () -> LauncherPrefs, onTap: () -> Unit) : HomePieceFrame(context) {

    private val bar = SearchBarView(context)

    // What a screen reader lands on, for the piece's move and resize actions.
    val handle: View get() = bar

    // What it last wore: a state that changed nothing of the bar's costs nothing.
    private var worn: LauncherPrefs? = null

    init {
        bar.prefs = prefs
        bar.onTap = onTap
        bar.onLongPress = { onHold(this) }
        addView(bar, LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, context.dp(BAR_DP), Gravity.CENTER_VERTICAL))
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val room = MeasureSpec.getSize(heightMeasureSpec)
        val bounded = MeasureSpec.getMode(heightMeasureSpec) != MeasureSpec.UNSPECIFIED && room > 0
        val height = if (bounded) minOf(context.dp(BAR_DP), room) else context.dp(BAR_DP)
        if (bar.layoutParams.height != height) bar.layoutParams.height = height
        super.onMeasure(widthMeasureSpec, heightMeasureSpec)
    }

    fun wear(prefs: LauncherPrefs) {
        if (prefs === worn) return
        worn = prefs
        bar.apply(
            SearchBarConfig.decode(prefs.searchBarConfig).desktop,
            Styles.resolve(context, prefs).of(SurfaceId.SEARCH_BAR),
            SurfaceShadows.of(prefs, SurfaceId.SEARCH_BAR)
        )
    }

    // The wallpaper's colours changed, with no change to the settings.
    fun forget() {
        worn = null
    }

    private companion object {
        // The fixed bar's height (activity_launcher.xml).
        const val BAR_DP = 56
    }
}
