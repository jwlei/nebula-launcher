package com.supernova.launcher.ui

import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.drawable.Drawable
import android.text.SpannableString
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.view.View
import android.widget.TextView
import androidx.core.graphics.ColorUtils
import androidx.core.widget.ImageViewCompat
import com.supernova.launcher.R
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.databinding.ViewSearchOverlayBinding
import com.supernova.launcher.search.AccentFold
import com.supernova.launcher.search.SearchResult
import com.supernova.launcher.ui.backdrop.BackdropDrawable
import com.supernova.launcher.ui.backdrop.CastShadow
import com.supernova.launcher.ui.theme.ResolvedStyles
import com.supernova.launcher.ui.theme.ResolvedSurface
import com.supernova.launcher.ui.theme.SurfaceBorder
import com.supernova.launcher.ui.theme.SurfaceGradients
import com.supernova.launcher.ui.theme.SurfaceId
import com.supernova.launcher.ui.theme.SurfaceShadows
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
    private const val WIRE_DP = 2f
    private const val HINT_ALPHA = 0x99
    private const val GHOST_ALPHA = 0x80
    private const val OPAQUE = 255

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
        ui.searchPill.background = barBackground(root, prefs, bar)
        ui.searchPill.elevation = barElevation(root, prefs)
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

    // The home bar's shadow, as SearchBarView draws it: none on glass, which
    // would show it through (#324: the window took the bar's shape but not
    // its shadow).
    private fun barElevation(view: View, prefs: LauncherPrefs): Float {
        val config = SearchBarConfig.decode(prefs.searchBarConfig).desktop
        val shadow = SurfaceShadows.of(prefs, SurfaceId.SEARCH_BAR)?.builtIn == true && config.pane == null
        return if (shadow) view.dp(BAR_SHADOW_DP) else 0f
    }

    // The window's bar is the home bar opened up: the same glass or fill,
    // radius, opacity, outline and shadow. The opacity is the style's where
    // it sets one, as the home bar's is (SearchBarView), else the bar's own.
    private fun barBackground(view: View, prefs: LauncherPrefs, bar: ResolvedSurface): Drawable {
        val config = SearchBarConfig.decode(prefs.searchBarConfig).desktop
        val radius = view.dp(config.radius.coerceIn(0, DesktopSearchBarConfig.MAX_RADIUS).toFloat())
        val alpha = ((bar.styledAlpha ?: config.alpha).coerceIn(0f, 1f) * OPAQUE).toInt()
        config.pane?.let { glass -> return GlassPillDrawable(glass, radius).also { it.alpha = alpha } }
        // One that paints the home bar's shadow where it has one.
        val painted = CastShadow.painted(view, prefs, SurfaceId.SEARCH_BAR)?.takeIf { !config.wireframe }
        val density = view.resources.displayMetrics.density
        return CastShadow.shape(SurfaceId.SEARCH_BAR, painted).apply {
            cornerRadius = radius
            if (config.wireframe) {
                setStroke((WIRE_DP * density).toInt(), ColorUtils.setAlphaComponent(bar.text, alpha))
            } else {
                SurfaceGradients.fill(this, SurfaceId.SEARCH_BAR, ColorUtils.setAlphaComponent(bar.surface, alpha))
                // And its border, as the home bar's.
                SurfaceBorder.apply(this, bar.outline, density)
            }
        }
    }
}
