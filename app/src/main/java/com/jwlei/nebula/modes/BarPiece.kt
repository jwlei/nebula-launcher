package com.jwlei.nebula.modes

import android.annotation.SuppressLint
import android.content.Context
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.ui.SearchBarConfig
import com.jwlei.nebula.ui.SearchBarHeight
import com.jwlei.nebula.ui.SearchBarView
import com.jwlei.nebula.ui.TouchRoom
import com.jwlei.nebula.ui.dp
import com.jwlei.nebula.ui.theme.Styles
import com.jwlei.nebula.ui.theme.SurfaceId
import com.jwlei.nebula.ui.theme.SurfaceShadows

// Nebula: the home search bar as a piece of a home screen (the bar's placement
// WIDGET), moved, resized and nudged as a widget is. It is the home bar itself
// (SearchBarView), as wide as the piece and at its own height (SearchBarHeight) in the middle, or
// the piece's where that is less. Held, the piece's menu opens (HomePieceFrame);
// the bar's own long press, which a screen reader makes, opens it too.
@SuppressLint("ViewConstructor") // Only ever made in code.
class BarPiece(context: Context, prefs: () -> LauncherPrefs, onTap: (View) -> Unit) : HomePieceFrame(context) {

    private val bar = SearchBarView(context)

    // What a screen reader lands on, for the piece's move and resize actions.
    val handle: View get() = bar

    // What it last wore: a state that changed nothing of the bar's costs nothing.
    private var worn: LauncherPrefs? = null

    // How tall the bar is where the piece has the room, in dp.
    private var tallDp = SearchBarHeight.DEFAULT_DP

    init {
        bar.prefs = prefs
        bar.onTap = { onTap(bar) }
        bar.onLongPress = { onHold(this) }
        addView(bar, LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, context.dp(tallDp), Gravity.CENTER_VERTICAL))
        TouchRoom.attachBar(this, bar, bar::buttons)
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val room = MeasureSpec.getSize(heightMeasureSpec)
        val bounded = MeasureSpec.getMode(heightMeasureSpec) != MeasureSpec.UNSPECIFIED && room > 0
        val height = if (bounded) minOf(context.dp(tallDp), room) else context.dp(tallDp)
        if (bar.layoutParams.height != height) bar.layoutParams.height = height
        super.onMeasure(widthMeasureSpec, heightMeasureSpec)
    }

    fun wear(prefs: LauncherPrefs) {
        if (prefs === worn) return
        worn = prefs
        val config = SearchBarConfig.decode(prefs.search.searchBarConfig).desktop
        val tall = SearchBarHeight.of(context, config)
        if (tall != tallDp) {
            tallDp = tall
            requestLayout()
        }
        bar.apply(
            config,
            Styles.resolve(context, prefs).of(SurfaceId.SEARCH_BAR),
            SurfaceShadows.of(prefs, SurfaceId.SEARCH_BAR),
            tall
        )
    }

    // The wallpaper's colours changed, with no change to the settings.
    fun forget() {
        worn = null
    }
}
