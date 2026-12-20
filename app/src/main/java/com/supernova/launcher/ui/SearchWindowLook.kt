package com.supernova.launcher.ui

import android.content.res.ColorStateList
import android.graphics.Color
import android.text.SpannableString
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.view.View
import android.widget.TextView
import androidx.core.graphics.ColorUtils
import androidx.core.widget.ImageViewCompat
import com.supernova.launcher.R
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.data.SearchWindowMode
import com.supernova.launcher.databinding.ViewSearchOverlayBinding
import com.supernova.launcher.search.AccentFold
import com.supernova.launcher.search.SearchResult
import com.supernova.launcher.ui.backdrop.BackdropDrawable
import com.supernova.launcher.ui.theme.ResolvedStyles
import com.supernova.launcher.ui.theme.ResolvedSurface
import com.supernova.launcher.ui.theme.SurfaceId
import com.supernova.launcher.ui.theme.SurfaceShapes

// Nebula: the search window painted from the styles, shared by the window
// (SearchController) and its settings preview (SearchPreview), so the two
// never drift apart. The plate wears the drawer's surface (or the denser
// search plate where blur can't draw, BlurFallback.searchFloored) and the
// pill on it the home search bar's, so the two read as bar-on-drawer the
// way the drawer's own field does. WINDOW mode floats the plate as a
// rounded inset card instead of the full-screen sheet.
object SearchWindowLook {

    // The floating card's side margin and corners.
    const val SIDE_DP = 14f
    private const val RADIUS_DP = 24f

    // The home bar's built-in lift, as SearchBarView draws it.
    const val BAR_SHADOW_DP = 4f
    private const val HINT_ALPHA = 0x99
    private const val GHOST_ALPHA = 0x80

    // The window as this phone shows it: the keyboard's height is only told
    // from Android 11 on (ime() insets), and before that the window on the
    // keyboard is the one at the top.
    fun mode(prefs: LauncherPrefs): SearchWindowMode {
        val told = android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R
        return if (prefs.searchWindowMode == SearchWindowMode.WINDOW_LOW && !told) {
            SearchWindowMode.WINDOW
        } else {
            prefs.searchWindowMode
        }
    }

    fun growsUp(prefs: LauncherPrefs): Boolean = mode(prefs) == SearchWindowMode.WINDOW_LOW

    // The styles Settings offers here.
    fun modes(): List<SearchWindowMode> = SearchWindowMode.entries.filter {
        it != SearchWindowMode.WINDOW_LOW || android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R
    }

    // The field over the list, or under it for the window that grows up,
    // its wider gap toward the card's edge either way.
    fun arrange(ui: ViewSearchOverlayBinding, up: Boolean) {
        val root = ui.root
        val pill = ui.searchPill
        if ((root.indexOfChild(pill) > 0) != up) {
            root.removeView(pill)
            root.addView(pill, if (up) root.childCount else 0)
        }
        val edge = root.resources.getDimensionPixelSize(R.dimen.space_sm)
        val list = root.resources.getDimensionPixelSize(R.dimen.space_xs)
        val params = pill.layoutParams as android.view.ViewGroup.MarginLayoutParams
        params.topMargin = if (up) list else edge
        params.bottomMargin = if (up) edge else list
        pill.layoutParams = params
    }

    fun paint(ui: ViewSearchOverlayBinding, prefs: LauncherPrefs, styles: ResolvedStyles, windowMode: Boolean) {
        val root = ui.root
        val plate = styles.searchWindow
        val bar = styles.of(SurfaceId.SEARCH_BAR)
        if (windowMode) {
            root.background = SurfaceShapes.background(plate.surface, null, root.dp(RADIUS_DP), SurfaceId.DRAWER)
            root.clipToOutline = true
        } else {
            SurfaceShapes.fill(root, plate.surface, SurfaceId.DRAWER)
            root.clipToOutline = false
        }
        ui.searchPill.background = SearchFieldLook.background(root, prefs, bar)
        ui.searchPill.elevation = SearchFieldLook.elevation(root, prefs, bar)
        if (windowMode) SearchFieldLook.clearShadow(ui)
        // A shadow painted round it reaches past it (CastShadow).
        root.clipChildren = (ui.searchPill.background as? BackdropDrawable)?.shadow == null
        paintField(ui, prefs, bar)
    }

    // The results' colours: the plate's text and accent, and the cards'
    // surface under the calculation, the top hit and the feed's cards.
    fun paintResults(adapter: SearchResultsAdapter, cards: CardViewBinder?, styles: ResolvedStyles) {
        val plate = styles.searchWindow
        val card = styles.of(SurfaceId.CARDS)
        adapter.setAppearance(plate.accent, plate.text, card.surface, card.text, plate.textPicked)
        cards?.setAppearance(card.surface, card.text, card.accent, card.outline)
    }

    // Inline completion: when the best match starts with what was typed,
    // its remaining letters appear after the caret, dimmed. The ghost keeps
    // the typed letters as transparent text so the remainder lands exactly
    // where the field's own text ends; it stays hidden when the line would
    // not fit, since the field would scroll and the ghost would not.
    fun complete(ghost: TextView, query: String, results: List<SearchResult>) {
        val label = (results.firstOrNull { it is SearchResult.App } as? SearchResult.App)?.app?.label
        // Accents aside, as the search itself matches ("musi" begins Música);
        // the rest shown is the name's own letters.
        val full = label?.takeIf { query.isNotEmpty() && AccentFold.goesOn(it, query) }
            ?.let { query + it.substring(query.length) }
        val available = ghost.width - ghost.paddingLeft - ghost.paddingRight
        ghost.text = full?.takeIf { available <= 0 || ghost.paint.measureText(it) <= available }?.let {
            SpannableString(it).apply {
                setSpan(ForegroundColorSpan(Color.TRANSPARENT), 0, query.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            }
        }
    }

    private fun paintField(ui: ViewSearchOverlayBinding, prefs: LauncherPrefs, bar: ResolvedSurface) {
        val context = ui.root.context
        val hint = context.getString(R.string.search_hint)
        ui.searchInput.hint = hint.takeIf { prefs.searchWindowHint }
        // With its hint off the field keeps its name for TalkBack, as the drawer's does.
        ui.searchInput.contentDescription = hint.takeIf { !prefs.searchWindowHint }
        ui.searchInput.setTextColor(bar.text)
        ui.searchInput.setHintTextColor(ColorUtils.setAlphaComponent(bar.text, HINT_ALPHA))
        ui.searchGhost.setTextColor(ColorUtils.setAlphaComponent(bar.text, GHOST_ALPHA))
        ui.searchGhost.typeface = ui.searchInput.typeface
        val tint = ColorStateList.valueOf(SearchBarButtons.iconTint(bar.text))
        ImageViewCompat.setImageTintList(ui.searchIcon, tint)
    }
}
